package com.clinic.cita_service.service;

import com.clinic.cita_service.domain.DoctorAgendaState;
import com.clinic.cita_service.exception.CitaConflictException;
import com.clinic.cita_service.repository.CitaRepository;
import com.clinic.cita_service.repository.DoctorAgendaStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DoctorAgendaService {

    private final DoctorAgendaStateRepository agendaRepository;
    private final CitaRepository citaRepository;

    @Transactional
    public DoctorAgendaState lockAndEnsureOpen(Long doctorId) {
        DoctorAgendaState state = agendaRepository.findByDoctorIdForUpdate(doctorId)
                .orElseGet(() -> agendaRepository.saveAndFlush(
                        new DoctorAgendaState(doctorId, DoctorAgendaState.Status.OPEN)));

        if (state.getStatus() == DoctorAgendaState.Status.CLOSED) {
            throw new CitaConflictException("DOCTOR_INACTIVE: La agenda del médico #" + doctorId + " está cerrada");
        }
        return state;
    }

    @Transactional
    public DoctorAgendaState closeAgenda(Long doctorId) {
        DoctorAgendaState state = agendaRepository.findByDoctorIdForUpdate(doctorId)
                .orElseGet(() -> agendaRepository.saveAndFlush(
                        new DoctorAgendaState(doctorId, DoctorAgendaState.Status.OPEN)));

        // Idempotent: already closed
        if (state.getStatus() == DoctorAgendaState.Status.CLOSED) {
            return state;
        }

        long activeFuture = citaRepository.countActiveFutureByDoctorId(doctorId, LocalDate.now());
        if (activeFuture > 0) {
            throw new CitaConflictException(
                    "DOCTOR_HAS_ACTIVE_FUTURE_APPOINTMENTS: Existen " + activeFuture + " citas futuras activas");
        }

        state.setStatus(DoctorAgendaState.Status.CLOSED);
        state.setVersion(state.getVersion() + 1);
        state.setUpdatedAt(LocalDateTime.now());
        return agendaRepository.save(state);
    }

    @Transactional
    public DoctorAgendaState openAgenda(Long doctorId) {
        DoctorAgendaState state = agendaRepository.findByDoctorIdForUpdate(doctorId)
                .orElseGet(() -> agendaRepository.saveAndFlush(
                        new DoctorAgendaState(doctorId, DoctorAgendaState.Status.OPEN)));

        if (state.getStatus() == DoctorAgendaState.Status.OPEN) {
            return state;
        }

        state.setStatus(DoctorAgendaState.Status.OPEN);
        state.setVersion(state.getVersion() + 1);
        state.setUpdatedAt(LocalDateTime.now());
        return agendaRepository.save(state);
    }
}
