package com.repairshop.appointment.repository;

import com.repairshop.appointment.domain.Appointment;
import com.repairshop.appointment.domain.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @EntityGraph(attributePaths = {"customer", "vehicle"})
    @Query("""
            select appointment from Appointment appointment
            where appointment.scheduledAt >= :from
                and appointment.scheduledAt <= :to
                and (:status is null or appointment.status = :status)
            """)
    Page<Appointment> search(
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("status") AppointmentStatus status,
            Pageable pageable);
}
