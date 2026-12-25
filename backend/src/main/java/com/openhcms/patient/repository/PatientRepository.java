package com.openhcms.patient.repository;

import com.openhcms.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    @Query("""
            SELECT p FROM Patient p
            WHERE p.organization.id = :orgId AND p.deletedAt IS NULL
              AND (:q IS NULL
                   OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.patientUid) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.mobileNumber, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.email, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY p.createdAt DESC
            """)
    List<Patient> search(@Param("orgId") Long organizationId, @Param("q") String query);

    long countByOrganizationIdAndDeletedAtIsNull(Long organizationId);
}
