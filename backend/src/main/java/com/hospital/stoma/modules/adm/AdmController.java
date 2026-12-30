package com.hospital.stoma.modules.adm;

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
@RequestMapping("/api/adm")
public class AdmController {
    private final AdmService admService;

    public AdmController(AdmService admService) {
        this.admService = admService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResult<Map<String, Object>>> listUsers(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(admService.listUsers(query));
    }

    @PostMapping("/users")
    public ApiResponse<Map<String, Object>> createUser(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("用户创建成功", admService.createUser(body));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<Map<String, Object>> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("用户信息已更新", admService.updateUser(id, body));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<Map<String, Object>> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("账号状态已更新", admService.updateUserStatus(id, body));
    }

    @PutMapping("/users/{id}/reset-password")
    public ApiResponse<Map<String, Object>> resetPassword(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success(admService.resetPassword(id, body == null ? Map.of() : body));
    }

    @GetMapping("/roles")
    public ApiResponse<List<Map<String, Object>>> listRoles() {
        return ApiResponse.success(admService.listRoles());
    }

    @PostMapping("/roles")
    public ApiResponse<Map<String, Object>> createRole(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("角色创建成功", admService.createRole(body));
    }

    @PutMapping("/roles/{id}")
    public ApiResponse<Map<String, Object>> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("角色已更新", admService.updateRole(id, body));
    }

    @GetMapping("/menus/tree")
    public ApiResponse<List<Map<String, Object>>> menuTree() {
        return ApiResponse.success(admService.menuTree());
    }

    @GetMapping("/dicts")
    public ApiResponse<List<Map<String, Object>>> listDicts(@RequestParam(required = false) Map<String, Object> query) {
        return ApiResponse.success(admService.listDicts(query == null ? Map.of() : query));
    }

    @PostMapping("/dicts")
    public ApiResponse<Map<String, Object>> createDict(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("字典类型创建成功", admService.createDict(body));
    }

    @PutMapping("/dicts/{id}")
    public ApiResponse<Map<String, Object>> updateDict(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("字典类型已更新", admService.updateDict(id, body));
    }

    @GetMapping("/dicts/items")
    public ApiResponse<List<Map<String, Object>>> listDictItems(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(admService.listDictItems(query));
    }

    @PostMapping("/dicts/items")
    public ApiResponse<Map<String, Object>> createDictItem(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("字典项创建成功", admService.createDictItem(body));
    }

    @PutMapping("/dicts/items/{id}")
    public ApiResponse<Map<String, Object>> updateDictItem(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("字典项已更新", admService.updateDictItem(id, body));
    }

    @GetMapping("/oper-logs")
    public ApiResponse<PageResult<Map<String, Object>>> listOperLogs(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(admService.listOperLogs(query));
    }
}