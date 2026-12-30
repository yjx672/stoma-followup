package com.hospital.stoma.modules.report;

import com.hospital.stoma.common.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/report/patients/{patientId}/generate")
    public ApiResponse<Map<String, Object>> generate(@PathVariable Long patientId, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success("康复报告快照已生成", reportService.generate(patientId, body == null ? new java.util.LinkedHashMap<>() : body));
    }

    @GetMapping("/report/patients/{patientId}")
    public ApiResponse<List<Map<String, Object>>> listForPatient(@PathVariable Long patientId) {
        return ApiResponse.success(reportService.listForPatientStaff(patientId));
    }

    @GetMapping("/report/dept/stats")
    public ApiResponse<Map<String, Object>> deptStats(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(reportService.deptStats(query));
    }

    @GetMapping("/report/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(reportService.detailStaff(id));
    }

    @GetMapping("/report/{id}/export-pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] bytes = reportService.exportPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(bytes.length)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename("rehab-report-" + id + ".pdf", StandardCharsets.UTF_8).build().toString())
                .body(bytes);
    }

    @GetMapping("/patient/reports")
    public ApiResponse<List<Map<String, Object>>> patientReports() {
        return ApiResponse.success(reportService.patientReports());
    }

    @GetMapping("/patient/reports/{id}")
    public ApiResponse<Map<String, Object>> patientReportDetail(@PathVariable Long id) {
        return ApiResponse.success(reportService.patientReportDetail(id));
    }
}