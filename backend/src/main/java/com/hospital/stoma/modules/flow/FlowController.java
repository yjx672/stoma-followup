package com.hospital.stoma.modules.flow;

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
public class FlowController {
    private final FlowService flowService;

    public FlowController(FlowService flowService) {
        this.flowService = flowService;
    }

    @GetMapping("/flow/defs")
    public ApiResponse<List<Map<String, Object>>> listDefs() {
        return ApiResponse.success(flowService.listDefs());
    }

    @PostMapping("/flow/defs")
    public ApiResponse<Map<String, Object>> createDef(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("审批流已创建", flowService.createDef(body));
    }

    @PutMapping("/flow/defs/{id}")
    public ApiResponse<Map<String, Object>> updateDef(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("审批流已更新", flowService.updateDef(id, body));
    }

    @PostMapping("/flow/defs/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmDef(@PathVariable Long id) {
        return ApiResponse.success("审批流已确认生效", flowService.confirmDef(id));
    }

    @GetMapping({"/flow/instances/todos", "/flow/todos"})
    public ApiResponse<List<Map<String, Object>>> todos() {
        return ApiResponse.success(flowService.todos());
    }

    @PostMapping("/flow/instances/{id}/action")
    public ApiResponse<Map<String, Object>> action(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("审批处理完成", flowService.action(id, body));
    }

    @PostMapping({"/patient/cancellation-requests", "/patient/cancellations"})
    public ApiResponse<Map<String, Object>> applyCancellation(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("注销申请已提交", flowService.applyCancellation(body));
    }

    @GetMapping({"/patient/cancellation-requests/me", "/patient/cancellations"})
    public ApiResponse<List<Map<String, Object>>> myCancellations() {
        return ApiResponse.success(flowService.myCancellations());
    }

    @GetMapping({"/flow/cancellations", "/cancellations"})
    public ApiResponse<PageResult<Map<String, Object>>> listCancellations(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(flowService.listCancellations(query));
    }

    @PostMapping({"/flow/cancellations/{id}/execute-anonymize", "/cancellations/{id}/execute-anonymize"})
    public ApiResponse<Map<String, Object>> executeAnonymize(@PathVariable Long id) {
        return ApiResponse.success("数据匿名化已完成", flowService.executeAnonymize(id));
    }
}