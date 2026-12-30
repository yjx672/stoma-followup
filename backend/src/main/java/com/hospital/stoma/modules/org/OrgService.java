package com.hospital.stoma.modules.org;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.CryptoService;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.modules.adm.AdmService;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OrgService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final AdmService admService;
    private final CryptoService crypto;

    public OrgService(Db db, DataScopeService scope, AccessAuditService audit, AdmService admService, CryptoService crypto) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.admService = admService;
        this.crypto = crypto;
    }

    // ================= 医院 =================
    public List<Map<String, Object>> listHospitals(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder sql = new StringBuilder("SELECT id, hospital_code, hospital_name, level_name, status, create_time FROM org_hospital WHERE deleted=0");
        List<Object> args = new ArrayList<>();
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { sql.append(" AND (hospital_name LIKE ? OR hospital_code LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        String status = Req.str(query, "status");
        if (status != null) { sql.append(" AND status=?"); args.add(status); }
        sql.append(" ORDER BY id");
        return db.list(sql.toString(), args.toArray());
    }

    @Transactional
    public Map<String, Object> createHospital(Map<String, Object> body) {
        scope.requireAdmin();
        String code = Req.strReq(body, "hospitalCode", "医院编码");
        if (db.count("SELECT COUNT(*) FROM org_hospital WHERE hospital_code=? AND deleted=0", code) > 0) throw BizException.conflict("医院编码已存在");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO org_hospital(hospital_code, hospital_name, level_name, status, create_time, update_time) VALUES (?,?,?,?,?,?)",
                code, Req.strReq(body, "hospitalName", "医院名称"), Req.str(body, "levelName"), Req.intVal(body, "status", 1), now, now);
        audit.log("ORG", "HOSPITAL_CREATE", "ORG_HOSPITAL", id, "SUCCESS", "新增医院 " + body.get("hospitalName"), null);
        return Req.map("id", id);
    }

    @Transactional
    public Map<String, Object> updateHospital(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> h = db.one("SELECT * FROM org_hospital WHERE id=? AND deleted=0", id);
        if (h == null) throw BizException.notFound("医院不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE org_hospital SET hospital_name=?, level_name=?, status=?, update_time=? WHERE id=?",
                Req.str(body, "hospitalName") == null ? h.get("hospitalName") : Req.str(body, "hospitalName"),
                body.containsKey("levelName") ? Req.str(body, "levelName") : h.get("levelName"),
                Req.intVal(body, "status", Db.asInt(h.get("status"))), now, id);
        audit.log("ORG", "HOSPITAL_UPDATE", "ORG_HOSPITAL", id, "SUCCESS", "编辑医院信息", null);
        return Req.map("id", id);
    }

    // ================= 科室 =================
    public List<Map<String, Object>> listDepartments(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder sql = new StringBuilder("SELECT d.id, d.hospital_id, d.dept_code, d.dept_name, d.is_pilot, d.status, d.create_time, h.hospital_name " +
                "FROM org_department d LEFT JOIN org_hospital h ON h.id=d.hospital_id WHERE d.deleted=0");
        List<Object> args = new ArrayList<>();
        Long hospitalId = Req.longVal(query, "hospitalId");
        if (hospitalId != null) { sql.append(" AND d.hospital_id=?"); args.add(hospitalId); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { sql.append(" AND (d.dept_name LIKE ? OR d.dept_code LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        String status = Req.str(query, "status");
        if (status != null) { sql.append(" AND d.status=?"); args.add(status); }
        sql.append(" ORDER BY d.id");
        return db.list(sql.toString(), args.toArray());
    }

    @Transactional
    public Map<String, Object> createDepartment(Map<String, Object> body) {
        scope.requireAdmin();
        Long hospitalId = Req.longReq(body, "hospitalId", "所属医院");
        if (db.one("SELECT id FROM org_hospital WHERE id=? AND deleted=0", hospitalId) == null) throw BizException.badRequest("所属医院不存在");
        String code = Req.strReq(body, "deptCode", "科室编码");
        if (db.count("SELECT COUNT(*) FROM org_department WHERE hospital_id=? AND dept_code=? AND deleted=0", hospitalId, code) > 0) throw BizException.conflict("科室编码已存在");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO org_department(hospital_id, dept_code, dept_name, is_pilot, status, create_time, update_time) VALUES (?,?,?,?,?,?,?)",
                hospitalId, code, Req.strReq(body, "deptName", "科室名称"), Req.intVal(body, "isPilot", 0), Req.intVal(body, "status", 1), now, now);
        audit.log("ORG", "DEPT_CREATE", "ORG_DEPARTMENT", id, "SUCCESS", "新增科室 " + body.get("deptName"), null);
        return Req.map("id", id);
    }

    @Transactional
    public Map<String, Object> updateDepartment(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> d = db.one("SELECT * FROM org_department WHERE id=? AND deleted=0", id);
        if (d == null) throw BizException.notFound("科室不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE org_department SET dept_name=?, is_pilot=?, status=?, update_time=? WHERE id=?",
                Req.str(body, "deptName") == null ? d.get("deptName") : Req.str(body, "deptName"),
                Req.intVal(body, "isPilot", Db.asInt(d.get("isPilot"))),
                Req.intVal(body, "status", Db.asInt(d.get("status"))), now, id);
        audit.log("ORG", "DEPT_UPDATE", "ORG_DEPARTMENT", id, "SUCCESS", "编辑科室信息", null);
        return Req.map("id", id);
    }

    // ================= 医护档案 =================
    public PageResult<Map<String, Object>> listStaff(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE s.deleted=0");
        List<Object> args = new ArrayList<>();
        if (!scope.isAdmin()) {
            where.append(" AND s.dept_id=?");
            args.add(scope.deptId());
        }
        Long deptId = Req.longVal(query, "deptId");
        if (deptId != null && scope.isAdmin()) { where.append(" AND s.dept_id=?"); args.add(deptId); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (s.real_name LIKE ? OR s.staff_no LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        String position = Req.str(query, "staffPosition");
        if (position != null) { where.append(" AND s.staff_position=?"); args.add(position); }
        String from = " FROM org_staff_profile s LEFT JOIN org_department d ON d.id=s.dept_id LEFT JOIN sys_user u ON u.id=s.user_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT s.id, s.user_id, s.hospital_id, s.dept_id, s.staff_no, s.real_name, s.staff_position, s.title, " +
                "s.phone_masked, s.work_status, s.create_time, d.dept_name, u.username, u.status AS account_status, u.pwd_must_change " +
                from + where + " ORDER BY s.id LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional
    public Map<String, Object> createStaff(Map<String, Object> body) {
        scope.requireAdmin();
        if (Req.str(body, "roleCode") == null) body.put("roleCode", "MEDICAL");
        if (Req.str(body, "displayName") == null && Req.str(body, "realName") != null) body.put("displayName", Req.str(body, "realName"));
        if (Req.str(body, "realName") == null && Req.str(body, "displayName") != null) body.put("realName", Req.str(body, "displayName"));
        Map<String, Object> created = admService.createUser(body);
        Long userId = Db.asLong(created.get("id"));
        Map<String, Object> staff = db.one("SELECT id, user_id, staff_no, real_name, staff_position, dept_id FROM org_staff_profile WHERE user_id=? AND deleted=0", userId);
        staff.put("initialPassword", created.get("initialPassword"));
        audit.log("ORG", "STAFF_CREATE", "ORG_STAFF_PROFILE", Db.asLong(staff.get("id")), "SUCCESS", "新增医护人员档案", null);
        return staff;
    }

    @Transactional
    public Map<String, Object> updateStaff(Long staffId, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> staff = db.one("SELECT * FROM org_staff_profile WHERE id=? AND deleted=0", staffId);
        if (staff == null) throw BizException.notFound("医护档案不存在");
        LocalDateTime now = LocalDateTime.now();
        List<String> sets = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (body.containsKey("realName")) { sets.add("real_name=?"); args.add(Req.strReq(body, "realName", "姓名")); }
        if (body.containsKey("staffNo")) { sets.add("staff_no=?"); args.add(Req.strReq(body, "staffNo", "工号")); }
        if (body.containsKey("staffPosition")) { sets.add("staff_position=?"); args.add(Req.str(body, "staffPosition")); }
        if (body.containsKey("title")) { sets.add("title=?"); args.add(Req.str(body, "title")); }
        if (body.containsKey("phone")) {
            String phone = Req.str(body, "phone");
            sets.add("phone_masked=?"); args.add(phone == null ? null : crypto.maskPhone(phone));
            db.update("UPDATE sys_user SET phone_masked=?, update_time=? WHERE id=?", phone == null ? null : crypto.maskPhone(phone), now, staff.get("userId"));
        }
        if (body.containsKey("workStatus")) {
            Integer ws = Req.intVal(body, "workStatus", 1);
            sets.add("work_status=?"); args.add(ws);
            db.update("UPDATE sys_user SET status=?, token_version=token_version+1, update_time=? WHERE id=?",
                    ws == 1 ? "ACTIVE" : "DISABLED", now, staff.get("userId"));
        }
        if (body.containsKey("deptId")) {
            Long deptId = Req.longVal(body, "deptId");
            Map<String, Object> d = db.one("SELECT id, hospital_id FROM org_department WHERE id=? AND deleted=0", deptId);
            if (d == null) throw BizException.badRequest("科室不存在");
            sets.add("dept_id=?"); args.add(deptId);
            sets.add("hospital_id=?"); args.add(d.get("hospitalId"));
            db.update("UPDATE sys_user SET dept_id=?, hospital_id=?, token_version=token_version+1, update_time=? WHERE id=?",
                    deptId, d.get("hospitalId"), now, staff.get("userId"));
        }
        if (body.containsKey("displayName")) {
            db.update("UPDATE sys_user SET display_name=?, update_time=? WHERE id=?", Req.str(body, "displayName"), now, staff.get("userId"));
        }
        if (!sets.isEmpty()) {
            sets.add("update_time=?"); args.add(now); args.add(staffId);
            db.update("UPDATE org_staff_profile SET " + String.join(", ", sets) + " WHERE id=?", args.toArray());
        }
        audit.log("ORG", "STAFF_UPDATE", "ORG_STAFF_PROFILE", staffId, "SUCCESS", "编辑医护档案", null);
        return db.one("SELECT s.*, d.dept_name FROM org_staff_profile s LEFT JOIN org_department d ON d.id=s.dept_id WHERE s.id=?", staffId);
    }
}