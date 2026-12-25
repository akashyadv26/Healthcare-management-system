package com.openhcms.appointment.repository;

import com.openhcms.appointment.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient
            JOIN FETCH a.doctor
            JOIN FETCH a.branch
            WHERE a.organization.id = :orgId
            ORDER BY a.scheduledStart DESC
            """)
    List<Appointment> findAllDetailedByOrgId(@Param("orgId") Long organizationId);

    @Query("""
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.doctor.id = :doctorId
              AND a.status NOT IN ('CANCELLED', 'MISSED')
              AND (:excludeId IS NULL OR a.id <> :excludeId)
              AND a.scheduledStart < :endTime
              AND a.scheduledEnd > :startTime
            """)
    boolean hasOverlap(@Param("doctorId") Long doctorId,
                       @Param("startTime") Instant startTime,
                       @Param("endTime") Instant endTime,
                       @Param("excludeId") Long excludeId);

    long countByOrganizationIdAndStatus(Long organizationId, String status);
    long countByOrganizationId(Long organizationId);
    long countByOrganizationIdAndScheduledStartBetween(Long organizationId, Instant start, Instant end);
}
