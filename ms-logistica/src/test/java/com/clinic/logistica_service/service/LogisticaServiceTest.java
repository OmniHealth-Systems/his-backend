package com.clinic.logistica_service.service;

import com.clinic.logistica_service.domain.InsumoHospitalario;
import com.clinic.logistica_service.domain.MovimientoStock;
import com.clinic.logistica_service.repository.InsumoRepository;
import com.clinic.logistica_service.repository.MovimientoStockRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LogisticaServiceTest {
    private final InsumoRepository insumos = mock(InsumoRepository.class);
    private final MovimientoStockRepository movimientos = mock(MovimientoStockRepository.class);
    private final LogisticaService service = new LogisticaService(insumos, movimientos);

    @Test
    void ingresoIncrementaElStockYRegistraLosDatosDelMovimiento() {
        InsumoHospitalario insumo = insumoConStock(4);

        service.registrarMovimiento(17L, 3, MovimientoStock.TipoMovimiento.INGRESO, "Prueba", 2L, 9L);

        assertEquals(7, insumo.getStockActual());
        verify(insumos).save(insumo);
        var captor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(movimientos).save(captor.capture());
        MovimientoStock movement = captor.getValue();
        assertEquals(MovimientoStock.TipoMovimiento.INGRESO, movement.getTipoMovimiento());
        assertEquals(4, movement.getStockAnterior());
        assertEquals(7, movement.getStockPosterior());
        assertEquals(9L, movement.getUsuarioResponsableId());
    }

    @Test
    void egresoSinStockSuficienteNoPersisteCambios() {
        InsumoHospitalario insumo = insumoConStock(4);

        assertThrows(IllegalStateException.class, () ->
            service.registrarMovimiento(17L, 5, MovimientoStock.TipoMovimiento.EGRESO, null, null, null));

        assertEquals(4, insumo.getStockActual());
        verify(insumos, never()).save(insumo);
        verifyNoInteractions(movimientos);
    }

    @Test
    void movimientoConSedeDistintaNoPersisteCambios() {
        InsumoHospitalario insumo = insumoConStock(4);

        assertThrows(EntityNotFoundException.class, () ->
            service.registrarMovimiento(17L, 1, MovimientoStock.TipoMovimiento.INGRESO, null, 3L, null));

        assertEquals(4, insumo.getStockActual());
        verify(insumos, never()).save(insumo);
        verifyNoInteractions(movimientos);
    }

    @Test
    void reponeUnInsumoAgotadoYLoVuelveActivo() {
        InsumoHospitalario insumo = insumoConStock(0);
        insumo.setEstado(InsumoHospitalario.EstadoInsumo.AGOTADO);

        service.registrarMovimiento(17L, 2, MovimientoStock.TipoMovimiento.INGRESO, "Reposición", 2L, null);

        assertEquals(2, insumo.getStockActual());
        assertEquals(InsumoHospitalario.EstadoInsumo.ACTIVO, insumo.getEstado());
    }

    @Test
    void cantidadNoPositivaNoConsultaNiEscribeInventario() {
        assertThrows(IllegalArgumentException.class, () ->
            service.registrarMovimiento(17L, -1, MovimientoStock.TipoMovimiento.EGRESO, null, 2L, null));
        verifyNoInteractions(insumos, movimientos);
    }

    @Test
    void ingresoFueraDelRangoConservaElStock() {
        InsumoHospitalario insumo = insumoConStock(Integer.MAX_VALUE);
        assertThrows(IllegalStateException.class, () ->
            service.registrarMovimiento(17L, 1, MovimientoStock.TipoMovimiento.INGRESO, null, 2L, null));
        assertEquals(Integer.MAX_VALUE, insumo.getStockActual());
        verify(insumos, never()).save(insumo);
        verifyNoInteractions(movimientos);
    }

    @Test
    void altaConIdNoSobrescribeElSaldoDeOtroInsumo() {
        var existente = InsumoHospitalario.builder().id(17L).stockActual(99).stockMinimo(4).build();

        assertThrows(IllegalArgumentException.class, () -> service.guardarInsumo(existente));

        verifyNoInteractions(insumos, movimientos);
    }

    @Test
    void altaConStockNegativoNoPersisteElInsumo() {
        var invalido = InsumoHospitalario.builder().stockActual(-1).stockMinimo(4).build();

        assertThrows(IllegalArgumentException.class, () -> service.guardarInsumo(invalido));

        verifyNoInteractions(insumos, movimientos);
    }

    private InsumoHospitalario insumoConStock(int stock) {
        var insumo = InsumoHospitalario.builder()
            .id(17L)
            .sedeId(2L)
            .stockActual(stock)
            .estado(InsumoHospitalario.EstadoInsumo.ACTIVO)
            .build();
        when(insumos.buscarParaMovimiento(17L)).thenReturn(Optional.of(insumo));
        return insumo;
    }
}
