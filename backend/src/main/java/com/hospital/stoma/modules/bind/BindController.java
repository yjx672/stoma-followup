package com.hospital.stoma.modules.bind;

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

import java.util.Map;

@RestController
@RequestMapping("/api")
public class BindController {
    private final BindService bindService;

    public BindController(BindService bindService) {
        this.bindService = bindService;
    }

    @PostMapping("/bind/codes")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> generateCode(@RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success("绑定码生成成功", bindService.generateCode(body == null ? Map.of() : body));
    }

    @GetMapping("/bind/codes")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<PageResult<Map<String, Object>>> listCodes(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(bindService.listCodes(query));
    }

    @PostMapping("/bind/patients/{id}/unbind")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> unbind(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success("解绑成功", bindService.unbind(id, body == null ? Map.of() : body));
    }

    @PostMapping("/bind/patients/{id}/rebind")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> rebind(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("改绑成功", bindService.rebind(id, body));
    }

    @PostMapping("/bind/patients/{id}/reset")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> reset(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success("重置成功", bindService.reset(id, body == null ? Map.of() : body));
    }

    @PostMapping("/bind/patients/merge")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> merge(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("档案合并成功", bindService.merge(body));
    }

    @GetMapping("/bind/logs")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<PageResult<Map<String, Object>>> listLogs(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(bindService.listLogs(query));
    }

    @GetMapping("/patients")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<PageResult<Map<String, Object>>> listPatients(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(bindService.listPatients(query));
    }

    @GetMapping("/patients/{id}")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> getPatient(@PathVariable Long id) {
        return ApiResponse.success(bindService.getPatient(id));
    }

    @PostMapping("/patients")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> createPatient(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("患者建档成功", bindService.createPatient(body));
    }

    @PutMapping("/patients/{id}")
    @PreAuthorize("hasAnyRole('MEDICAL','DEPT_ADMIN')")
    public ApiResponse<Map<String, Object>> updatePatient(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("患者档案已更新", bindService.updatePatient(id, body));
    }
}