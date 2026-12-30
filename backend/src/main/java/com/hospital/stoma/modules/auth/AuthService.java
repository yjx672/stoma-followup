package com.hospital.stoma.modules.auth;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.AuthPrincipal;
import com.hospital.stoma.security.DataScopeService;
import com.hospital.stoma.security.JwtService;
import com.hospital.stoma.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {
    private final Db db;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public AuthService(Db db, PasswordEncoder encoder, JwtService jwtService, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.scope = scope;
        this.audit = audit;
    }

    @Transactional
    public Map<String, Object> staffLogin(Map<String, Object> body) {
        String username = Req.strReq(body, "username", "账号");
        String password = Req.strReq(body, "password", "密码");
        Map<String, Object> user = db.one("SELECT * FROM sys_user WHERE username=? AND user_type='STAFF' AND deleted=0", username);
        if (user == null) throw new BizException(ErrorCode.BAD_REQUEST, "账号或密码错误");
        if (!"ACTIVE".equals(user.get("status"))) throw new BizException(ErrorCode.FORBIDDEN, "账号已停用，请联系管理员");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lockUntil = Db.asDateTime(user.get("lockUntil"));
        if (lockUntil != null && lockUntil.isAfter(now)) {
            throw new BizException(ErrorCode.LOGIN_LOCKED, "连续登录失败次数过多，账户已锁定，请稍后再试");
        }
        String hash = (String) user.get("passwordHash");
        if (hash == null || !encoder.matches(password, hash)) {
            int failCount = Db.asInt(user.get("loginFailCount")) == null ? 0 : Db.asInt(user.get("loginFailCount"));
            failCount++;
            if (failCount >= 5) {
                db.update("UPDATE sys_user SET login_fail_count=0, lock_until=?, update_time=? WHERE id=?",
                        now.plusMinutes(15), now, user.get("id"));
                audit.log("SECURITY", "LOGIN_LOCKED", "SYS_USER", Db.asLong(user.get("id")), "FAIL", "连续5次密码错误，锁定15分钟", null);
                throw new BizException(ErrorCode.LOGIN_LOCKED, "连续登录失败次数过多，账户已锁定，请稍后再试");
            }
            db.update("UPDATE sys_user SET login_fail_count=?, update_time=? WHERE id=?", failCount, now, user.get("id"));
            throw new BizException(ErrorCode.BAD_REQUEST, "账号或密码错误，还可尝试 " + (5 - failCount) + " 次");
        }
        // 锁定已过期则清空计数
        db.update("UPDATE sys_user SET login_fail_count=0, lock_until=NULL, last_login_at=?, update_time=? WHERE id=?",
                now, now, user.get("id"));
        Long userId = Db.asLong(user.get("id"));
        Map<String, Object> roleRow = db.one("SELECT r.id, r.role_code, r.role_name FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id " +
                "WHERE ur.user_id=? AND ur.deleted=0 AND r.deleted=0 AND r.status=1 " +
                "ORDER BY CASE r.role_code WHEN 'DEPT_ADMIN' THEN 1 ELSE 2 END LIMIT 1", userId);
        if (roleRow == null) throw new BizException(ErrorCode.FORBIDDEN, "账号未分配有效角色，请联系管理员");
        String role = String.valueOf(roleRow.get("roleCode"));
        Integer tokenVersion = Db.asInt(user.get("tokenVersion"));
        Long deptId = Db.asLong(user.get("deptId"));
        String jwt = jwtService.createToken(userId, role, deptId, tokenVersion);
        audit.log("ADM", "STAFF_LOGIN", "SYS_USER", userId, "SUCCESS", "医护账号登录", null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("jwt", jwt);
        data.put("expiresIn", jwtService.expiresInSeconds());
        data.put("pwdMustChange", Db.asInt(user.get("pwdMustChange")) == 1);
        data.put("user", buildUserInfo(user, roleRow));
        data.put("menus", menusForRole(Db.asLong(roleRow.get("id"))));
        return data;
    }

    @Transactional
    public Map<String, Object> logout() {
        AuthPrincipal p = SecurityUtils.current();
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_user SET token_version=token_version+1, update_time=? WHERE id=?", now, p.getUserId());
        audit.log("ADM", "STAFF_LOGOUT", "SYS_USER", p.getUserId(), "SUCCESS", "退出登录", null);
        return Req.map("loggedOut", true);
    }

    @Transactional
    public Map<String, Object> changePassword(Map<String, Object> body) {
        AuthPrincipal p = SecurityUtils.current();
        String oldPassword = Req.strReq(body, "oldPassword", "原密码");
        String newPassword = Req.strReq(body, "newPassword", "新密码");
        if (newPassword.length() < 8 || newPassword.length() > 32 || !newPassword.matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
            throw BizException.badRequest("新密码需为 8-32 位，且同时包含字母和数字");
        }
        if (newPassword.equals(oldPassword)) throw BizException.badRequest("新密码不能与原密码相同");
        Map<String, Object> user = db.one("SELECT password_hash, token_version, status FROM sys_user WHERE id=? AND deleted=0", p.getUserId());
        if (user == null) throw BizException.notFound("账号不存在");
        if (user.get("passwordHash") == null || !encoder.matches(oldPassword, String.valueOf(user.get("passwordHash")))) {
            throw BizException.badRequest("原密码不正确");
        }
        int newVersion = (Db.asInt(user.get("tokenVersion")) == null ? 1 : Db.asInt(user.get("tokenVersion"))) + 1;
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_user SET password_hash=?, pwd_must_change=0, token_version=?, update_time=? WHERE id=?",
                encoder.encode(newPassword), newVersion, now, p.getUserId());
        String newJwt = jwtService.createToken(p.getUserId(), p.getRole(), p.getDeptId(), newVersion);
        audit.log("ADM", "PASSWORD_CHANGE", "SYS_USER", p.getUserId(), "SUCCESS", "修改登录密码", null);
        return Req.map("jwt", newJwt, "expiresIn", jwtService.expiresInSeconds(), "pwdMustChange", false);
    }

    public Map<String, Object> me() {
        AuthPrincipal p = SecurityUtils.current();
        Map<String, Object> user = db.one("SELECT id, username, user_type, display_name, phone_masked, hospital_id, dept_id, status, pwd_must_change, token_version FROM sys_user WHERE id=? AND deleted=0", p.getUserId());
        if (user == null) throw BizException.notFound("用户不存在");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", p.getUserId());
        data.put("username", user.get("username"));
        data.put("displayName", user.get("displayName"));
        data.put("phoneMasked", user.get("phoneMasked"));
        data.put("role", p.getRole());
        data.put("deptId", p.getDeptId());
        data.put("pwdMustChange", Db.asInt(user.get("pwdMustChange")) == 1);
        Map<String, Object> dept = db.one("SELECT dept_name, hospital_id FROM org_department WHERE id=? AND deleted=0", p.getDeptId());
        if (dept != null) {
            data.put("deptName", dept.get("deptName"));
            data.put("hospitalId", dept.get("hospitalId"));
        }
        if ("PATIENT".equals(p.getRole())) {
            Map<String, Object> patient = db.one("SELECT id AS patient_id, patient_name, phone_masked, gender, disease_code, discharge_date, bind_status, account_status, dept_id " +
                    "FROM patient_profile WHERE user_id=? AND deleted=0", p.getUserId());
            if (patient != null) data.put("patient", patient);
            data.put("permissions", List.of());
            data.put("menus", List.of());
        } else {
            Map<String, Object> staff = db.one("SELECT id AS staff_id, staff_no, real_name, staff_position, title FROM org_staff_profile WHERE user_id=? AND deleted=0", p.getUserId());
            if (staff != null) data.put("staff", staff);
            Map<String, Object> roleRow = db.one("SELECT r.id, r.role_code, r.role_name FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id " +
                    "WHERE ur.user_id=? AND r.role_code=? AND ur.deleted=0 AND r.deleted=0 LIMIT 1", p.getUserId(), p.getRole());
            if (roleRow != null) {
                data.put("roleName", roleRow.get("roleName"));
                List<Map<String, Object>> menus = menusForRole(Db.asLong(roleRow.get("id")));
                data.put("menus", menus);
                data.put("permissions", collectPerms(menus));
            }
        }
        return data;
    }

    private Map<String, Object> buildUserInfo(Map<String, Object> user, Map<String, Object> roleRow) {
        Long userId = Db.asLong(user.get("id"));
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("id", userId);
        info.put("username", user.get("username"));
        info.put("displayName", user.get("displayName"));
        info.put("phoneMasked", user.get("phoneMasked"));
        info.put("role", roleRow.get("roleCode"));
        info.put("roleName", roleRow.get("roleName"));
        info.put("deptId", user.get("deptId"));
        info.put("hospitalId", user.get("hospitalId"));
        info.put("pwdMustChange", Db.asInt(user.get("pwdMustChange")) == 1);
        Map<String, Object> dept = db.one("SELECT dept_name FROM org_department WHERE id=? AND deleted=0", user.get("deptId"));
        if (dept != null) info.put("deptName", dept.get("deptName"));
        Map<String, Object> staff = db.one("SELECT id AS staff_id, staff_no, real_name, staff_position, title FROM org_staff_profile WHERE user_id=? AND deleted=0", userId);
        if (staff != null) {
            info.put("staffId", staff.get("staffId"));
            info.put("staffNo", staff.get("staffNo"));
            info.put("realName", staff.get("realName"));
            info.put("staffPosition", staff.get("staffPosition"));
        }
        return info;
    }

    public List<Map<String, Object>> menusForRole(Long roleId) {
        List<Map<String, Object>> rows = db.list("SELECT m.id, m.parent_id, m.menu_name, m.menu_type, m.route_path, m.component, m.perm_code, m.sort_order " +
                "FROM sys_role_menu rm JOIN sys_menu m ON m.id=rm.menu_id " +
                "WHERE rm.role_id=? AND rm.deleted=0 AND m.deleted=0 AND m.visible=1 ORDER BY m.sort_order, m.id", roleId);
        Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> node = new LinkedHashMap<>(r);
            node.put("children", new ArrayList<Map<String, Object>>());
            byId.put(Db.asLong(r.get("id")), node);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : byId.values()) {
            Long parentId = Db.asLong(node.get("parentId"));
            Map<String, Object> parent = parentId == null ? null : byId.get(parentId);
            if (parent == null) roots.add(node);
            else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(node);
            }
        }
        return roots;
    }

    private List<String> collectPerms(List<Map<String, Object>> menus) {
        List<String> perms = new ArrayList<>();
        for (Map<String, Object> m : menus) {
            if (m.get("permCode") != null) perms.add(String.valueOf(m.get("permCode")));
            Object children = m.get("children");
            if (children instanceof List<?> list) {
                List<Map<String, Object>> childList = new ArrayList<>();
                for (Object c : list) if (c instanceof Map<?, ?> mm) {
                    Map<String, Object> cast = new LinkedHashMap<>();
                    mm.forEach((k, v) -> cast.put(String.valueOf(k), v));
                    childList.add(cast);
                }
                perms.addAll(collectPerms(childList));
            }
        }
        return perms;
    }
}