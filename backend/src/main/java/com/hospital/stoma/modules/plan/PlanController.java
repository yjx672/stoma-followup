package com.hospital.stoma.modules.plan;

import com.hospital.stoma.common.ApiResponse;
import com.hospital.stoma.common.PageResult;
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
public class PlanController {
    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @PostMapping("/plan/generate")
    public ApiResponse<List<Map<String, Object>>> generate(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("随访计划已生成", planService.generate(body));
    }

    @GetMapping("/plan/plans")
    public ApiResponse<PageResult<Map<String, Object>>> listPlans(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(planService.listPlans(query));
    }

    @PostMapping("/plan/plans/{id}/adjust")
    public ApiResponse<Map<String, Object>> adjust(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("随访计划已调整", planService.adjust(id, body));
    }

    @GetMapping("/plan/plans/{id}/adjust-logs")
    public ApiResponse<List<Map<String, Object>>> adjustLogs(@PathVariable Long id) {
        return ApiResponse.success(planService.adjustLogs(id));
    }

    @GetMapping("/patient/plans")
    public ApiResponse<List<Map<String, Object>>> patientPlans() {
        return ApiResponse.success(planService.patientPlans());
    }

    @GetMapping("/messages")
    public ApiResponse<Map<String, Object>> listMessages(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(planService.listMessages(query));
    }

    @PutMapping("/messages/{id}/read")
    public ApiResponse<Map<String, Object>> markMessageRead(@PathVariable Long id) {
        return ApiResponse.success("消息已读", planService.markMessageRead(id));
    }
}