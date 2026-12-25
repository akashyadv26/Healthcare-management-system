package com.openhcms.branch.repository;

import com.openhcms.branch.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findAllByOrganizationIdAndDeletedAtIsNull(Long organizationId);
    Optional<Branch> findByIdAndOrganizationIdAndDeletedAtIsNull(Long id, Long organizationId);
}
