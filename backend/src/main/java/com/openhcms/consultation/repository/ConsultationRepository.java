package com.openhcms.consultation.repository;

import com.openhcms.consultation.entity.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    @Query("""
            SELECT c FROM Consultation c
            JOIN FETCH c.patient
            JOIN FETCH c.doctor
            WHERE c.organization.id = :orgId
            ORDER BY c.consultationDate DESC
            """)
    List<Consultation> findAllDetailedByOrgId(@Param("orgId") Long organizationId);
}
