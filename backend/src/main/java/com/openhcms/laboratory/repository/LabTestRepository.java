package com.openhcms.laboratory.repository;

import com.openhcms.laboratory.entity.LabRequest;
import com.openhcms.laboratory.entity.LabResult;
import com.openhcms.laboratory.entity.LabTest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    List<LabTest> findAllByOrganizationIdOrderByNameAsc(Long orgId);
    boolean existsByOrganizationIdAndCode(Long orgId, String code);
}
