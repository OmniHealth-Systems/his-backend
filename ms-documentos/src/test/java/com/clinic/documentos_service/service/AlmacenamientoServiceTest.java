package com.clinic.documentos_service.service;

import com.clinic.documentos_service.domain.Documento;
import com.clinic.documentos_service.repository.DocumentoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AlmacenamientoServiceTest {
    private final S3Client storage = mock(S3Client.class);
    private final S3Presigner firmador = mock(S3Presigner.class);
    private final DocumentoRepository documentos = mock(DocumentoRepository.class);
    private final AlmacenamientoService servicio = new AlmacenamientoService(storage, firmador, documentos);

    @Test
    void rechazaUnaCargaVaciaAntesDeContactarAlAlmacenamiento() {
        var archivo = new MockMultipartFile("file", "vacio.txt", "text/plain", new byte[0]);
        assertThatThrownBy(() -> servicio.subirDocumento(archivo, Documento.TipoDocumento.OTRO,
                "consulta", "12", 8L)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(storage, firmador, documentos);
    }

    @Test
    void noFirmaUnaDescargaDeUnDocumentoEliminado() {
        when(documentos.findById("documento-sintetico")).thenReturn(Optional.of(Documento.builder()
                .estado(Documento.EstadoDocumento.ELIMINADO)
                .s3Key("objeto-sintetico")
                .build()));
        assertThatThrownBy(() -> servicio.generarPresignedUrl("documento-sintetico"))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(storage, firmador);
    }
}
