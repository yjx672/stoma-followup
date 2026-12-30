package com.hospital.stoma.modules.adm;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.CryptoService;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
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
public class AdmService {
    private final Db db;
    private final PasswordEncoder encoder;
    private final CryptoService crypto;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public AdmService(Db db, PasswordEncoder encoder, CryptoService crypto, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.encoder = encoder;
        this.crypto = crypto;
        this.scope = scope;
        this.audit = audit;
    }

    // ================= 用户 =================
    public PageResult<Map<String, Object>> listUsers(Map<String, Object> query) {
        scope.requireAdmin();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE u.deleted=0 AND u.user_type='STAFF'");
        List<Object> args = new ArrayList<>();
        String keyword = Req.str(query, "keyword");
        if (keyword != null) {
            where.append(" AND (u.username LIKE ? OR u.display_name LIKE ?)");
            args.add(Req.like(keyword)); args.add(Req.like(keyword));
        }
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND u.status=?"); args.add(status); }
        Long deptId = Req.longVal(query, "deptId");
        if (deptId != null) { where.append(" AND u.dept_id=?"); args.add(deptId); }
        String roleCode = Req.str(query, "roleCode");
        if (roleCode != null) {
            where.append(" AND EXISTS (SELECT 1 FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=u.id AND ur.deleted=0 AND r.role_code=?)");
            args.add(roleCode);
        }
        long total = db.count("SELECT COUNT(*) FROM sys_user u" + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT u.id, u.username, u.display_name, u.user_type, u.phone_masked, u.hospital_id, u.dept_id, u.status, " +
                "u.pwd_must_change, u.login_fail_count, u.lock_until, u.token_version, u.last_login_at, u.create_time, d.dept_name, " +
                "sp.id AS staff_id, sp.staff_no, sp.real_name, sp.staff_position, sp.title, sp.work_status " +
                "FROM sys_user u LEFT JOIN org_department d ON d.id=u.dept_id LEFT JOIN org_staff_profile sp ON sp.user_id=u.id AND sp.deleted=0" +
                where + " ORDER BY u.id ASC LIMIT ? OFFSET ?", qArgs.toArray());
        for (Map<String, Object> row : rows) {
            List<Map<String, Object>> roles = db.list("SELECT r.id, r.role_code, r.role_name FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id " +
                    "WHERE ur.user_id=? AND ur.deleted=0 AND r.deleted=0", row.get("id"));
            row.put("roles", roles);
            row.put("roleCodes", roles.stream().map(r -> String.valueOf(r.get("roleCode"))).toList());
        }
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional
    public Map<String, Object> createUser(Map<String, Object> body) {
        scope.requireAdmin();
        String username = Req.strReq(body, "username", "登录账号");
        if (!username.matches("^[A-Za-z0-9_]{3,32}$")) throw BizException.badRequest("登录账号需为3-32位字母、数字或下划线");
        if (db.count("SELECT COUNT(*) FROM sys_user WHERE username=? AND deleted=0", username) > 0) throw BizException.conflict("登录账号已存在");
        String password = Req.str(body, "password");
        if (password == null) password = "Stoma@123";
        if (password.length() < 8 || !password.matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) throw BizException.badRequest("初始密码需至少8位且包含字母和数字");
        String displayName = Req.strReq(body, "displayName", "姓名");
        String roleCode = Req.str(body, "roleCode");
        if (roleCode == null) roleCode = "MEDICAL";
        if (!roleCode.equals("MEDICAL") && !roleCode.equals("DEPT_ADMIN")) throw BizException.badRequest("仅支持创建医护或科室负责人账号");
        Map<String, Object> role = db.one("SELECT id FROM sys_role WHERE role_code=? AND deleted=0 AND status=1", roleCode);
        if (role == null) throw BizException.badRequest("角色不存在或已停用");
        Long deptId = Req.longVal(body, "deptId");
        if (deptId == null) deptId = scope.deptId();
        Map<String, Object> dept = db.one("SELECT id, hospital_id, dept_name FROM org_department WHERE id=? AND deleted=0 AND status=1", deptId);
        if (dept == null) throw BizException.badRequest("所属科室不存在");
        String phone = Req.str(body, "phone");
        String phoneMasked = phone == null ? null : crypto.maskPhone(phone);
        LocalDateTime now = LocalDateTime.now();
        Long adminId = scope.current().getUserId();
        long userId = db.insert("INSERT INTO sys_user(username, password_hash, user_type, display_name, phone_masked, hospital_id, dept_id, status, " +
                        "pwd_must_change, login_fail_count, token_version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                username, encoder.encode(password), "STAFF", displayName, phoneMasked, dept.get("hospitalId"), deptId, "ACTIVE", 1, 0, 1, now, now, adminId);
        db.insert("INSERT INTO sys_user_role(user_id, role_id, create_time, update_time) VALUES (?,?,?,?)", userId, role.get("id"), now, now);
        // 自动建立/更新医护档案，保证业务数据归属完整
        String staffNo = Req.str(body, "staffNo");
        if (staffNo == null) staffNo = username;
        if (db.count("SELECT COUNT(*) FROM org_staff_profile WHERE hospital_id=? AND staff_no=? AND deleted=0", dept.get("hospitalId"), staffNo) > 0) {
            throw BizException.conflict("工号已存在");
        }
        String realName = Req.str(body, "realName");
        if (realName == null) realName = displayName;
        String position = Req.str(body, "staffPosition");
        if (position == null) position = "DEPT_ADMIN".equals(roleCode) ? "DEPT_HEAD" : "STOMA_THERAPIST";
        long staffId = db.insert("INSERT INTO org_staff_profile(user_id, hospital_id, dept_id, staff_no, real_name, staff_position, title, phone_masked, work_status, create_time, update_time) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                userId, dept.get("hospitalId"), deptId, staffNo, realName, position, Req.str(body, "title"), phoneMasked, 1, now, now);
        audit.log("ADM", "USER_CREATE", "SYS_USER", userId, "SUCCESS", "新增员工账号 " + username + "，角色 " + roleCode, null);
        return Req.map("id", userId, "username", username, "staffId", staffId, "initialPassword", password);
    }

    @Transactional
    public Map<String, Object> updateUser(Long userId, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> user = db.one("SELECT * FROM sys_user WHERE id=? AND user_type='STAFF' AND deleted=0", userId);
        if (user == null) throw BizException.notFound("用户不存在");
        LocalDateTime now = LocalDateTime.now();
        List<String> sets = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (body.containsKey("displayName")) { sets.add("display_name=?"); args.add(Req.strReq(body, "displayName", "姓名")); }
        if (body.containsKey("phone")) {
            String phone = Req.str(body, "phone");
            sets.add("phone_masked=?"); args.add(phone == null ? null : crypto.maskPhone(phone));
        }
        Long newDeptId = Req.longVal(body, "deptId");
        if (newDeptId != null && !newDeptId.equals(Db.asLong(user.get("deptId")))) {
            Map<String, Object> dept = db.one("SELECT id, hospital_id FROM org_department WHERE id=? AND deleted=0", newDeptId);
            if (dept == null) throw BizException.badRequest("科室不存在");
            sets.add("dept_id=?"); args.add(newDeptId);
            sets.add("hospital_id=?"); args.add(dept.get("hospitalId"));
            sets.add("token_version=token_version+1");
        }
        if (!sets.isEmpty()) {
            sets.add("update_time=?"); args.add(now); args.add(userId);
            db.update("UPDATE sys_user SET " + String.join(", ", sets) + " WHERE id=?", args.toArray());
        }
        String roleCode = Req.str(body, "roleCode");
        if (roleCode != null) {
            Map<String, Object> role = db.one("SELECT id FROM sys_role WHERE role_code=? AND deleted=0", roleCode);
            if (role == null || roleCode.equals("PATIENT")) throw BizException.badRequest("角色不合法");
            db.update("UPDATE sys_user_role SET deleted=1, update_time=? WHERE user_id=? AND deleted=0", now, userId);
            db.insert("INSERT INTO sys_user_role(user_id, role_id, create_time, update_time) VALUES (?,?,?,?)", userId, role.get("id"), now, now);
            db.update("UPDATE sys_user SET token_version=token_version+1, update_time=? WHERE id=?", now, userId);
        }
        Map<String, Object> staff = db.one("SELECT id FROM org_staff_profile WHERE user_id=? AND deleted=0", userId);
        if (staff != null) {
            List<String> ss = new ArrayList<>();
            List<Object> sa = new ArrayList<>();
            if (body.containsKey("realName")) { ss.add("real_name=?"); sa.add(Req.str(body, "realName")); }
            if (body.containsKey("staffNo")) { ss.add("staff_no=?"); sa.add(Req.str(body, "staffNo")); }
            if (body.containsKey("staffPosition")) { ss.add("staff_position=?"); sa.add(Req.str(body, "staffPosition")); }
            if (body.containsKey("title")) { ss.add("title=?"); sa.add(Req.str(body, "title")); }
            if (newDeptId != null) {
                ss.add("dept_id=?"); sa.add(newDeptId);
                Map<String, Object> d = db.one("SELECT hospital_id FROM org_department WHERE id=?", newDeptId);
                if (d != null) { ss.add("hospital_id=?"); sa.add(d.get("hospitalId")); }
            }
            if (!ss.isEmpty()) {
                ss.add("update_time=?"); sa.add(now); sa.add(staff.get("id"));
                db.update("UPDATE org_staff_profile SET " + String.join(", ", ss) + " WHERE id=?", sa.toArray());
            }
        }
        audit.log("ADM", "USER_UPDATE", "SYS_USER", userId, "SUCCESS", "编辑员工账号", null);
        Map<String, Object> updated = db.one("SELECT id, username, display_name, dept_id, status, pwd_must_change FROM sys_user WHERE id=?", userId);
        return updated;
    }

    @Transactional
    public Map<String, Object> updateUserStatus(Long userId, Map<String, Object> body) {
        scope.requireAdmin();
        if (userId.equals(scope.current().getUserId())) throw BizException.badRequest("不能停用当前登录账号");
        String status = Req.strReq(body, "status", "状态");
        if (!status.equals("ACTIVE") && !status.equals("DISABLED")) throw BizException.badRequest("状态仅支持 ACTIVE 或 DISABLED");
        Map<String, Object> user = db.one("SELECT id FROM sys_user WHERE id=? AND user_type='STAFF' AND deleted=0", userId);
        if (user == null) throw BizException.notFound("用户不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_user SET status=?, token_version=token_version+1, update_time=? WHERE id=?", status, now, userId);
        if (status.equals("DISABLED")) {
            db.update("UPDATE org_staff_profile SET work_status=0, update_time=? WHERE user_id=? AND deleted=0", now, userId);
        } else {
            db.update("UPDATE org_staff_profile SET work_status=1, update_time=? WHERE user_id=? AND deleted=0", now, userId);
        }
        audit.log("ADM", "USER_STATUS", "SYS_USER", userId, "SUCCESS", "账号状态变更为 " + status, null);
        return Req.map("id", userId, "status", status);
    }

    @Transactional
    public Map<String, Object> resetPassword(Long userId, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> user = db.one("SELECT id FROM sys_user WHERE id=? AND user_type='STAFF' AND deleted=0", userId);
        if (user == null) throw BizException.notFound("用户不存在");
        String newPassword = Req.str(body, "newPassword");
        if (newPassword == null) newPassword = "Stoma@123";
        if (newPassword.length() < 8 || !newPassword.matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
            throw BizException.badRequest("新密码需至少8位且包含字母和数字");
        }
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_user SET password_hash=?, pwd_must_change=1, token_version=token_version+1, login_fail_count=0, lock_until=NULL, update_time=? WHERE id=?",
                encoder.encode(newPassword), now, userId);
        audit.log("ADM", "USER_RESET_PASSWORD", "SYS_USER", userId, "SUCCESS", "重置员工初始密码", null);
        return Req.map("id", userId, "initialPassword", newPassword, "pwdMustChange", true);
    }

    // ================= 角色 =================
    public List<Map<String, Object>> listRoles() {
        scope.requireAdmin();
        List<Map<String, Object>> roles = db.list("SELECT id, role_code, role_name, data_scope, status, create_time FROM sys_role WHERE deleted=0 ORDER BY id");
        for (Map<String, Object> role : roles) {
            role.put("menuIds", db.list("SELECT menu_id FROM sys_role_menu WHERE role_id=? AND deleted=0", role.get("id"))
                    .stream().map(m -> Db.asLong(m.get("menuId"))).toList());
        }
        return roles;
    }

    @Transactional
    public Map<String, Object> createRole(Map<String, Object> body) {
        scope.requireAdmin();
        String code = Req.strReq(body, "roleCode", "角色编码").toUpperCase();
        if (db.count("SELECT COUNT(*) FROM sys_role WHERE role_code=? AND deleted=0", code) > 0) throw BizException.conflict("角色编码已存在");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO sys_role(role_code, role_name, data_scope, status, create_time, update_time) VALUES (?,?,?,?,?,?)",
                code, Req.strReq(body, "roleName", "角色名称"), Req.str(body, "dataScope") == null ? "ASSIGNED" : Req.str(body, "dataScope"),
                Req.intVal(body, "status", 1), now, now);
        saveRoleMenus(id, body.get("menuIds"), now);
        audit.log("ADM", "ROLE_CREATE", "SYS_ROLE", id, "SUCCESS", "新增角色 " + code, null);
        return Req.map("id", id, "roleCode", code);
    }

    @Transactional
    public Map<String, Object> updateRole(Long roleId, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> role = db.one("SELECT * FROM sys_role WHERE id=? AND deleted=0", roleId);
        if (role == null) throw BizException.notFound("角色不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_role SET role_name=?, data_scope=?, status=?, update_time=? WHERE id=?",
                Req.str(body, "roleName") == null ? role.get("roleName") : Req.str(body, "roleName"),
                Req.str(body, "dataScope") == null ? role.get("dataScope") : Req.str(body, "dataScope"),
                Req.intVal(body, "status", Db.asInt(role.get("status"))), now, roleId);
        if (body.containsKey("menuIds")) {
            db.update("UPDATE sys_role_menu SET deleted=1, update_time=? WHERE role_id=? AND deleted=0", now, roleId);
            saveRoleMenus(roleId, body.get("menuIds"), now);
        }
        audit.log("ADM", "ROLE_UPDATE", "SYS_ROLE", roleId, "SUCCESS", "编辑角色及菜单权限", null);
        return Req.map("id", roleId);
    }

    private void saveRoleMenus(Long roleId, Object menuIdsObj, LocalDateTime now) {
        if (!(menuIdsObj instanceof List<?> list)) return;
        for (Object item : list) {
            Long menuId = Db.asLong(item);
            if (menuId == null) continue;
            if (db.count("SELECT COUNT(*) FROM sys_role_menu WHERE role_id=? AND menu_id=? AND deleted=0", roleId, menuId) == 0) {
                db.insert("INSERT INTO sys_role_menu(role_id, menu_id, create_time, update_time) VALUES (?,?,?,?)", roleId, menuId, now, now);
            }
        }
    }

    public List<Map<String, Object>> menuTree() {
        scope.requireStaff();
        List<Map<String, Object>> rows = db.list("SELECT id, parent_id, menu_name, menu_type, route_path, component, perm_code, sort_order, visible " +
                "FROM sys_menu WHERE deleted=0 AND visible=1 ORDER BY sort_order, id");
        Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> node = new LinkedHashMap<>(r);
            node.put("children", new ArrayList<Map<String, Object>>());
            byId.put(Db.asLong(r.get("id")), node);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : byId.values()) {
            Long pid = Db.asLong(node.get("parentId"));
            Map<String, Object> parent = pid == null ? null : byId.get(pid);
            if (parent == null) roots.add(node);
            else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(node);
            }
        }
        return roots;
    }

    // ================= 字典 =================
    public List<Map<String, Object>> listDicts(Map<String, Object> query) {
        scope.requireStaff();
        List<Map<String, Object>> types = db.list("SELECT id, dict_code, dict_name, status, remark FROM sys_dict_type WHERE deleted=0 ORDER BY id");
        for (Map<String, Object> type : types) {
            type.put("items", db.list("SELECT id, dict_type_id, dict_code, item_value, item_label, sort_order, status FROM sys_dict_item " +
                    "WHERE dict_code=? AND deleted=0 ORDER BY sort_order, id", type.get("dictCode")));
        }
        return types;
    }

    @Transactional
    public Map<String, Object> createDict(Map<String, Object> body) {
        scope.requireAdmin();
        String dictCode = Req.strReq(body, "dictCode", "字典编码");
        if (db.count("SELECT COUNT(*) FROM sys_dict_type WHERE dict_code=? AND deleted=0", dictCode) > 0) throw BizException.conflict("字典编码已存在");
        if (!dictCode.matches("^[a-z][a-z0-9_]{1,63}$")) throw BizException.badRequest("字典编码需为小写字母、数字和下划线");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO sys_dict_type(dict_code, dict_name, status, remark, create_time, update_time) VALUES (?,?,?,?,?,?)",
                dictCode, Req.strReq(body, "dictName", "字典名称"), 1, Req.str(body, "remark"), now, now);
        if (body.get("items") instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> m) {
                    Map<String, Object> im = new LinkedHashMap<>();
                    m.forEach((k, v) -> im.put(String.valueOf(k), v));
                    String value = Req.str(im, "itemValue");
                    String label = Req.str(im, "itemLabel");
                    if (value != null && label != null && db.count("SELECT COUNT(*) FROM sys_dict_item WHERE dict_code=? AND item_value=? AND deleted=0", dictCode, value) == 0) {
                        db.insert("INSERT INTO sys_dict_item(dict_type_id, dict_code, item_value, item_label, sort_order, status, create_time, update_time) VALUES (?,?,?,?,?,?,?,?)",
                                id, dictCode, value, label, Req.intVal(im, "sortOrder", 0), Req.intVal(im, "status", 1), now, now);
                    }
                }
            }
        }
        audit.log("ADM", "DICT_CREATE", "SYS_DICT_TYPE", id, "SUCCESS", "新增字典 " + dictCode, null);
        return Req.map("id", id, "dictCode", dictCode);
    }

    @Transactional
    public Map<String, Object> updateDict(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> type = db.one("SELECT * FROM sys_dict_type WHERE id=? AND deleted=0", id);
        if (type == null) throw BizException.notFound("字典类型不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_dict_type SET dict_name=?, status=?, remark=?, update_time=? WHERE id=?",
                Req.str(body, "dictName") == null ? type.get("dictName") : Req.str(body, "dictName"),
                Req.intVal(body, "status", Db.asInt(type.get("status"))), body.containsKey("remark") ? Req.str(body, "remark") : type.get("remark"), now, id);
        audit.log("ADM", "DICT_UPDATE", "SYS_DICT_TYPE", id, "SUCCESS", "编辑字典类型", null);
        return Req.map("id", id);
    }

    public List<Map<String, Object>> listDictItems(Map<String, Object> query) {
        scope.requireStaff();
        String dictCode = Req.str(query, "dictCode");
        Long typeId = Req.longVal(query, "dictTypeId");
        if (dictCode != null) {
            return db.list("SELECT id, dict_type_id, dict_code, item_value, item_label, sort_order, status FROM sys_dict_item " +
                    "WHERE dict_code=? AND deleted=0 ORDER BY sort_order, id", dictCode);
        }
        if (typeId != null) {
            return db.list("SELECT id, dict_type_id, dict_code, item_value, item_label, sort_order, status FROM sys_dict_item " +
                    "WHERE dict_type_id=? AND deleted=0 ORDER BY sort_order, id", typeId);
        }
        return db.list("SELECT id, dict_type_id, dict_code, item_value, item_label, sort_order, status FROM sys_dict_item WHERE deleted=0 ORDER BY dict_code, sort_order");
    }

    @Transactional
    public Map<String, Object> createDictItem(Map<String, Object> body) {
        scope.requireAdmin();
        String dictCode = Req.strReq(body, "dictCode", "字典编码");
        Map<String, Object> type = db.one("SELECT id FROM sys_dict_type WHERE dict_code=? AND deleted=0", dictCode);
        if (type == null) throw BizException.badRequest("字典类型不存在");
        String value = Req.strReq(body, "itemValue", "字典项值");
        if (db.count("SELECT COUNT(*) FROM sys_dict_item WHERE dict_code=? AND item_value=? AND deleted=0", dictCode, value) > 0) throw BizException.conflict("字典项值已存在");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO sys_dict_item(dict_type_id, dict_code, item_value, item_label, sort_order, status, ext_json, create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?)",
                type.get("id"), dictCode, value, Req.strReq(body, "itemLabel", "字典项名称"), Req.intVal(body, "sortOrder", 0),
                Req.intVal(body, "status", 1), body.get("extJson") == null ? null : JsonUtil.toJson(body.get("extJson")), now, now);
        audit.log("ADM", "DICT_ITEM_CREATE", "SYS_DICT_ITEM", id, "SUCCESS", "新增字典项 " + dictCode + ":" + value, null);
        return Req.map("id", id);
    }

    @Transactional
    public Map<String, Object> updateDictItem(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> item = db.one("SELECT * FROM sys_dict_item WHERE id=? AND deleted=0", id);
        if (item == null) throw BizException.notFound("字典项不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_dict_item SET item_value=?, item_label=?, sort_order=?, status=?, update_time=? WHERE id=?",
                Req.str(body, "itemValue") == null ? item.get("itemValue") : Req.str(body, "itemValue"),
                Req.str(body, "itemLabel") == null ? item.get("itemLabel") : Req.str(body, "itemLabel"),
                Req.intVal(body, "sortOrder", Db.asInt(item.get("sortOrder"))),
                Req.intVal(body, "status", Db.asInt(item.get("status"))), now, id);
        audit.log("ADM", "DICT_ITEM_UPDATE", "SYS_DICT_ITEM", id, "SUCCESS", "编辑字典项", null);
        return Req.map("id", id);
    }

    // ================= 操作日志 =================
    public PageResult<Map<String, Object>> listOperLogs(Map<String, Object> query) {
        scope.requireAdmin();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE l.deleted=0");
        List<Object> args = new ArrayList<>();
        String module = Req.str(query, "module");
        if (module != null) { where.append(" AND l.module=?"); args.add(module); }
        String action = Req.str(query, "action");
        if (action != null) { where.append(" AND l.action=?"); args.add(action); }
        String resultStatus = Req.str(query, "resultStatus");
        if (resultStatus != null) { where.append(" AND l.result_status=?"); args.add(resultStatus); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (l.action LIKE ? OR l.content LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        long total = db.count("SELECT COUNT(*) FROM sys_oper_log l" + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT l.id, l.operator_id, l.operator_role, l.dept_id, l.module, l.action, l.biz_type, l.biz_id, " +
                "l.request_method, l.request_uri, l.client_ip, l.result_status, l.content, l.cost_ms, l.create_time, u.display_name AS operator_name " +
                "FROM sys_oper_log l LEFT JOIN sys_user u ON u.id=l.operator_id" + where + " ORDER BY l.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }
}