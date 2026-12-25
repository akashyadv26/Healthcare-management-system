package com.openhcms.laboratory.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.laboratory.entity.LabRequest;
import com.openhcms.laboratory.entity.LabResult;
import com.openhcms.laboratory.entity.LabTest;
import com.openhcms.laboratory.repository.LabRequestRepository;
import com.openhcms.laboratory.repository.LabResultRepository;
import com.openhcms.laboratory.repository.LabTestRepository;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.service.PatientService;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/lab")
@Tag(name = "Laboratory", description = "Lab test catalogue, requests, sample tracking, and results")
public class LabController {

    private final LabTestRepository testRepo;
    private final LabRequestRepository requestRepo;
    private final LabResultRepository resultRepo;
    private final OrganizationService organizationService;
    private final PatientService patientService;
    private final TenantAccessValidator tenantAccessValidator;

    public LabController(LabTestRepository testRepo, LabRequestRepository requestRepo, LabResultRepository resultRepo,
                         OrganizationService organizationService, PatientService patientService,
                         TenantAccessValidator tenantAccessValidator) {
        this.testRepo = testRepo;
        this.requestRepo = requestRepo;
        this.resultRepo = resultRepo;
        this.organizationService = organizationService;
        this.patientService = patientService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping("/tests")
    @PreAuthorize("hasAuthority('lab:read')")
    public ResponseEntity<ApiResponse<List<TestDto>>> listTests(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        return ResponseEntity.ok(ApiResponse.ok(testRepo.findAllByOrganizationIdOrderByNameAsc(orgId).stream()
                .map(t -> new TestDto(t.getId(), t.getCode(), t.getName(), t.getCategory(), t.getPrice(), t.getReferenceRange(), t.isActive())).toList()));
    }

    @PostMapping("/tests")
    @PreAuthorize("hasAuthority('lab:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<TestDto>> createTest(@RequestParam(required = false) Long organizationId,
                                                           @Valid @RequestBody CreateTestReq req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        String code = req.code().trim().toUpperCase();
        if (testRepo.existsByOrganizationIdAndCode(orgId, code)) {
            throw new ConflictException("Lab test code already exists: " + code);
        }
        Organization org = organizationService.requireActiveEntity(orgId);
        LabTest t = new LabTest();
        t.setOrganization(org);
        t.setCode(code);
        t.setName(req.name().trim());
        t.setCategory(req.category());
        t.setPrice(req.price());
        t.setReferenceRange(req.referenceRange());
        t = testRepo.save(t);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Lab test added",
                new TestDto(t.getId(), t.getCode(), t.getName(), t.getCategory(), t.getPrice(), t.getReferenceRange(), t.isActive())));
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAuthority('lab:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<LabRequestDto>>> listRequests(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        return ResponseEntity.ok(ApiResponse.ok(requestRepo.findAllByOrganizationIdOrderByRequestedAtDesc(orgId).stream()
                .map(this::toReqDto).toList()));
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAnyAuthority('lab:request', 'lab:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<LabRequestDto>> createRequest(@Valid @RequestBody CreateLabRequest req) {
        Patient patient = patientService.requireAccessible(req.patientId());
        LabTest test = testRepo.findById(req.testId()).orElseThrow(() -> new ResourceNotFoundException("Lab test not found"));
        tenantAccessValidator.assertCanAccessRecord(test.getOrganization().getId());
        if (!patient.getOrganization().getId().equals(test.getOrganization().getId())) {
            throw new BadRequestException("Patient and lab test must belong to the same organization");
        }
        LabRequest r = new LabRequest();
        r.setOrganization(patient.getOrganization());
        r.setPatient(patient);
        r.setConsultationId(req.consultationId());
        r.setTest(test);
        r.setSampleReference(req.sampleReference());
        r.setStatus("REQUESTED");
        r = requestRepo.save(r);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Lab request created", toReqDto(r)));
    }

    @PostMapping("/requests/{id}/results")
    @PreAuthorize("hasAuthority('lab:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<LabResultDto>> enterResult(@PathVariable Long id,
                                                                 @Valid @RequestBody ResultReq req,
                                                                 @AuthenticationPrincipal OpenHcmsUserDetails principal) {
        LabRequest labReq = requestRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Lab request not found"));
        tenantAccessValidator.assertCanAccessRecord(labReq.getOrganization().getId());
        LabResult res = new LabResult();
        res.setRequest(labReq);
        res.setResultValue(req.resultValue().trim());
        res.setRemarks(req.remarks());
        res.setEnteredByUserId(principal.getUserId());
        res = resultRepo.save(res);
        labReq.setStatus("COMPLETED");
        requestRepo.save(labReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Lab result recorded",
                new LabResultDto(res.getId(), labReq.getId(), res.getResultValue(), res.getRemarks(), res.getRecordedAt())));
    }

    private LabRequestDto toReqDto(LabRequest r) {
        return new LabRequestDto(r.getId(), r.getPatient().getId(), r.getPatient().getFullName(),
                r.getTest().getId(), r.getTest().getName(), r.getSampleReference(), r.getStatus(), r.getRequestedAt());
    }

    public record CreateTestReq(@NotBlank String code, @NotBlank String name, String category,
                                @NotNull @DecimalMin("0.00") BigDecimal price, String referenceRange) {}
    public record TestDto(Long id, String code, String name, String category, BigDecimal price, String referenceRange, boolean active) {}
    public record CreateLabRequest(@NotNull Long patientId, @NotNull Long testId, Long consultationId, String sampleReference) {}
    public record LabRequestDto(Long id, Long patientId, String patientName, Long testId, String testName, String sampleReference, String status, Instant requestedAt) {}
    public record ResultReq(@NotBlank String resultValue, String remarks) {}
    public record LabResultDto(Long id, Long requestId, String resultValue, String remarks, Instant recordedAt) {}
}
