package com.hospital.stoma.security;

/** 已认证主体信息（不含任何手机号、姓名、病种等敏感字段）。 */
public class AuthPrincipal {
    private final Long userId;
    private final String role;
    private final Long deptId;
    private final Integer tokenVersion;
    private final Long staffId;

    public AuthPrincipal(Long userId, String role, Long deptId, Integer tokenVersion, Long staffId) {
        this.userId = userId;
        this.role = role;
        this.deptId = deptId;
        this.tokenVersion = tokenVersion;
        this.staffId = staffId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public Long getDeptId() {
        return deptId;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public Long getStaffId() {
        return staffId;
    }
}