package com.openhcms.reports.controller;

import com.openhcms.appointment.repository.AppointmentRepository;
import com.openhcms.billing.entity.Invoice;
import com.openhcms.billing.repository.InvoiceRepository;
import com.openhcms.common.ApiResponse;
import com.openhcms.doctor.repository.DoctorRepository;
import com.openhcms.patient.repository.PatientRepository;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Operational dashboards and CSV financial exports")
public class ReportsController {

    private final PatientRepository patientRepo;
    private final DoctorRepository doctorRepo;
    private final AppointmentRepository appointmentRepo;
    private final InvoiceRepository invoiceRepo;
    private final TenantAccessValidator tenantAccessValidator;

    public ReportsController(PatientRepository patientRepo, DoctorRepository doctorRepo,
                             AppointmentRepository appointmentRepo, InvoiceRepository invoiceRepo,
                             TenantAccessValidator tenantAccessValidator) {
        this.patientRepo = patientRepo;
        this.doctorRepo = doctorRepo;
        this.appointmentRepo = appointmentRepo;
        this.invoiceRepo = invoiceRepo;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('report:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<DashboardSummary>> dashboard(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endOfDay = startOfDay.plusSeconds(86_399);

        DashboardSummary summary = new DashboardSummary(
                patientRepo.countByOrganizationIdAndDeletedAtIsNull(orgId),
                doctorRepo.countByOrganizationIdAndActiveTrueAndDeletedAtIsNull(orgId),
                appointmentRepo.countByOrganizationIdAndScheduledStartBetween(orgId, startOfDay, endOfDay),
                appointmentRepo.countByOrganizationIdAndStatus(orgId, "COMPLETED"),
                appointmentRepo.countByOrganizationIdAndStatus(orgId, "CANCELLED"),
                appointmentRepo.countByOrganizationId(orgId),
                invoiceRepo.sumTotalRevenueByOrgId(orgId),
                invoiceRepo.sumPendingBalanceByOrgId(orgId)
        );
        return ResponseEntity.ok(ApiResponse.ok(summary));
    }

    @GetMapping(value = "/financial/export.csv", produces = "text/csv")
    @PreAuthorize("hasAuthority('report:export')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportFinancialCsv(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        List<Invoice> invoices = invoiceRepo.findAllDetailedByOrgId(orgId);
        StringBuilder csv = new StringBuilder("invoice_number,patient,branch,subtotal,discount,total,paid,balance,currency,status,issued_at\n");
        for (Invoice i : invoices) {
            csv.append(csvEscape(i.getInvoiceNumber())).append(',')
               .append(csvEscape(i.getPatient().getFullName())).append(',')
               .append(csvEscape(i.getBranch().getName())).append(',')
               .append(i.getSubtotalAmount()).append(',')
               .append(i.getDiscountAmount()).append(',')
               .append(i.getTotalAmount()).append(',')
               .append(i.getPaidAmount()).append(',')
               .append(i.getBalanceAmount()).append(',')
               .append(i.getCurrency()).append(',')
               .append(i.getStatus()).append(',')
               .append(i.getIssuedAt()).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"openhcms-financial-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        String v = value.replace("\"", "\"\"");
        // Neutralize spreadsheet formula injection
        if (!v.isEmpty() && (v.charAt(0) == '=' || v.charAt(0) == '+' || v.charAt(0) == '-' || v.charAt(0) == '@')) {
            v = "'" + v;
        }
        return "\"" + v + "\"";
    }

    public record DashboardSummary(long totalPatients, long activeDoctors, long todaysAppointments,
                                   long completedAppointments, long cancelledAppointments, long totalAppointments,
                                   BigDecimal totalRevenue, BigDecimal pendingPayments) {}
}
