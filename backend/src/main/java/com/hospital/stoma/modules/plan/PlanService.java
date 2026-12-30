package com.hospital.stoma.modules.plan;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.modules.flow.FlowService;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlanService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final FlowService flowService;

    public PlanService(Db db, DataScopeService scope, AccessAuditService audit, FlowService flowService) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.flowService = flowService;
    }

    // ================= 计划生成 =================
    @Transactional
    public List<Map<String, Object>> generate(Map<String, Object> body) {
        scope.requireStaff();
        Long patientId = Req.longReq(body, "patientId", "患者");
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate dischargeDate = Req.date(body, "dischargeDate");
        String diseaseCode = Req.str(body, "diseaseCode");
        if (dischargeDate == null) dischargeDate = Db.asDate(patient.get("dischargeDate"));
        if (diseaseCode == null) diseaseCode = Req.str(patient, "diseaseCode");
        Map<String, Object> latestSurgery = db.one("SELECT discharge_date, disease_code FROM med_surgery_record WHERE patient_id=? AND deleted=0 ORDER BY id DESC LIMIT 1", patientId);
        if (latestSurgery != null) {
            if (dischargeDate == null) dischargeDate = Db.asDate(latestSurgery.get("dischargeDate"));
            if (diseaseCode == null) diseaseCode = Req.str(latestSurgery, "diseaseCode");
        }
        if (dischargeDate == null) throw BizException.badRequest("请先录入患者手术与出院日期（D0）");
        if (diseaseCode == null) throw BizException.badRequest("请先维护患者病种编码");
        boolean force = Req.boolVal(body, "force", false);
        long activePlans = db.count("SELECT COUNT(*) FROM followup_plan WHERE patient_id=? AND deleted=0 AND plan_status IN ('PENDING','ADJUST_PENDING_APPROVAL','OVERDUE_UNVISITED')", patientId);
        if (activePlans > 0 && !force) {
            throw BizException.conflict("该患者已生成随访计划；如需按当前出院日期重新生成，请传入 force=true");
        }
        Long deptId = Db.asLong(patient.get("deptId"));
        Map<String, Object> template = db.one("SELECT * FROM followup_template WHERE dept_id=? AND disease_code=? AND is_default=1 AND config_status='CONFIRMED' AND deleted=0 ORDER BY id DESC LIMIT 1",
                deptId, diseaseCode);
        if (template == null) {
            template = db.one("SELECT * FROM followup_template WHERE dept_id=? AND disease_code=? AND config_status='CONFIRMED' AND deleted=0 ORDER BY id DESC LIMIT 1",
                    deptId, diseaseCode);
        }
        if (template == null) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前随访模板配置待医护确认");
        List<Map<String, Object>> items = db.list("SELECT * FROM followup_template_item WHERE template_id=? AND deleted=0 ORDER BY sort_order, id", template.get("id"));
        if (items.isEmpty()) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前随访模板配置待医护确认");
        for (Map<String, Object> item : items) {
            if (item.get("scaleId") != null) {
                Map<String, Object> s = db.one("SELECT config_status FROM scale WHERE id=? AND deleted=0", item.get("scaleId"));
                if (s == null || !"CONFIRMED".equals(s.get("configStatus"))) {
                    throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "当前量表配置待医护确认");
                }
            }
        }
        LocalDateTime now = LocalDateTime.now();
        if (activePlans > 0) {
            db.update("UPDATE followup_plan SET plan_status='CANCELLED', update_time=? WHERE patient_id=? AND deleted=0 AND plan_status IN ('PENDING','ADJUST_PENDING_APPROVAL','OVERDUE_UNVISITED')",
                    now, patientId);
        }
        Long ownerStaffId = Db.asLong(patient.get("ownerStaffId"));
        if (ownerStaffId == null) ownerStaffId = scope.staffId();
        db.update("UPDATE patient_profile SET discharge_date=?, disease_code=?, update_time=? WHERE id=?", dischargeDate, diseaseCode, now, patientId);
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> item : items) {
            LocalDate planDate = dischargeDate.plusDays(Db.asInt(item.get("offsetDays")) == null ? 0 : Db.asInt(item.get("offsetDays")));
            long id = db.insert("INSERT INTO followup_plan(patient_id, dept_id, owner_staff_id, template_id, template_item_id, timepoint_code, timepoint_name, " +
                            "scale_id, follow_method, origin_plan_date, plan_date, discharge_date_snap, adjust_count, plan_status, is_supplement, " +
                            "create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    patientId, deptId, ownerStaffId, template.get("id"), item.get("id"), item.get("timepointCode"), item.get("timepointName"),
                    item.get("scaleId"), item.get("defaultMethod"), planDate, planDate, dischargeDate, 0, "PENDING", 0, now, now, scope.current().getUserId());
            ids.add(id);
        }
        audit.log("PLAN", "PLAN_GENERATE", "PATIENT", patientId, "SUCCESS", "按模板生成 " + ids.size() + " 个随访计划", null);
        return db.list("SELECT pl.*, s.scale_name, p.patient_name FROM followup_plan pl LEFT JOIN scale s ON s.id=pl.scale_id " +
                "JOIN patient_profile p ON p.id=pl.patient_id WHERE pl.patient_id=? AND pl.id IN (" + placeholders(ids.size()) + ") ORDER BY pl.plan_date", concat(patientId, ids));
    }

    private String placeholders(int n) {
        return String.join(",", java.util.Collections.nCopies(n, "?"));
    }

    private Object[] concat(Object first, List<Long> rest) {
        Object[] arr = new Object[rest.size() + 1];
        arr[0] = first;
        for (int i = 0; i < rest.size(); i++) arr[i + 1] = rest.get(i);
        return arr;
    }

    /** 出院日期变更后重算未执行计划（R-03）。 */
    @Transactional
    public int recalcByDischarge(Long patientId, LocalDate oldDate, LocalDate newDate, Long operatorId) {
        if (oldDate == null || newDate == null || oldDate.equals(newDate)) return 0;
        List<Map<String, Object>> plans = db.list("SELECT pl.id, pl.plan_date, pl.plan_status, i.offset_days FROM followup_plan pl " +
                "JOIN followup_template_item i ON i.id=pl.template_item_id WHERE pl.patient_id=? AND pl.deleted=0 " +
                "AND pl.plan_status IN ('PENDING','OVERDUE_UNVISITED')", patientId);
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (Map<String, Object> plan : plans) {
            LocalDate oldPlan = Db.asDate(plan.get("planDate"));
            int offset = Db.asInt(plan.get("offsetDays")) == null ? 0 : Db.asInt(plan.get("offsetDays"));
            LocalDate newPlan = newDate.plusDays(offset);
            if (newPlan.equals(oldPlan)) continue;
            db.update("UPDATE followup_plan SET origin_plan_date=?, plan_date=?, discharge_date_snap=?, plan_status='PENDING', timeliness_status=NULL, update_time=? WHERE id=?",
                    newPlan, newPlan, newDate, now, plan.get("id"));
            db.insert("INSERT INTO followup_plan_adjust_log(plan_id, patient_id, change_type, old_plan_date, new_plan_date, reason, operator_id, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?)",
                    plan.get("id"), patientId, "DISCHARGE_RECALC", oldPlan, newPlan, "出院日期由 " + oldDate + " 变更为 " + newDate + "，自动重算未执行计划",
                    operatorId == null ? 0L : operatorId, now, now);
            count++;
        }
        return count;
    }

    // ================= 计划列表与调整 =================
    public PageResult<Map<String, Object>> listPlans(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE pl.deleted=0 AND p.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND pl.owner_staff_id=?");
            args.add(scope.staffId());
        }
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND pl.patient_id=?"); args.add(patientId); }
        String patientName = Req.str(query, "patientName");
        if (patientName != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(patientName)); }
        String planStatus = Req.str(query, "planStatus");
        if (planStatus != null) { where.append(" AND pl.plan_status=?"); args.add(planStatus); }
        String timepointCode = Req.str(query, "timepointCode");
        if (timepointCode != null) { where.append(" AND pl.timepoint_code=?"); args.add(timepointCode); }
        LocalDate dateFrom = Db.asDate(query.get("dateFrom"));
        if (dateFrom != null) { where.append(" AND pl.plan_date>=?"); args.add(dateFrom); }
        LocalDate dateTo = Db.asDate(query.get("dateTo"));
        if (dateTo != null) { where.append(" AND pl.plan_date<=?"); args.add(dateTo); }
        String from = " FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id " +
                "LEFT JOIN scale s ON s.id=pl.scale_id LEFT JOIN org_staff_profile st ON st.id=pl.owner_staff_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT pl.*, p.patient_name, p.phone_masked, p.owner_staff_id, s.scale_name, s.config_status AS scale_config_status, " +
                "st.real_name AS owner_staff_name" + from + where + " ORDER BY pl.plan_date ASC, pl.id ASC LIMIT ? OFFSET ?", qArgs.toArray());
        for (Map<String, Object> row : rows) {
            row.put("isOverdue", "OVERDUE_UNVISITED".equals(row.get("planStatus"))
                    || ("PENDING".equals(row.get("planStatus")) && Db.asDate(row.get("planDate")) != null && Db.asDate(row.get("planDate")).isBefore(LocalDate.now())));
        }
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional(noRollbackFor = BizException.class)
    public Map<String, Object> adjust(Long planId, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> plan = db.one("SELECT * FROM followup_plan WHERE id=? AND deleted=0", planId);
        if (plan == null) throw BizException.notFound("随访计划不存在");
        Map<String, Object> patient = scope.patientForStaff(Db.asLong(plan.get("patientId")));
        String status = String.valueOf(plan.get("planStatus"));
        if ("COMPLETED".equals(status) || "CANCELLED".equals(status)) throw BizException.conflict("该随访计划已完成或已取消，不能调整");
        if ("ADJUST_PENDING_APPROVAL".equals(status)) throw BizException.conflict("该随访计划已在审批中，请勿重复提交");
        LocalDate oldDate = Db.asDate(plan.get("planDate"));
        LocalDate newDate = Req.date(body, "planDate");
        if (newDate == null) throw BizException.badRequest("调整后的计划日期不能为空");
        if (newDate.equals(oldDate)) throw BizException.badRequest("调整后的日期与原计划日期相同");
        if (newDate.isBefore(LocalDate.now()) && !"OVERDUE_UNVISITED".equals(status)) {
            // 允许将未来计划调至今日及以后；补录场景请使用随访补录
            if (newDate.isBefore(LocalDate.now())) throw BizException.badRequest("新的计划日期不能早于今天");
        }
        String reason = Req.strReq(body, "reason", "调整原因");
        Map<String, Object> item = db.one("SELECT i.adjust_window_days, i.max_adjust_count, t.config_status AS template_status " +
                "FROM followup_template_item i JOIN followup_template t ON t.id=i.template_id WHERE i.id=? AND i.deleted=0", plan.get("templateItemId"));
        if (item == null) throw BizException.notFound("模板时点配置不存在");
        if (!"CONFIRMED".equals(item.get("templateStatus"))) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前随访模板配置待医护确认");
        int window = Db.asInt(item.get("adjustWindowDays")) == null ? 0 : Db.asInt(item.get("adjustWindowDays"));
        int maxAdjust = Db.asInt(item.get("maxAdjustCount")) == null ? 0 : Db.asInt(item.get("maxAdjustCount"));
        int adjustCount = Db.asInt(plan.get("adjustCount")) == null ? 0 : Db.asInt(plan.get("adjustCount"));
        long diffDays = Math.abs(ChronoUnit.DAYS.between(oldDate, newDate));
        LocalDateTime now = LocalDateTime.now();
        if (diffDays <= window && adjustCount < maxAdjust) {
            db.update("UPDATE followup_plan SET plan_date=?, adjust_count=?, plan_status='PENDING', timeliness_status=NULL, update_time=? WHERE id=?",
                    newDate, adjustCount + 1, now, planId);
            db.insert("INSERT INTO followup_plan_adjust_log(plan_id, patient_id, change_type, old_plan_date, new_plan_date, reason, operator_id, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?)",
                    planId, plan.get("patientId"), "MANUAL_ADJUST", oldDate, newDate, reason, scope.current().getUserId(), now, now);
            audit.log("PLAN", "PLAN_ADJUST", "FOLLOWUP_PLAN", planId, "SUCCESS", "计划日期 " + oldDate + " -> " + newDate + "：" + reason, null);
            return db.one("SELECT * FROM followup_plan WHERE id=?", planId);
        }
        // 超窗口或超次数 -> 转审批
        Map<String, Object> submitData = new LinkedHashMap<>();
        submitData.put("requestedPlanDate", newDate.toString());
        submitData.put("reason", reason);
        submitData.put("oldPlanDate", oldDate.toString());
        Long deptId = Db.asLong(patient.get("deptId"));
        Long instanceId = flowService.createInstance("PLAN_ADJUST_OVER", "PLAN_ADJUST", planId,
                scope.current().getUserId(), deptId, submitData);
        db.update("UPDATE followup_plan SET plan_status='ADJUST_PENDING_APPROVAL', update_time=? WHERE id=?", now, planId);
        audit.log("PLAN", "PLAN_ADJUST_SUBMIT_APPROVAL", "FOLLOWUP_PLAN", planId, "SUCCESS", "超出免审批范围，提交审批：" + reason, null);
        Map<String, Object> errorData = new LinkedHashMap<>();
        errorData.put("approvalInstanceId", instanceId);
        errorData.put("planId", planId);
        errorData.put("planStatus", "ADJUST_PENDING_APPROVAL");
        throw new BizException(ErrorCode.PLAN_ADJUST_NEED_APPROVAL, "已超出免审批范围或次数上限，已转科室负责人审批", errorData);
    }

    public List<Map<String, Object>> adjustLogs(Long planId) {
        scope.requireStaff();
        Map<String, Object> plan = db.one("SELECT patient_id FROM followup_plan WHERE id=? AND deleted=0", planId);
        if (plan == null) throw BizException.notFound("随访计划不存在");
        scope.patientForStaff(Db.asLong(plan.get("patientId")));
        return db.list("SELECT l.*, u.display_name AS operator_name FROM followup_plan_adjust_log l LEFT JOIN sys_user u ON u.id=l.operator_id " +
                "WHERE l.plan_id=? AND l.deleted=0 ORDER BY l.id DESC", planId);
    }

    // ================= 患者端计划 =================
    public List<Map<String, Object>> patientPlans() {
        Long patientId = scope.currentPatientId();
        List<Map<String, Object>> plans = db.list("SELECT pl.id, pl.timepoint_code, pl.timepoint_name, pl.scale_id, pl.follow_method, pl.origin_plan_date, pl.plan_date, " +
                "pl.plan_status, pl.timeliness_status, pl.adjust_count, pl.is_supplement, pl.completed_at, s.scale_name, s.config_status AS scale_config_status, " +
                "s.disclaimer_text, (SELECT COUNT(*) FROM followup_record r WHERE r.plan_id=pl.id AND r.deleted=0) AS has_record, " +
                "(SELECT r.id FROM followup_record r WHERE r.plan_id=pl.id AND r.deleted=0 ORDER BY r.id DESC LIMIT 1) AS record_id " +
                "FROM followup_plan pl LEFT JOIN scale s ON s.id=pl.scale_id WHERE pl.patient_id=? AND pl.deleted=0 " +
                "ORDER BY pl.plan_date ASC, pl.id ASC", patientId);
        LocalDate today = LocalDate.now();
        for (Map<String, Object> p : plans) {
            String status = String.valueOf(p.get("planStatus"));
            LocalDate planDate = Db.asDate(p.get("planDate"));
            boolean overdue = "OVERDUE_UNVISITED".equals(status) || ("PENDING".equals(status) && planDate != null && planDate.isBefore(today));
            p.put("isOverdue", overdue);
            boolean canSubmit = "PENDING".equals(status) && p.get("scaleId") != null && "CONFIRMED".equals(p.get("scaleConfigStatus"))
                    && (Db.asInt(p.get("hasRecord")) == null || Db.asInt(p.get("hasRecord")) == 0);
            p.put("canSubmit", canSubmit);
        }
        return plans;
    }

    // ================= 站内消息 =================
    public Map<String, Object> listMessages(Map<String, Object> query) {
        Long userId = scope.current().getUserId();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE m.receiver_id=? AND m.deleted=0");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        Boolean isRead = null;
        if (query.get("isRead") != null && !String.valueOf(query.get("isRead")).isBlank()) {
            isRead = Req.boolVal(query, "isRead", null);
            if (isRead != null) { where.append(" AND m.is_read=?"); args.add(isRead ? 1 : 0); }
        }
        long total = db.count("SELECT COUNT(*)" + " FROM sys_message m" + where, args.toArray());
        long unread = db.count("SELECT COUNT(*) FROM sys_message WHERE receiver_id=? AND is_read=0 AND deleted=0", userId);
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT m.id, m.receiver_id, m.msg_type, m.title, m.content, m.biz_type, m.biz_id, m.is_read, m.read_at, " +
                "m.remind_count, m.last_remind_at, m.create_time FROM sys_message m" + where + " ORDER BY m.is_read ASC, m.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("total", total);
        res.put("pageNum", pageNum);
        res.put("pageSize", pageSize);
        res.put("unreadCount", unread);
        res.put("records", rows);
        return res;
    }

    @Transactional
    public Map<String, Object> markMessageRead(Long id) {
        Long userId = scope.current().getUserId();
        Map<String, Object> msg = db.one("SELECT id FROM sys_message WHERE id=? AND receiver_id=? AND deleted=0", id, userId);
        if (msg == null) throw BizException.notFound("消息不存在");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE sys_message SET is_read=1, read_at=?, update_time=? WHERE id=?", now, now, id);
        return Req.map("id", id, "isRead", 1);
    }

    public long pushMessage(Long receiverId, String msgType, String title, String content, String bizType, Long bizId) {
        if (receiverId == null) return 0;
        LocalDateTime now = LocalDateTime.now();
        return db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                        "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                receiverId, msgType, title, content, bizType, bizId, 0, 1, now, now, now);
    }
}