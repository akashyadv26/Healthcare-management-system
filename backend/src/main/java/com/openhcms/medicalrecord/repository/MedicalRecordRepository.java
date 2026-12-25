package com.openhcms.medicalrecord.repository;

import com.openhcms.medicalrecord.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findAllByOrganizationIdAndPatientIdOrderByRecordedAtDesc(Long organizationId, Long patientId);
}
