package com.openhcms.doctor.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.doctor.service.DoctorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors")
@Tag(name = "Doctors", description = "Doctor profiles, specialization, fees, and slot settings")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('doctor:read')")
    public ResponseEntity<ApiResponse<List<DoctorService.DoctorResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('doctor:manage')")
    public ResponseEntity<ApiResponse<DoctorService.DoctorResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody DoctorService.DoctorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Doctor registered", doctorService.create(organizationId, request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('doctor:manage')")
    public ResponseEntity<ApiResponse<DoctorService.DoctorResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody DoctorService.DoctorRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Doctor updated", doctorService.update(id, request)));
    }
}
