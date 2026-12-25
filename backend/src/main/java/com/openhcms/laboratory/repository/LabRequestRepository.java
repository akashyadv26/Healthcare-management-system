package com.openhcms.laboratory.repository;

import com.openhcms.laboratory.entity.LabRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabRequestRepository extends JpaRepository<LabRequest, Long> {
    List<LabRequest> findAllByOrganizationIdOrderByRequestedAtDesc(Long orgId);
}
