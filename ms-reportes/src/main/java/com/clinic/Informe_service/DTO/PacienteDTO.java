package com.clinic.Informe_service.DTO;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class PacienteDTO {
    @JsonAlias("id")
    private Long idPaciente;
    private String nombre;
    @JsonAlias("apellidos")
    private String apellido;
    private String email;
    private String telefono;

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }
}