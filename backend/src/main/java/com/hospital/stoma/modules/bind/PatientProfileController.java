package com.hospital.stoma.modules.bind;

import com.hospital.stoma.common.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/patient")
public class PatientProfileController {
    private final BindService bindService;

    public PatientProfileController(BindService bindService) {
        this.bindService = bindService;
    }

    @GetMapping("/me/profile")
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<Map<String, Object>> meProfile() {
        return ApiResponse.success(bindService.patientMe());
    }
}