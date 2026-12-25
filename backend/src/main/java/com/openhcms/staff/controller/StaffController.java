package com.openhcms.staff.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.exception.ConflictException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.staff.entity.Staff;
import com.openhcms.staff.repository.StaffRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/staff")
@Tag(name = "Staff", description = "Employee profiles and department assignments")
public class StaffController {

    private final StaffRepository staffRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;

    public StaffController(StaffRepository staffRepository,
                           OrganizationService organizationService,
                           TenantAccessValidator tenantAccessValidator) {
        this.staffRepository = staffRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('staff:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<StaffResponse>>> list(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        List<StaffResponse> res = staffRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByFullNameAsc(orgId)
                .stream().map(this::toDto).toList();
        return ResponseEntity.ok(ApiResponse.ok(res));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('staff:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<StaffResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody StaffRequest req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        String code = req.employeeCode().trim().toUpperCase();
        if (staffRepository.existsByOrganizationIdAndEmployeeCode(orgId, code)) {
            throw new ConflictException("Employee code already exists: " + code);
        }
        Organization org = organizationService.requireActiveEntity(orgId);
        Staff s = new Staff();
        s.setOrganization(org);
        s.setEmployeeCode(code);
        s.setFullName(req.fullName().trim());
        s.setDepartment(req.department());
        s.setDesignation(req.designation().trim());
        s.setJoiningDate(req.joiningDate());
        s.setActive(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Staff created", toDto(staffRepository.save(s))));
    }

    private StaffResponse toDto(Staff s) {
        return new StaffResponse(s.getId(), s.getOrganization().getId(), s.getEmployeeCode(),
                s.getFullName(), s.getDepartment(), s.getDesignation(), s.getJoiningDate(), s.isActive());
    }

    public record StaffRequest(@NotBlank @Size(max = 40) String employeeCode, @NotBlank @Size(max = 180) String fullName,
                               @Size(max = 120) String department, @NotBlank @Size(max = 120) String designation,
                               LocalDate joiningDate) {}
    public record StaffResponse(Long id, Long organizationId, String employeeCode, String fullName,
                                String department, String designation, LocalDate joiningDate, boolean active) {}
}
