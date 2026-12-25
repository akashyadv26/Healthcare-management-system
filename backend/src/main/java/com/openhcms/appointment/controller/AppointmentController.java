package com.openhcms.appointment.controller;

import com.openhcms.appointment.service.AppointmentService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.security.OpenHcmsUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments", description = "Appointment booking, overlap prevention, and check-in workflow")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('appointment:read')")
    public ResponseEntity<ApiResponse<List<AppointmentService.AppointmentResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(appointmentService.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('appointment:write')")
    public ResponseEntity<ApiResponse<AppointmentService.AppointmentResponse>> book(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody AppointmentService.BookRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Appointment booked",
                appointmentService.book(organizationId, request, principal.getEmail(),
                        RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('appointment:write')")
    public ResponseEntity<ApiResponse<AppointmentService.AppointmentResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusBody body,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment status updated",
                appointmentService.updateStatus(id, body.status(), principal.getEmail(),
                        RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }

    public record StatusBody(@NotBlank String status) {}
}
