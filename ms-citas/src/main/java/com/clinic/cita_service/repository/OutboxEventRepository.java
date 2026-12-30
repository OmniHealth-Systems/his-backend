package com.clinic.cita_service.repository;

import com.clinic.cita_service.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query("SELECT e FROM OutboxEvent e " +
           "WHERE e.status IN ('PENDING', 'RETRY') " +
           "AND (e.nextRetryAt IS NULL OR e.nextRetryAt <= :now) " +
           "ORDER BY e.id ASC")
    List<OutboxEvent> findDueEvents(@Param("now") LocalDateTime now);
}
