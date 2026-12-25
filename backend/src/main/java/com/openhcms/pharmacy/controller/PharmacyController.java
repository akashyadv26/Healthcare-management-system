package com.openhcms.pharmacy.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.pharmacy.entity.Medicine;
import com.openhcms.pharmacy.entity.MedicineBatch;
import com.openhcms.pharmacy.entity.PharmacyTransaction;
import com.openhcms.pharmacy.repository.MedicineBatchRepository;
import com.openhcms.pharmacy.repository.MedicineRepository;
import com.openhcms.pharmacy.repository.PharmacyTransactionRepository;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.settings.service.OrganizationSettingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Optional modular pharmacy endpoints — controlled per organization via {@code module.pharmacy.enabled}.
 */
@RestController
@RequestMapping("/api/v1/pharmacy")
@Tag(name = "Pharmacy", description = "Optional pharmacy inventory, batches, and dispensing module")
public class PharmacyController {

    private final MedicineRepository medicineRepo;
    private final MedicineBatchRepository batchRepo;
    private final PharmacyTransactionRepository txRepo;
    private final OrganizationService organizationService;
    private final OrganizationSettingService settingService;
    private final TenantAccessValidator tenantAccessValidator;

    public PharmacyController(MedicineRepository medicineRepo, MedicineBatchRepository batchRepo,
                              PharmacyTransactionRepository txRepo, OrganizationService organizationService,
                              OrganizationSettingService settingService, TenantAccessValidator tenantAccessValidator) {
        this.medicineRepo = medicineRepo;
        this.batchRepo = batchRepo;
        this.txRepo = txRepo;
        this.organizationService = organizationService;
        this.settingService = settingService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping("/medicines")
    @PreAuthorize("hasAuthority('pharmacy:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<MedicineDto>>> listMedicines(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        requirePharmacyEnabled(orgId);
        List<MedicineDto> list = medicineRepo.findAllByOrganizationIdOrderByNameAsc(orgId).stream().map(m -> {
            int stock = batchRepo.findAllByMedicineIdOrderByExpiryDateAsc(m.getId()).stream()
                    .mapToInt(MedicineBatch::getQuantityAvailable).sum();
            return new MedicineDto(m.getId(), m.getCode(), m.getName(), m.getCategory(), m.getUnit(), m.getReorderLevel(), stock, stock <= m.getReorderLevel());
        }).toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping("/medicines")
    @PreAuthorize("hasAuthority('pharmacy:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<MedicineDto>> createMedicine(@RequestParam(required = false) Long organizationId,
                                                                   @Valid @RequestBody CreateMedicineReq req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        requirePharmacyEnabled(orgId);
        String code = req.code().trim().toUpperCase();
        if (medicineRepo.existsByOrganizationIdAndCode(orgId, code)) {
            throw new ConflictException("Medicine code already exists: " + code);
        }
        Organization org = organizationService.requireActiveEntity(orgId);
        Medicine m = new Medicine();
        m.setOrganization(org);
        m.setCode(code);
        m.setName(req.name().trim());
        m.setCategory(req.category());
        m.setUnit(req.unit() != null ? req.unit().trim().toUpperCase() : "TABLET");
        m.setReorderLevel(req.reorderLevel() != null ? req.reorderLevel() : 10);
        m = medicineRepo.save(m);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Medicine added",
                new MedicineDto(m.getId(), m.getCode(), m.getName(), m.getCategory(), m.getUnit(), m.getReorderLevel(), 0, true)));
    }

    @PostMapping("/medicines/{id}/batches")
    @PreAuthorize("hasAuthority('pharmacy:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<BatchDto>> addBatch(@PathVariable Long id, @Valid @RequestBody CreateBatchReq req) {
        Medicine m = medicineRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Medicine not found"));
        tenantAccessValidator.assertCanAccessRecord(m.getOrganization().getId());
        requirePharmacyEnabled(m.getOrganization().getId());
        MedicineBatch b = new MedicineBatch();
        b.setMedicine(m);
        b.setBatchNumber(req.batchNumber().trim());
        b.setExpiryDate(req.expiryDate());
        b.setPurchasePrice(req.purchasePrice());
        b.setSellingPrice(req.sellingPrice());
        b.setQuantityAvailable(req.quantity());
        b = batchRepo.save(b);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Batch added",
                new BatchDto(b.getId(), m.getId(), b.getBatchNumber(), b.getExpiryDate(), b.getSellingPrice(), b.getQuantityAvailable())));
    }

    @PostMapping("/dispense")
    @PreAuthorize("hasAuthority('pharmacy:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<DispenseDto>> dispense(@Valid @RequestBody DispenseReq req,
                                                             @AuthenticationPrincipal OpenHcmsUserDetails principal) {
        MedicineBatch b = batchRepo.findById(req.batchId()).orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        Long orgId = b.getMedicine().getOrganization().getId();
        tenantAccessValidator.assertCanAccessRecord(orgId);
        requirePharmacyEnabled(orgId);
        if (b.getQuantityAvailable() < req.quantity()) {
            throw new BadRequestException("Insufficient batch stock");
        }
        b.setQuantityAvailable(b.getQuantityAvailable() - req.quantity());
        batchRepo.save(b);

        BigDecimal total = b.getSellingPrice().multiply(BigDecimal.valueOf(req.quantity()));
        PharmacyTransaction tx = new PharmacyTransaction();
        tx.setOrganization(b.getMedicine().getOrganization());
        tx.setBatch(b);
        tx.setPatientId(req.patientId());
        tx.setPrescriptionId(req.prescriptionId());
        tx.setTransactionType("DISPENSE");
        tx.setQuantity(req.quantity());
        tx.setUnitPrice(b.getSellingPrice());
        tx.setTotalAmount(total);
        tx.setCreatedByUserId(principal.getUserId());
        tx = txRepo.save(tx);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Medicine dispensed",
                new DispenseDto(tx.getId(), b.getId(), b.getQuantityAvailable(), tx.getTotalAmount())));
    }

    private void requirePharmacyEnabled(Long orgId) {
        if (!settingService.isModuleEnabled(orgId, "module.pharmacy.enabled", false)) {
            throw new BadRequestException("Pharmacy module is disabled for this organization. Enable module.pharmacy.enabled in Settings.");
        }
    }

    public record CreateMedicineReq(@NotBlank String code, @NotBlank String name, String category, String unit, Integer reorderLevel) {}
    public record MedicineDto(Long id, String code, String name, String category, String unit, int reorderLevel, int totalStock, boolean lowStock) {}
    public record CreateBatchReq(@NotBlank String batchNumber, @NotNull LocalDate expiryDate, @NotNull @DecimalMin("0.00") BigDecimal purchasePrice,
                                 @NotNull @DecimalMin("0.00") BigDecimal sellingPrice, @NotNull @Min(1) Integer quantity) {}
    public record BatchDto(Long id, Long medicineId, String batchNumber, LocalDate expiryDate, BigDecimal sellingPrice, int quantityAvailable) {}
    public record DispenseReq(@NotNull Long batchId, Long patientId, Long prescriptionId, @NotNull @Min(1) Integer quantity) {}
    public record DispenseDto(Long transactionId, Long batchId, int remainingStock, BigDecimal totalAmount) {}
}
