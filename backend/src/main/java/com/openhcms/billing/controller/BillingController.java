package com.openhcms.billing.controller;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.billing.entity.Invoice;
import com.openhcms.billing.entity.InvoiceItem;
import com.openhcms.billing.repository.InvoiceRepository;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.service.PatientService;
import com.openhcms.payment.entity.Payment;
import com.openhcms.payment.repository.PaymentRepository;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@Tag(name = "Billing & Payments", description = "Invoices, partial payments, pending balances, and refunds")
public class BillingController {

    private final InvoiceRepository invoiceRepo;
    private final PaymentRepository paymentRepo;
    private final PatientService patientService;
    private final BranchRepository branchRepo;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public BillingController(InvoiceRepository invoiceRepo, PaymentRepository paymentRepo,
                             PatientService patientService, BranchRepository branchRepo,
                             TenantAccessValidator tenantAccessValidator, AuditLogService auditLogService) {
        this.invoiceRepo = invoiceRepo;
        this.paymentRepo = paymentRepo;
        this.patientService = patientService;
        this.branchRepo = branchRepo;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('billing:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<InvoiceDto>>> list(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        return ResponseEntity.ok(ApiResponse.ok(invoiceRepo.findAllDetailedByOrgId(orgId).stream().map(this::toDto).toList()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('billing:write')")
    @Transactional
    public ResponseEntity<ApiResponse<InvoiceDto>> create(@Valid @RequestBody CreateInvoiceReq req,
                                                          @AuthenticationPrincipal OpenHcmsUserDetails principal,
                                                          HttpServletRequest httpReq) {
        Patient patient = patientService.requireAccessible(req.patientId());
        Organization org = patient.getOrganization();
        Branch branch = branchRepo.findByIdAndOrganizationIdAndDeletedAtIsNull(req.branchId(), org.getId())
                .orElseThrow(() -> new BadRequestException("Branch does not belong to this organization"));

        Invoice inv = new Invoice();
        inv.setOrganization(org);
        inv.setBranch(branch);
        inv.setPatient(patient);
        inv.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        inv.setCurrency(org.getCurrency());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (ItemReq itemReq : req.items()) {
            BigDecimal lineTotal = itemReq.unitPrice().multiply(BigDecimal.valueOf(itemReq.quantity()));
            InvoiceItem item = new InvoiceItem();
            item.setInvoice(inv);
            item.setItemType(itemReq.itemType() != null ? itemReq.itemType().toUpperCase() : "SERVICE");
            item.setDescription(itemReq.description().trim());
            item.setQuantity(itemReq.quantity());
            item.setUnitPrice(itemReq.unitPrice());
            item.setLineTotal(lineTotal);
            inv.getItems().add(item);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal discount = req.discountAmount() != null ? req.discountAmount() : BigDecimal.ZERO;
        if (discount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount cannot exceed subtotal");
        }
        BigDecimal total = subtotal.subtract(discount);
        inv.setSubtotalAmount(subtotal);
        inv.setDiscountAmount(discount);
        inv.setTotalAmount(total);
        inv.setPaidAmount(BigDecimal.ZERO);
        inv.setBalanceAmount(total);
        inv.setStatus("ISSUED");
        inv = invoiceRepo.save(inv);

        auditLogService.record(org.getId(), principal.getUserId(), principal.getEmail(), "INVOICE_CREATED", "INVOICE",
                String.valueOf(inv.getId()), AuditOutcome.SUCCESS,
                Map.of("invoiceNumber", inv.getInvoiceNumber(), "total", total),
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Invoice generated", toDto(inv)));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('payment:write')")
    @Transactional
    public ResponseEntity<ApiResponse<InvoiceDto>> recordPayment(@PathVariable Long id,
                                                                 @Valid @RequestBody PaymentReq req,
                                                                 @AuthenticationPrincipal OpenHcmsUserDetails principal,
                                                                 HttpServletRequest httpReq) {
        Invoice inv = invoiceRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        tenantAccessValidator.assertCanAccessRecord(inv.getOrganization().getId());

        boolean refund = Boolean.TRUE.equals(req.refund());
        if (!refund && req.amount().compareTo(inv.getBalanceAmount()) > 0) {
            throw new BadRequestException("Payment amount exceeds remaining balance");
        }
        if (refund && req.amount().compareTo(inv.getPaidAmount()) > 0) {
            throw new BadRequestException("Refund amount exceeds paid amount");
        }

        Payment p = new Payment();
        p.setOrganization(inv.getOrganization());
        p.setInvoice(inv);
        p.setAmount(req.amount());
        p.setPaymentMethod(req.paymentMethod().trim().toUpperCase());
        p.setReferenceNumber(req.referenceNumber());
        p.setRefund(refund);
        p.setRecordedByUserId(principal.getUserId());
        paymentRepo.save(p);

        BigDecimal newPaid = refund ? inv.getPaidAmount().subtract(req.amount()) : inv.getPaidAmount().add(req.amount());
        BigDecimal newBalance = inv.getTotalAmount().subtract(newPaid);
        inv.setPaidAmount(newPaid);
        inv.setBalanceAmount(newBalance);
        if (refund && newPaid.compareTo(BigDecimal.ZERO) == 0) {
            inv.setStatus("REFUNDED");
        } else if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
            inv.setStatus("PAID");
        } else if (newPaid.compareTo(BigDecimal.ZERO) > 0) {
            inv.setStatus("PARTIALLY_PAID");
        } else {
            inv.setStatus("ISSUED");
        }
        inv = invoiceRepo.save(inv);

        auditLogService.record(inv.getOrganization().getId(), principal.getUserId(), principal.getEmail(),
                refund ? "PAYMENT_REFUNDED" : "PAYMENT_RECORDED", "INVOICE", String.valueOf(inv.getId()),
                AuditOutcome.SUCCESS, Map.of("amount", req.amount(), "method", p.getPaymentMethod(), "status", inv.getStatus()),
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.ok(ApiResponse.ok("Payment recorded", toDto(inv)));
    }

    private InvoiceDto toDto(Invoice i) {
        return new InvoiceDto(i.getId(), i.getInvoiceNumber(), i.getPatient().getId(), i.getPatient().getFullName(),
                i.getBranch().getName(), i.getSubtotalAmount(), i.getDiscountAmount(), i.getTotalAmount(),
                i.getPaidAmount(), i.getBalanceAmount(), i.getCurrency(), i.getStatus(), i.getIssuedAt());
    }

    public record ItemReq(String itemType, @NotBlank String description, @Min(1) int quantity, @NotNull @DecimalMin("0.00") BigDecimal unitPrice) {}
    public record CreateInvoiceReq(@NotNull Long branchId, @NotNull Long patientId, @DecimalMin("0.00") BigDecimal discountAmount, @NotEmpty List<@Valid ItemReq> items) {}
    public record PaymentReq(@NotNull @DecimalMin("0.01") BigDecimal amount, @NotBlank String paymentMethod, String referenceNumber, Boolean refund) {}
    public record InvoiceDto(Long id, String invoiceNumber, Long patientId, String patientName, String branchName,
                             BigDecimal subtotalAmount, BigDecimal discountAmount, BigDecimal totalAmount,
                             BigDecimal paidAmount, BigDecimal balanceAmount, String currency, String status, Instant issuedAt) {}
}
