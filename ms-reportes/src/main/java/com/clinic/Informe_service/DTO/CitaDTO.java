package com.clinic.Informe_service.DTO;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class CitaDTO {
    @JsonAlias("id")
    private Long idCita;
    @JsonAlias("pacienteId")
    private Long idPaciente;
    @JsonAlias("doctorId")
    private Long idDoctor;
    private LocalDateTime fechaHora;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalDate fechaCita;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalTime horaCita;
    private String estado;
    private String motivo;
    private String especialidad;

    public LocalDateTime getFechaHora() {
        if (fechaHora != null || fechaCita == null || horaCita == null) {
            return fechaHora;
        }
        return LocalDateTime.of(fechaCita, horaCita);
    }
}
