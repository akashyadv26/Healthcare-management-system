package com.openhcms.prescription.repository;

import com.openhcms.prescription.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    @Query("""
            SELECT DISTINCT p FROM Prescription p
            LEFT JOIN FETCH p.items
            JOIN FETCH p.patient
            JOIN FETCH p.doctor
            WHERE p.organization.id = :orgId AND (:patientId IS NULL OR p.patient.id = :patientId)
            ORDER BY p.issuedAt DESC
            """)
    List<Prescription> findAllDetailed(@Param("orgId") Long organizationId, @Param("patientId") Long patientId);
}
