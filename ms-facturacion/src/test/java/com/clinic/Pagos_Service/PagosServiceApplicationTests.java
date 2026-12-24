package com.clinic.Pagos_Service;

import com.clinic.Pagos_Service.domain.CoberturaSeguro;
import com.clinic.Pagos_Service.domain.ComprobantePago;
import com.clinic.Pagos_Service.domain.DetalleFactura;
import com.clinic.Pagos_Service.repository.CoberturaSeguroRepository;
import com.clinic.Pagos_Service.repository.ComprobantePagoRepository;
import com.clinic.Pagos_Service.repository.DetalleFacturaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PagosServiceApplicationTests {
    @Autowired
    private ComprobantePagoRepository comprobantes;

    @Autowired
    private CoberturaSeguroRepository coberturas;

    @Autowired
    private DetalleFacturaRepository detalles;

    @Test
    @Transactional
    void filtraCoberturasYDetallesPorSusRelacionesDeFactura() {
        var comprobante = comprobantes.save(ComprobantePago.builder()
                .numeroComprobante("TEST-COBERTURA-001")
                .tipoComprobante(ComprobantePago.TipoComprobante.BOLETA)
                .pacienteId(101L)
                .montoTotal(new BigDecimal("50.00"))
                .metodoPago("EFECTIVO")
                .estado(ComprobantePago.EstadoComprobante.PENDIENTE)
                .fechaEmision(LocalDateTime.of(2026, 1, 1, 10, 0))
                .build());
        var cobertura = coberturas.saveAndFlush(CoberturaSeguro.builder()
                .comprobante(comprobante)
                .nombreAseguradora("Seguro sintético")
                .numeroPoliza("TEST-POLIZA-001")
                .montoCubierto(new BigDecimal("20.00"))
                .copagoPaciente(new BigDecimal("30.00"))
                .estadoCobro(CoberturaSeguro.EstadoCobro.PENDIENTE_VERIFICACION)
                .build());

        var detalle = detalles.saveAndFlush(DetalleFactura.builder()
                .comprobante(comprobante)
                .tipoItem(DetalleFactura.TipoItem.OTRO)
                .descripcion("Detalle sintético")
                .cantidad(1)
                .precioUnitario(new BigDecimal("50.00"))
                .subtotal(new BigDecimal("50.00"))
                .igv(BigDecimal.ZERO)
                .totalLinea(new BigDecimal("50.00"))
                .build());

        assertThat(detalles.findByComprobante_Id(comprobante.getId()))
                .extracting(DetalleFactura::getId).containsExactly(detalle.getId());
        assertThat(detalles.findByComprobante_Id("otro-comprobante")).isEmpty();
        assertThat(coberturas.findByComprobante_PacienteId(101L))
                .extracting(CoberturaSeguro::getId).containsExactly(cobertura.getId());
        assertThat(coberturas.findByComprobante_PacienteId(102L)).isEmpty();
        assertThat(coberturas.findByNombreAseguradora("Seguro sintético"))
                .extracting(CoberturaSeguro::getId).containsExactly(cobertura.getId());
        assertThat(coberturas.findByNombreAseguradora("Otra aseguradora")).isEmpty();
    }
}
