package com.hospital.stoma.modules.follow;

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

import java.util.Map;

@RestController
@RequestMapping("/api")
public class FollowController {
    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @GetMapping("/follow/todos")
    public ApiResponse<PageResult<Map<String, Object>>> todos(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(followService.todos(query));
    }

    @GetMapping("/follow/records")
    public ApiResponse<PageResult<Map<String, Object>>> listRecords(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(followService.listRecords(query));
    }

    @GetMapping("/follow/records/{id}")
    public ApiResponse<Map<String, Object>> recordDetail(@PathVariable Long id) {
        return ApiResponse.success(followService.recordDetail(id));
    }

    @PostMapping("/follow/records/proxy-submit")
    public ApiResponse<Map<String, Object>> proxySubmit(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("随访记录已提交", followService.proxySubmit(body));
    }

    @PostMapping("/follow/records/supplement")
    public ApiResponse<Map<String, Object>> supplement(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("逾期补录已提交", followService.supplement(body));
    }

    @GetMapping("/patient/follow/records/{id}")
    public ApiResponse<Map<String, Object>> patientRecordDetail(@PathVariable Long id) {
        return ApiResponse.success(followService.patientRecordDetail(id));
    }

    @GetMapping("/patient/follow/plans/{planId}/draft")
    public ApiResponse<Map<String, Object>> getDraft(@PathVariable Long planId) {
        return ApiResponse.success(followService.getDraft(planId));
    }

    @PutMapping("/patient/follow/plans/{planId}/draft")
    public ApiResponse<Map<String, Object>> saveDraft(@PathVariable Long planId, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("草稿已暂存（保留 7 天）", followService.saveDraft(planId, body));
    }

    @PostMapping("/patient/follow/plans/{planId}/submit")
    public ApiResponse<Map<String, Object>> patientSubmit(@PathVariable Long planId, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("问卷已提交", followService.patientSubmit(planId, body));
    }
}