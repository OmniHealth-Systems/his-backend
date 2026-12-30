package com.clinic.cita_service.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "doctor_agenda_state")
@Getter
@Setter
@NoArgsConstructor
public class DoctorAgendaState {

    public enum Status {
        OPEN, CLOSED
    }

    @Id
    @Column(name = "doctor_id")
    private Long doctorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.OPEN;

    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public DoctorAgendaState(Long doctorId, Status status) {
        this.doctorId = doctorId;
        this.status = status;
        this.version = 0L;
        this.updatedAt = LocalDateTime.now();
    }
}
