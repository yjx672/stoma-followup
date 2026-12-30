package com.hospital.stoma.modules.auth;

import com.hospital.stoma.common.ApiResponse;
import com.hospital.stoma.modules.bind.BindService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService authService;
    private final BindService bindService;

    public AuthController(AuthService authService, BindService bindService) {
        this.authService = authService;
        this.bindService = bindService;
    }

    @PostMapping("/auth/staff/login")
    public ApiResponse<Map<String, Object>> staffLogin(@RequestBody Map<String, Object> body) {
        return ApiResponse.success(authService.staffLogin(body));
    }

    @PostMapping("/auth/staff/logout")
    public ApiResponse<Map<String, Object>> logout() {
        return ApiResponse.success(authService.logout());
    }

    @PutMapping("/auth/staff/password")
    public ApiResponse<Map<String, Object>> changePassword(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("密码修改成功", authService.changePassword(body));
    }

    @GetMapping("/auth/me")
    public ApiResponse<Map<String, Object>> me() {
        return ApiResponse.success(authService.me());
    }

    @PostMapping("/public/patient/bind")
    public ApiResponse<Map<String, Object>> bind(@RequestBody Map<String, Object> body,
                                                 @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ApiResponse.success("绑定成功", bindService.bind(body, userAgent));
    }

    @PostMapping("/public/patient/auto-login")
    public ApiResponse<Map<String, Object>> autoLogin(@RequestHeader(value = "X-Patient-Token", required = false) String patientToken) {
        return ApiResponse.success(bindService.autoLogin(patientToken));
    }
}