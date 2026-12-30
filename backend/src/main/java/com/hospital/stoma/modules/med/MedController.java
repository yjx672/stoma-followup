package com.hospital.stoma.modules.med;

import com.hospital.stoma.common.ApiResponse;
import com.hospital.stoma.common.PageResult;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MedController {
    private final MedService medService;

    public MedController(MedService medService) {
        this.medService = medService;
    }

    @GetMapping("/med/pre-assessments")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<PageResult<Map<String, Object>>> listPre(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(medService.listPreAssessments(query));
    }

    @PostMapping("/med/pre-assessments")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> createPre(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("访前评估已保存", medService.createPreAssessment(body));
    }

    @PutMapping("/med/pre-assessments/{id}")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> updatePre(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("访前评估已更新", medService.updatePreAssessment(id, body));
    }

    @GetMapping("/med/surgeries")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<PageResult<Map<String, Object>>> listSurgeries(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(medService.listSurgeries(query));
    }

    @PostMapping("/med/surgeries")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> createSurgery(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("手术与造口记录已保存", medService.createSurgery(body));
    }

    @PutMapping("/med/surgeries/{id}")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> updateSurgery(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("手术与造口记录已更新", medService.updateSurgery(id, body));
    }

    @GetMapping("/med/discharge-edu")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listDischargeEdu(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(medService.listDischargeEdu(query));
    }

    @PostMapping("/med/discharge-edu")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> createDischargeEdu(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("出院宣教记录已保存", medService.createDischargeEdu(body));
    }

    @GetMapping("/patient/discharge-edu")
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<List<Map<String, Object>>> patientDischargeEdu() {
        return ApiResponse.success(medService.patientDischargeEdu());
    }

    @PostMapping("/patient/discharge-edu/{id}/confirm")
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<Map<String, Object>> confirmDischargeEdu(@PathVariable Long id) {
        return ApiResponse.success("已确认阅读", medService.patientConfirmDischargeEdu(id));
    }
}