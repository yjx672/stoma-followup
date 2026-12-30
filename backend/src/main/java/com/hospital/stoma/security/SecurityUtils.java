package com.hospital.stoma.security;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static AuthPrincipal currentOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        Object principal = auth.getPrincipal();
        if (principal instanceof AuthPrincipal p) return p;
        return null;
    }

    public static AuthPrincipal current() {
        AuthPrincipal p = currentOrNull();
        if (p == null) throw new BizException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        return p;
    }

    public static boolean hasRole(String role) {
        AuthPrincipal p = currentOrNull();
        return p != null && role.equals(p.getRole());
    }

    public static boolean isStaff() {
        AuthPrincipal p = currentOrNull();
        return p != null && ("MEDICAL".equals(p.getRole()) || "DEPT_ADMIN".equals(p.getRole()));
    }

    public static boolean isAdmin() {
        return hasRole("DEPT_ADMIN");
    }
}