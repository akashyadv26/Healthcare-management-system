package com.openhcms.patient.repository;

import com.openhcms.patient.entity.ConsentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsentRecordRepository extends JpaRepository<ConsentRecord, Long> {
    List<ConsentRecord> findAllByOrganizationIdAndPatientIdOrderByGrantedAtDesc(Long orgId, Long patientId);
}
