package com.hospital.stoma.modules.human;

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
public class HumanController {
    private final HumanService humanService;

    public HumanController(HumanService humanService) {
        this.humanService = humanService;
    }

    @PostMapping("/patient/tickets")
    public ApiResponse<Map<String, Object>> createTicket(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("人工咨询工单已提交", humanService.patientCreateTicket(body));
    }

    @GetMapping("/patient/tickets")
    public ApiResponse<List<Map<String, Object>>> myTickets() {
        return ApiResponse.success(humanService.myTickets());
    }

    @GetMapping("/patient/tickets/{id}")
    public ApiResponse<Map<String, Object>> myTicketDetail(@PathVariable Long id) {
        return ApiResponse.success(humanService.myTicketDetail(id));
    }

    @GetMapping("/human/tickets")
    public ApiResponse<PageResult<Map<String, Object>>> pool(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(humanService.pool(query));
    }

    @GetMapping("/human/tickets/{id}")
    public ApiResponse<Map<String, Object>> ticketDetail(@PathVariable Long id) {
        return ApiResponse.success(humanService.staffTicketDetail(id));
    }

    @PostMapping("/human/tickets/{id}/claim")
    public ApiResponse<Map<String, Object>> claim(@PathVariable Long id) {
        return ApiResponse.success("工单已认领", humanService.claim(id));
    }

    @PostMapping("/human/tickets/{id}/transfer")
    public ApiResponse<Map<String, Object>> transfer(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("工单已转派", humanService.transfer(id, body));
    }

    @PostMapping("/human/tickets/{id}/reply")
    public ApiResponse<Map<String, Object>> reply(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("工单已回复", humanService.reply(id, body));
    }

    @GetMapping("/human/rules")
    public ApiResponse<List<Map<String, Object>>> listRules() {
        return ApiResponse.success(humanService.listRules());
    }

    @PostMapping("/human/rules")
    public ApiResponse<Map<String, Object>> createRule(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("响应时效规则已创建", humanService.createRule(body));
    }

    @PutMapping("/human/rules/{id}")
    public ApiResponse<Map<String, Object>> updateRule(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("响应时效规则已更新", humanService.updateRule(id, body));
    }

    @PostMapping("/human/rules/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmRule(@PathVariable Long id) {
        return ApiResponse.success("响应时效规则已确认生效", humanService.confirmRule(id));
    }

    @GetMapping("/human/work-times")
    public ApiResponse<List<Map<String, Object>>> listWorkTimes() {
        return ApiResponse.success(humanService.listWorkTimes());
    }

    @PostMapping("/human/work-times")
    public ApiResponse<Map<String, Object>> createWorkTime(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("工作时间配置已创建", humanService.createWorkTime(body));
    }

    @PutMapping("/human/work-times/{id}")
    public ApiResponse<Map<String, Object>> updateWorkTime(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("工作时间配置已更新", humanService.updateWorkTime(id, body));
    }

    @PostMapping("/human/work-times/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmWorkTime(@PathVariable Long id) {
        return ApiResponse.success("工作时间配置已确认生效", humanService.confirmWorkTime(id));
    }
}