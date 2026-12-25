package com.openhcms.staff.repository;

import com.openhcms.staff.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    List<Staff> findAllByOrganizationIdAndDeletedAtIsNullOrderByFullNameAsc(Long organizationId);
    boolean existsByOrganizationIdAndEmployeeCode(Long organizationId, String employeeCode);
}
