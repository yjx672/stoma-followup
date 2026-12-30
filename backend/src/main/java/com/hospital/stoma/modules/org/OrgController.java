package com.hospital.stoma.modules.org;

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
@RequestMapping("/api/org")
public class OrgController {
    private final OrgService orgService;

    public OrgController(OrgService orgService) {
        this.orgService = orgService;
    }

    @GetMapping("/hospitals")
    public ApiResponse<List<Map<String, Object>>> listHospitals(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(orgService.listHospitals(query));
    }

    @PostMapping("/hospitals")
    public ApiResponse<Map<String, Object>> createHospital(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("医院创建成功", orgService.createHospital(body));
    }

    @PutMapping("/hospitals/{id}")
    public ApiResponse<Map<String, Object>> updateHospital(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("医院信息已更新", orgService.updateHospital(id, body));
    }

    @GetMapping("/departments")
    public ApiResponse<List<Map<String, Object>>> listDepartments(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(orgService.listDepartments(query));
    }

    @PostMapping("/departments")
    public ApiResponse<Map<String, Object>> createDepartment(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("科室创建成功", orgService.createDepartment(body));
    }

    @PutMapping("/departments/{id}")
    public ApiResponse<Map<String, Object>> updateDepartment(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("科室信息已更新", orgService.updateDepartment(id, body));
    }

    @GetMapping("/staff")
    public ApiResponse<PageResult<Map<String, Object>>> listStaff(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(orgService.listStaff(query));
    }

    @PostMapping("/staff")
    public ApiResponse<Map<String, Object>> createStaff(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("医护档案创建成功", orgService.createStaff(body));
    }

    @PutMapping("/staff/{id}")
    public ApiResponse<Map<String, Object>> updateStaff(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("医护档案已更新", orgService.updateStaff(id, body));
    }
}