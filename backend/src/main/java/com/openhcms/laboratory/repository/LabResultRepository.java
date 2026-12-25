package com.openhcms.laboratory.repository;

import com.openhcms.laboratory.entity.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabResultRepository extends JpaRepository<LabResult, Long> {
    List<LabResult> findAllByRequestIdOrderByRecordedAtDesc(Long requestId);
}
