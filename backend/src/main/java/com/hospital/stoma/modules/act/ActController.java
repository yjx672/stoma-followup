package com.hospital.stoma.modules.act;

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
public class ActController {
    private final ActService actService;

    public ActController(ActService actService) {
        this.actService = actService;
    }

    @GetMapping("/act/activities")
    public ApiResponse<PageResult<Map<String, Object>>> listActivities(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(actService.listActivities(query));
    }

    @GetMapping("/act/activities/{id}")
    public ApiResponse<Map<String, Object>> getActivity(@PathVariable Long id) {
        return ApiResponse.success(actService.getActivity(id));
    }

    @PostMapping("/act/activities")
    public ApiResponse<Map<String, Object>> createActivity(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("公益活动已创建", actService.createActivity(body));
    }

    @PutMapping("/act/activities/{id}")
    public ApiResponse<Map<String, Object>> updateActivity(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("公益活动已更新", actService.updateActivity(id, body));
    }

    @PostMapping("/act/activities/{id}/publish")
    public ApiResponse<Map<String, Object>> publishActivity(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("公益活动发布状态已更新", actService.publishActivity(id, body));
    }

    @PostMapping("/act/activities/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancelActivity(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("公益活动已取消", actService.cancelActivity(id, body));
    }

    @GetMapping("/act/activities/{id}/registrations")
    public ApiResponse<List<Map<String, Object>>> listRegistrations(@PathVariable Long id) {
        return ApiResponse.success(actService.listRegistrations(id));
    }

    @GetMapping("/patient/activities")
    public ApiResponse<List<Map<String, Object>>> patientActivities() {
        return ApiResponse.success(actService.patientActivities());
    }

    @PostMapping("/patient/activities/{id}/register")
    public ApiResponse<Map<String, Object>> register(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("活动报名成功", actService.register(id, body));
    }

    @PostMapping("/patient/activities/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancelRegistration(@PathVariable Long id) {
        return ApiResponse.success("已取消报名并释放名额", actService.cancelRegistration(id));
    }
}