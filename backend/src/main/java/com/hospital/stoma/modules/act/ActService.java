package com.hospital.stoma.modules.act;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.CryptoService;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ActService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final CryptoService crypto;

    public ActService(Db db, DataScopeService scope, AccessAuditService audit, CryptoService crypto) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.crypto = crypto;
    }

    // ================= 管理端：活动 =================
    public PageResult<Map<String, Object>> listActivities(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE a.deleted=0 AND a.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND a.status=?"); args.add(status); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (a.title LIKE ? OR a.location LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        long total = db.count("SELECT COUNT(*) FROM activity a" + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT a.*, (a.quota - a.enrolled_count) AS remaining_quota, " +
                "(SELECT COUNT(*) FROM activity_registration r WHERE r.activity_id=a.id AND r.status='REGISTERED' AND r.deleted=0) AS active_registered" +
                " FROM activity a" + where + " ORDER BY a.activity_time DESC, a.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> getActivity(Long id) {
        scope.requireStaff();
        Map<String, Object> a = db.one("SELECT a.*, (a.quota - a.enrolled_count) AS remaining_quota FROM activity a WHERE a.id=? AND a.deleted=0", id);
        if (a == null) throw BizException.notFound("公益活动不存在");
        if (!Db.asLong(a.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室活动");
        return a;
    }

    @Transactional
    public Map<String, Object> createActivity(Map<String, Object> body) {
        scope.requireAdmin();
        String title = Req.strReq(body, "title", "活动标题");
        LocalDateTime time = Req.dateTime(body, "activityTime");
        if (time == null) throw BizException.badRequest("活动时间不能为空");
        String location = Req.strReq(body, "location", "活动地点");
        int quota = Req.intVal(body, "quota", 0);
        if (quota <= 0) throw BizException.badRequest("活动名额必须大于 0");
        String status = Req.str(body, "status");
        if (status == null) status = "DRAFT";
        if (!List.of("DRAFT", "PUBLISHED").contains(status)) throw BizException.badRequest("活动状态仅支持 DRAFT 或 PUBLISHED");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO activity(dept_id, title, activity_time, location, quota, enrolled_count, intro, status, lock_version, create_time, update_time, create_by) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), title, time, location, quota, 0, Req.str(body, "intro"), status, 0, now, now, scope.current().getUserId());
        audit.log("ACT", "ACTIVITY_CREATE", "ACTIVITY", id, "SUCCESS", "新建公益活动：" + title, null);
        return getActivity(id);
    }

    @Transactional
    public Map<String, Object> updateActivity(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> a = getActivity(id);
        if ("CANCELLED".equals(a.get("status"))) throw BizException.conflict("已取消的活动不可编辑");
        String status = Req.str(body, "status");
        if (status == null) status = String.valueOf(a.get("status"));
        if (!List.of("DRAFT", "PUBLISHED").contains(status)) throw BizException.badRequest("活动状态仅支持 DRAFT 或 PUBLISHED，取消请使用取消活动接口");
        int quota = Req.intVal(body, "quota", Db.asInt(a.get("quota")));
        int enrolled = Db.asInt(a.get("enrolledCount")) == null ? 0 : Db.asInt(a.get("enrolledCount"));
        if (quota <= 0) throw BizException.badRequest("活动名额必须大于 0");
        if (quota < enrolled) throw BizException.badRequest("活动名额不能小于已报名人数（" + enrolled + "）");
        LocalDateTime time = Req.dateTime(body, "activityTime");
        if (time == null) time = Db.asDateTime(a.get("activityTime"));
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE activity SET title=?, activity_time=?, location=?, quota=?, intro=?, status=?, update_time=?, update_by=? WHERE id=?",
                Req.str(body, "title") == null ? a.get("title") : Req.str(body, "title"), time,
                Req.str(body, "location") == null ? a.get("location") : Req.str(body, "location"), quota,
                body.containsKey("intro") ? Req.str(body, "intro") : a.get("intro"), status, now, scope.current().getUserId(), id);
        audit.log("ACT", "ACTIVITY_UPDATE", "ACTIVITY", id, "SUCCESS", "更新公益活动", null);
        return getActivity(id);
    }

    @Transactional
    public Map<String, Object> publishActivity(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> a = getActivity(id);
        if ("CANCELLED".equals(a.get("status"))) throw BizException.conflict("已取消的活动不可发布");
        String status = Req.str(body, "status");
        if (status == null) status = "PUBLISHED";
        if (!List.of("DRAFT", "PUBLISHED").contains(status)) throw BizException.badRequest("活动发布状态仅支持 DRAFT 或 PUBLISHED");
        if ("PUBLISHED".equals(status) && Db.asDateTime(a.get("activityTime")).isBefore(LocalDateTime.now())) {
            throw BizException.badRequest("活动时间已过，无法发布");
        }
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE activity SET status=?, update_time=?, update_by=? WHERE id=?", status, now, scope.current().getUserId(), id);
        if ("PUBLISHED".equals(status)) notifyDeptPatients(id, scope.deptId(), "公益活动：" + a.get("title"),
                "科室发布了新的公益活动「" + a.get("title") + "」，时间：" + a.get("activityTime") + "，地点：" + a.get("location") + "，欢迎报名参加。", now);
        audit.log("ACT", "ACTIVITY_PUBLISH", "ACTIVITY", id, "SUCCESS", "活动状态变更为 " + status, null);
        return getActivity(id);
    }

    private void notifyDeptPatients(Long activityId, Long deptId, String title, String content, LocalDateTime now) {
        List<Map<String, Object>> patients = db.list("SELECT user_id FROM patient_profile WHERE dept_id=? AND deleted=0 AND user_id IS NOT NULL AND account_status='ACTIVE'", deptId);
        for (Map<String, Object> p : patients) {
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    p.get("userId"), "ACTIVITY", title, content, "ACTIVITY", activityId, 0, 1, now, now, now);
        }
    }

    @Transactional
    public Map<String, Object> cancelActivity(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> a = getActivity(id);
        if ("CANCELLED".equals(a.get("status"))) throw BizException.conflict("该活动已取消");
        String reason = Req.strReq(body, "reason", "取消原因");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE activity SET status='CANCELLED', cancel_reason=?, update_time=?, update_by=? WHERE id=?",
                reason, now, scope.current().getUserId(), id);
        List<Map<String, Object>> regs = db.list("SELECT r.id, r.patient_id, p.user_id FROM activity_registration r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.activity_id=? AND r.status='REGISTERED' AND r.deleted=0", id);
        db.update("UPDATE activity_registration SET status='CANCELLED_BY_STAFF', cancel_reason=?, update_time=?, update_by=? WHERE activity_id=? AND status='REGISTERED' AND deleted=0",
                reason, now, scope.current().getUserId(), id);
        for (Map<String, Object> r : regs) {
            if (r.get("userId") != null) {
                db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        r.get("userId"), "ACTIVITY_CANCELLED", "公益活动取消通知",
                        "您报名的公益活动「" + a.get("title") + "」已取消，原因：" + reason, "ACTIVITY", id, 0, 1, now, now, now);
            }
        }
        audit.log("ACT", "ACTIVITY_CANCEL", "ACTIVITY", id, "SUCCESS", "取消活动并同步 " + regs.size() + " 条报名状态：" + reason, null);
        return getActivity(id);
    }

    public List<Map<String, Object>> listRegistrations(Long activityId) {
        scope.requireAdmin();
        getActivity(activityId);
        return db.list("SELECT id, activity_id, patient_id, applicant_name, phone_masked, submitted_at, status, cancel_reason, create_time, update_time " +
                "FROM activity_registration WHERE activity_id=? AND deleted=0 ORDER BY submitted_at ASC, id ASC", activityId);
    }

    // ================= 患者端 =================
    public List<Map<String, Object>> patientActivities() {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT dept_id FROM patient_profile WHERE id=?", patientId);
        List<Map<String, Object>> rows = db.list("SELECT a.id, a.title, a.activity_time, a.location, a.quota, a.enrolled_count, a.intro, a.status, " +
                "a.cancel_reason, (a.quota - a.enrolled_count) AS remaining_quota, " +
                "(SELECT r.status FROM activity_registration r WHERE r.activity_id=a.id AND r.patient_id=? AND r.deleted=0) AS my_registration_status, " +
                "(SELECT r.id FROM activity_registration r WHERE r.activity_id=a.id AND r.patient_id=? AND r.deleted=0) AS my_registration_id " +
                "FROM activity a WHERE a.deleted=0 AND a.dept_id=? AND (a.status='PUBLISHED' OR (a.status='CANCELLED' AND EXISTS " +
                "(SELECT 1 FROM activity_registration r WHERE r.activity_id=a.id AND r.patient_id=? AND r.deleted=0))) " +
                "ORDER BY CASE WHEN a.status='PUBLISHED' THEN 0 ELSE 1 END, a.activity_time ASC, a.id DESC",
                patientId, patientId, patient.get("deptId"), patientId);
        for (Map<String, Object> r : rows) {
            boolean registered = "REGISTERED".equals(r.get("myRegistrationStatus"));
            r.put("remainingQuota", Math.max(0, Db.asInt(r.get("remainingQuota")) == null ? 0 : Db.asInt(r.get("remainingQuota"))));
            r.put("canRegister", "PUBLISHED".equals(r.get("status")) && !registered && Db.asDateTime(r.get("activityTime")).isAfter(LocalDateTime.now())
                    && Db.asInt(r.get("remainingQuota")) > 0);
            r.put("canCancel", registered && "PUBLISHED".equals(r.get("status")));
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> register(Long activityId, Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw BizException.notFound("患者不存在");
        Map<String, Object> a = db.one("SELECT * FROM activity WHERE id=? AND deleted=0", activityId);
        if (a == null || !Db.asLong(a.get("deptId")).equals(Db.asLong(patient.get("deptId")))) throw BizException.notFound("公益活动不存在");
        if (!"PUBLISHED".equals(a.get("status"))) throw BizException.conflict("活动未发布或已取消，无法报名");
        if (Db.asDateTime(a.get("activityTime")).isBefore(LocalDateTime.now())) throw BizException.conflict("活动时间已过，无法报名");
        String applicantName = Req.strReq(body, "applicantName", "报名姓名");
        String phone = Req.strReq(body, "phone", "手机号");
        crypto.validatePhone(phone);
        Map<String, Object> existing = db.one("SELECT * FROM activity_registration WHERE activity_id=? AND patient_id=? AND deleted=0", activityId, patientId);
        if (existing != null && "REGISTERED".equals(existing.get("status"))) throw BizException.conflict("您已报名该活动，请勿重复报名");
        LocalDateTime now = LocalDateTime.now();
        // 防超卖核心：单条条件更新，只有 PUBLISHED 且未满额才 +1
        int updated = db.update("UPDATE activity SET enrolled_count = enrolled_count + 1, lock_version = lock_version + 1, update_time=? " +
                "WHERE id=? AND status='PUBLISHED' AND enrolled_count < quota AND deleted=0", now, activityId);
        if (updated == 0) {
            Map<String, Object> latest = db.one("SELECT quota, enrolled_count, status FROM activity WHERE id=?", activityId);
            if (latest != null && "PUBLISHED".equals(latest.get("status")) && Db.asInt(latest.get("enrolledCount")) >= Db.asInt(latest.get("quota"))) {
                throw new BizException(ErrorCode.ACT_QUOTA_FULL, "活动名额已满", Map.of("activityId", activityId, "quota", latest.get("quota")));
            }
            throw BizException.conflict("活动状态已变化，报名失败，请刷新后重试");
        }
        String phoneMasked = crypto.maskPhone(phone);
        String phoneCipher = crypto.encryptPhone(phone);
        long regId;
        if (existing != null) {
            regId = Db.asLong(existing.get("id"));
            db.update("UPDATE activity_registration SET applicant_name=?, phone_masked=?, phone_cipher=?, submitted_at=?, status='REGISTERED', " +
                            "cancel_reason=NULL, update_time=?, update_by=? WHERE id=?",
                    applicantName, phoneMasked, phoneCipher, now, now, scope.current().getUserId(), regId);
        } else {
            regId = db.insert("INSERT INTO activity_registration(activity_id, patient_id, applicant_name, phone_masked, phone_cipher, submitted_at, status, " +
                            "create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    activityId, patientId, applicantName, phoneMasked, phoneCipher, now, "REGISTERED", now, now, scope.current().getUserId());
        }
        audit.log("ACT", "ACTIVITY_REGISTER", "ACTIVITY_REGISTRATION", regId, "SUCCESS", "患者报名公益活动 " + activityId, null);
        return db.one("SELECT r.id, r.activity_id, r.patient_id, r.applicant_name, r.phone_masked, r.submitted_at, r.status, a.title, a.activity_time, " +
                "a.location, (a.quota - a.enrolled_count) AS remaining_quota FROM activity_registration r JOIN activity a ON a.id=r.activity_id WHERE r.id=?", regId);
    }

    @Transactional
    public Map<String, Object> cancelRegistration(Long activityId) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> reg = db.one("SELECT * FROM activity_registration WHERE activity_id=? AND patient_id=? AND deleted=0", activityId, patientId);
        if (reg == null) throw BizException.notFound("未找到报名记录");
        if (!"REGISTERED".equals(reg.get("status"))) throw BizException.conflict("当前报名状态不可取消");
        LocalDateTime now = LocalDateTime.now();
        int updated = db.update("UPDATE activity_registration SET status='CANCELLED_BY_PATIENT', cancel_reason='患者主动取消', update_time=?, update_by=? " +
                "WHERE id=? AND status='REGISTERED' AND deleted=0", now, scope.current().getUserId(), reg.get("id"));
        if (updated == 0) throw BizException.conflict("报名状态已变化，请刷新后重试");
        db.update("UPDATE activity SET enrolled_count = CASE WHEN enrolled_count > 0 THEN enrolled_count - 1 ELSE 0 END, lock_version = lock_version + 1, " +
                "update_time=? WHERE id=?", now, activityId);
        audit.log("ACT", "ACTIVITY_CANCEL_REG", "ACTIVITY_REGISTRATION", Db.asLong(reg.get("id")), "SUCCESS", "患者取消活动报名并释放名额", null);
        return Req.map("activityId", activityId, "registrationId", reg.get("id"), "status", "CANCELLED_BY_PATIENT");
    }
}