package com.clinic.cita_service.Controller;

import com.clinic.cita_service.domain.DoctorAgendaState;
import com.clinic.cita_service.service.DoctorAgendaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/internal/citas/doctors")
@RequiredArgsConstructor
public class DoctorAgendaInternalController {

    private final DoctorAgendaService doctorAgendaService;

    @PostMapping("/{doctorId}/close-agenda")
    public ResponseEntity<Map<String, Object>> closeAgenda(@PathVariable Long doctorId) {
        DoctorAgendaState state = doctorAgendaService.closeAgenda(doctorId);
        return ResponseEntity.ok(Map.of(
                "doctorId", state.getDoctorId(),
                "status", state.getStatus().name(),
                "closedVersion", state.getVersion()
        ));
    }

    @PostMapping("/{doctorId}/open-agenda")
    public ResponseEntity<Map<String, Object>> openAgenda(@PathVariable Long doctorId) {
        DoctorAgendaState state = doctorAgendaService.openAgenda(doctorId);
        return ResponseEntity.ok(Map.of(
                "doctorId", state.getDoctorId(),
                "status", state.getStatus().name(),
                "version", state.getVersion()
        ));
    }
}
