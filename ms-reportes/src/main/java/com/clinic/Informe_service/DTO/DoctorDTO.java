package com.clinic.Informe_service.DTO;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

@Data
public class DoctorDTO {
    @JsonAlias("id")
    private Long idDoctor;
    private String nombre;
    private String apellido;
    private String nombreCompleto;
    private String cmp;
    private String especialidad;

    @JsonSetter("especialidad")
    void readEspecialidad(JsonNode valor) {
        if (valor == null || valor.isNull()) {
            especialidad = null;
            return;
        }
        especialidad = valor.isTextual() ? valor.asText() : valor.path("nombre").asText(null);
    }

    public String getNombreCompleto() {
        return nombreCompleto == null ? nombre + " " + apellido : nombreCompleto;
    }
}