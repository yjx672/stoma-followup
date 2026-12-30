package com.hospital.stoma.modules.follow;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.modules.plan.PlanService;
import com.hospital.stoma.modules.scale.ScaleScoringService;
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
public class FollowService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final ScaleScoringService scoring;
    private final PlanService planService;

    public FollowService(Db db, DataScopeService scope, AccessAuditService audit, ScaleScoringService scoring, PlanService planService) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.scoring = scoring;
        this.planService = planService;
    }

    // ================= 医护待访列表 =================
    public PageResult<Map<String, Object>> todos(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        LocalDate today = LocalDate.now();
        StringBuilder where = new StringBuilder(" WHERE pl.deleted=0 AND p.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND pl.owner_staff_id=?");
            args.add(scope.staffId());
        } else {
            Long ownerStaffId = Req.longVal(query, "ownerStaffId");
            if (ownerStaffId != null) { where.append(" AND pl.owner_staff_id=?"); args.add(ownerStaffId); }
        }
        String planStatus = Req.str(query, "planStatus");
        if (planStatus != null) {
            where.append(" AND pl.plan_status=?"); args.add(planStatus);
        } else {
            where.append(" AND pl.plan_status IN ('PENDING','OVERDUE_UNVISITED','ADJUST_PENDING_APPROVAL')");
        }
        String patientName = Req.str(query, "patientName");
        if (patientName != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(patientName)); }
        String timepointCode = Req.str(query, "timepointCode");
        if (timepointCode != null) { where.append(" AND pl.timepoint_code=?"); args.add(timepointCode); }
        LocalDate dateFrom = Db.asDate(query.get("dateFrom"));
        if (dateFrom != null) { where.append(" AND pl.plan_date>=?"); args.add(dateFrom); }
        LocalDate dateTo = Db.asDate(query.get("dateTo"));
        if (dateTo != null) { where.append(" AND pl.plan_date<=?"); args.add(dateTo); }
        String from = " FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id LEFT JOIN scale s ON s.id=pl.scale_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>();
        qArgs.add(today); qArgs.add(today.plusDays(1)); qArgs.add(today);
        qArgs.addAll(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT pl.*, p.patient_name, p.phone_masked, p.owner_staff_id, p.discharge_date, s.scale_name, " +
                "s.config_status AS scale_config_status, " +
                "CASE WHEN pl.plan_date=? THEN 0 WHEN pl.plan_date=? THEN 1 WHEN pl.plan_date<? THEN 2 ELSE 3 END AS priority_order" +
                from + where + " ORDER BY priority_order ASC, pl.plan_date ASC, pl.id ASC LIMIT ? OFFSET ?", qArgs.toArray());
        for (Map<String, Object> row : rows) {
            LocalDate planDate = Db.asDate(row.get("planDate"));
            boolean overdue = "OVERDUE_UNVISITED".equals(row.get("planStatus")) || (planDate != null && planDate.isBefore(today));
            row.put("isOverdue", overdue);
            row.put("isDueToday", planDate != null && planDate.equals(today));
            row.put("isTomorrow", planDate != null && planDate.equals(today.plusDays(1)));
            row.remove("priorityOrder");
        }
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    // ================= 随访记录查询 =================
    public PageResult<Map<String, Object>> listRecords(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE r.deleted=0 AND r.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND pl.owner_staff_id=?");
            args.add(scope.staffId());
        }
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND r.patient_id=?"); args.add(patientId); }
        String patientName = Req.str(query, "patientName");
        if (patientName != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(patientName)); }
        String timeliness = Req.str(query, "timelinessStatus");
        if (timeliness != null) { where.append(" AND r.timeliness_status=?"); args.add(timeliness); }
        String timepointCode = Req.str(query, "timepointCode");
        if (timepointCode != null) { where.append(" AND pl.timepoint_code=?"); args.add(timepointCode); }
        Boolean supplement = Req.boolVal(query, "isSupplement", null);
        if (supplement != null) { where.append(" AND r.is_supplement=?"); args.add(supplement ? 1 : 0); }
        LocalDate dateFrom = Db.asDate(query.get("dateFrom"));
        if (dateFrom != null) { where.append(" AND r.submit_time>=?"); args.add(dateFrom.atStartOfDay()); }
        LocalDate dateTo = Db.asDate(query.get("dateTo"));
        if (dateTo != null) { where.append(" AND r.submit_time<?"); args.add(dateTo.plusDays(1).atStartOfDay()); }
        String from = " FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id JOIN followup_plan pl ON pl.id=r.plan_id " +
                "LEFT JOIN scale s ON s.id=r.scale_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT r.id, r.plan_id, r.patient_id, r.dept_id, r.scale_id, r.scale_version, r.submit_role, r.submit_user_id, " +
                "r.submit_time, r.timeliness_status, r.is_supplement, r.supplement_reason, r.total_score, r.dimension_scores_json, r.matched_rule_id, " +
                "r.risk_level, r.suggest_human, r.tip_text_snap, r.staff_note, r.create_time, p.patient_name, p.phone_masked, " +
                "pl.timepoint_code, pl.timepoint_name, pl.origin_plan_date, pl.plan_date, s.scale_name" +
                from + where + " ORDER BY r.submit_time DESC, r.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> recordDetail(Long id) {
        scope.requireStaff();
        Map<String, Object> record = db.one("SELECT r.*, p.patient_name, p.phone_masked, pl.timepoint_code, pl.timepoint_name, pl.origin_plan_date, " +
                "pl.plan_date, s.scale_name, u.display_name AS submit_user_name " +
                "FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id JOIN followup_plan pl ON pl.id=r.plan_id " +
                "LEFT JOIN scale s ON s.id=r.scale_id LEFT JOIN sys_user u ON u.id=r.submit_user_id WHERE r.id=? AND r.deleted=0", id);
        if (record == null) throw BizException.notFound("随访记录不存在");
        scope.patientForStaff(Db.asLong(record.get("patientId")));
        record.put("dimensionScores", JsonUtil.parseMap(record.get("dimensionScoresJson") == null ? null : String.valueOf(record.get("dimensionScoresJson"))));
        record.put("answers", db.list("SELECT a.id, a.scale_item_id, a.scale_option_id, a.option_text_snap, a.score, a.text_answer, " +
                "i.item_no, i.question_text, i.dimension_name FROM followup_record_answer a LEFT JOIN scale_item i ON i.id=a.scale_item_id " +
                "WHERE a.record_id=? AND a.deleted=0 ORDER BY i.item_no, a.id", id));
        return record;
    }

    public Map<String, Object> patientRecordDetail(Long id) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> record = db.one("SELECT r.id, r.plan_id, r.scale_id, r.submit_role, r.submit_time, r.timeliness_status, r.is_supplement, " +
                "r.total_score, r.dimension_scores_json, r.risk_level, r.suggest_human, r.tip_text_snap, r.staff_note, r.create_time, " +
                "pl.timepoint_code, pl.timepoint_name, pl.plan_date, s.scale_name " +
                "FROM followup_record r JOIN followup_plan pl ON pl.id=r.plan_id LEFT JOIN scale s ON s.id=r.scale_id " +
                "WHERE r.id=? AND r.patient_id=? AND r.deleted=0", id, patientId);
        if (record == null) throw BizException.notFound("随访记录不存在");
        record.put("dimensionScores", JsonUtil.parseMap(record.get("dimensionScoresJson") == null ? null : String.valueOf(record.get("dimensionScoresJson"))));
        record.put("answers", db.list("SELECT a.id, a.scale_item_id, a.scale_option_id, a.option_text_snap, a.score, a.text_answer, " +
                "i.item_no, i.question_text, i.dimension_name FROM followup_record_answer a LEFT JOIN scale_item i ON i.id=a.scale_item_id " +
                "WHERE a.record_id=? AND a.deleted=0 ORDER BY i.item_no, a.id", id));
        return record;
    }

    // ================= 医护代录 / 补录 =================
    @Transactional
    public Map<String, Object> proxySubmit(Map<String, Object> body) {
        scope.requireStaff();
        Long planId = Req.longReq(body, "planId", "随访计划");
        Map<String, Object> plan = db.one("SELECT * FROM followup_plan WHERE id=? AND deleted=0", planId);
        if (plan == null) throw BizException.notFound("随访计划不存在");
        Map<String, Object> patient = scope.patientForStaff(Db.asLong(plan.get("patientId")));
        String status = String.valueOf(plan.get("planStatus"));
        if ("OVERDUE_UNVISITED".equals(status)) throw BizException.conflict("该计划已逾期，请使用逾期补录并填写补录原因");
        if ("COMPLETED".equals(status)) throw BizException.conflict("该随访计划已完成，不能重复提交");
        if ("CANCELLED".equals(status) || "ADJUST_PENDING_APPROVAL".equals(status)) throw BizException.conflict("该随访计划当前状态不可提交");
        return doSubmit(plan, patient, Req.maps(body, "answers"), "MEDICAL", scope.current().getUserId(), 0, null,
                Req.str(body, "remark"));
    }

    @Transactional
    public Map<String, Object> supplement(Map<String, Object> body) {
        scope.requireStaff();
        Long planId = Req.longReq(body, "planId", "随访计划");
        String reason = Req.strReq(body, "supplementReason", "补录原因");
        Map<String, Object> plan = db.one("SELECT * FROM followup_plan WHERE id=? AND deleted=0", planId);
        if (plan == null) throw BizException.notFound("随访计划不存在");
        Map<String, Object> patient = scope.patientForStaff(Db.asLong(plan.get("patientId")));
        String status = String.valueOf(plan.get("planStatus"));
        if ("COMPLETED".equals(status)) throw BizException.conflict("该随访计划已完成，不能重复提交");
        if ("CANCELLED".equals(status) || "ADJUST_PENDING_APPROVAL".equals(status)) throw BizException.conflict("该随访计划当前状态不可补录");
        return doSubmit(plan, patient, Req.maps(body, "answers"), "MEDICAL", scope.current().getUserId(), 1, reason,
                Req.str(body, "remark"));
    }

    // ================= 患者端草稿与提交 =================
    public Map<String, Object> getDraft(Long planId) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> plan = patientPlan(planId, patientId);
        Map<String, Object> draft = db.one("SELECT * FROM followup_draft WHERE plan_id=? AND patient_id=? AND deleted=0 AND expire_at>?",
                planId, patientId, LocalDateTime.now());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("planId", planId);
        res.put("scaleId", plan.get("scaleId"));
        res.put("hasDraft", draft != null);
        if (draft != null) {
            res.put("id", draft.get("id"));
            res.put("currentItemNo", draft.get("currentItemNo"));
            res.put("answers", JsonUtil.parseList(draft.get("answersJson") == null ? null : String.valueOf(draft.get("answersJson"))));
            res.put("expireAt", draft.get("expireAt"));
            res.put("updateTime", draft.get("updateTime"));
        } else {
            res.put("currentItemNo", 1);
            res.put("answers", new ArrayList<>());
        }
        return res;
    }

    @Transactional
    public Map<String, Object> saveDraft(Long planId, Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> plan = patientPlan(planId, patientId);
        if (!"PENDING".equals(plan.get("planStatus"))) throw BizException.conflict("当前随访计划不可暂存草稿");
        if (plan.get("scaleId") == null) throw BizException.badRequest("该随访时点无随访问卷");
        Object answers = body.get("answers");
        if (answers == null) answers = new ArrayList<>();
        int currentItemNo = Req.intVal(body, "currentItemNo", 1);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireAt = now.plusDays(7);
        db.update("UPDATE followup_draft SET deleted=1, update_time=? WHERE plan_id=? AND patient_id=? AND deleted=0 AND expire_at<=?", now, planId, patientId, now);
        Map<String, Object> existing = db.one("SELECT id FROM followup_draft WHERE plan_id=? AND patient_id=? AND deleted=0", planId, patientId);
        long id;
        if (existing != null) {
            id = Db.asLong(existing.get("id"));
            db.update("UPDATE followup_draft SET scale_id=?, current_item_no=?, answers_json=?, expire_at=?, update_time=?, update_by=? WHERE id=?",
                    plan.get("scaleId"), currentItemNo, JsonUtil.toJson(answers), expireAt, now, scope.current().getUserId(), id);
        } else {
            id = db.insert("INSERT INTO followup_draft(plan_id, patient_id, scale_id, current_item_no, answers_json, expire_at, create_time, update_time, create_by) " +
                            "VALUES (?,?,?,?,?,?,?,?,?)",
                    planId, patientId, plan.get("scaleId"), currentItemNo, JsonUtil.toJson(answers), expireAt, now, now, scope.current().getUserId());
        }
        return Req.map("id", id, "planId", planId, "currentItemNo", currentItemNo, "expireAt", expireAt);
    }

    @Transactional
    public Map<String, Object> patientSubmit(Long planId, Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> plan = patientPlan(planId, patientId);
        if (!"PENDING".equals(plan.get("planStatus"))) {
            if ("OVERDUE_UNVISITED".equals(plan.get("planStatus"))) throw BizException.conflict("该随访计划已逾期，请联系主管医护进行补录");
            if ("COMPLETED".equals(plan.get("planStatus"))) throw BizException.conflict("该随访计划已完成，不能重复提交");
            throw BizException.conflict("当前随访计划状态不可提交");
        }
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=?", patientId);
        return doSubmit(plan, patient, Req.maps(body, "answers"), "PATIENT", scope.current().getUserId(), 0, null, null);
    }

    private Map<String, Object> patientPlan(Long planId, Long patientId) {
        Map<String, Object> plan = db.one("SELECT * FROM followup_plan WHERE id=? AND patient_id=? AND deleted=0", planId, patientId);
        if (plan == null) throw new org.springframework.security.access.AccessDeniedException("无权访问该随访计划");
        return plan;
    }

    private Map<String, Object> doSubmit(Map<String, Object> plan, Map<String, Object> patient, List<Map<String, Object>> answers,
                                         String submitRole, Long submitUserId, int isSupplement, String supplementReason, String staffNote) {
        Long planId = Db.asLong(plan.get("id"));
        if (db.count("SELECT COUNT(*) FROM followup_record WHERE plan_id=? AND deleted=0", planId) > 0) {
            throw BizException.conflict("该随访计划已有正式随访记录，不能重复提交");
        }
        Long scaleId = Db.asLong(plan.get("scaleId"));
        if (scaleId == null) throw BizException.badRequest("该时点未绑定量表，无需填写问卷");
        Map<String, Object> result = scoring.score(scaleId, answers);
        LocalDate planDate = Db.asDate(plan.get("planDate"));
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> itemCfg = db.one("SELECT overdue_grace_days FROM followup_template_item WHERE id=?", plan.get("templateItemId"));
        if (itemCfg == null || Db.asInt(itemCfg.get("overdueGraceDays")) == null) {
            throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前随访模板配置待医护确认");
        }
        int graceDays = Db.asInt(itemCfg.get("overdueGraceDays"));
        String timeliness = calcTimeliness(planDate, now, graceDays);
        if (isSupplement == 1 && "ONTIME".equals(timeliness)) timeliness = "DELAYED";
        if (isSupplement == 0 && "OVERDUE".equals(timeliness)) {
            if ("PATIENT".equals(submitRole)) throw BizException.conflict("该随访计划已超过延迟容忍期，请联系主管医护进行补录");
            throw BizException.conflict("该计划已超过延迟容忍期，请使用逾期补录并填写补录原因");
        }
        BigDecimalHolder total = new BigDecimalHolder(result.get("totalScore"));
        int suggestHuman = Db.asInt(result.get("suggestHuman")) == null ? 0 : Db.asInt(result.get("suggestHuman"));
        Long recordId = db.insert("INSERT INTO followup_record(plan_id, patient_id, dept_id, scale_id, scale_version, submit_role, submit_user_id, submit_time, " +
                        "timeliness_status, is_supplement, supplement_reason, total_score, dimension_scores_json, matched_rule_id, risk_level, " +
                        "suggest_human, tip_text_snap, staff_note, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                planId, plan.get("patientId"), plan.get("deptId"), scaleId, Db.asInt(result.get("scaleVersion")) == null ? 1 : Db.asInt(result.get("scaleVersion")),
                submitRole, submitUserId, now, timeliness, isSupplement, supplementReason, total.value,
                JsonUtil.toJson(result.get("dimensionScores")), Db.asLong(result.get("matchedRuleId")), result.get("riskLevel"),
                suggestHuman, result.get("tipText"), staffNote, now, now, submitUserId);
        List<Map<String, Object>> answerRows = Db.castList(result.get("answers"));
        for (Map<String, Object> a : answerRows) {
            db.insert("INSERT INTO followup_record_answer(record_id, scale_item_id, scale_option_id, option_text_snap, score, text_answer, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?)",
                    recordId, a.get("scaleItemId"), a.get("scaleOptionId"), a.get("optionTextSnap"), new BigDecimalHolder(a.get("score")).value, a.get("textAnswer"), now, now);
        }
        db.update("UPDATE followup_plan SET plan_status='COMPLETED', timeliness_status=?, is_supplement=?, completed_at=?, update_time=? WHERE id=?",
                timeliness, isSupplement, now, now, planId);
        db.update("UPDATE followup_draft SET deleted=1, update_time=? WHERE plan_id=? AND patient_id=? AND deleted=0", now, planId, plan.get("patientId"));
        if (suggestHuman == 1) {
            Long ownerStaffId = Db.asLong(patient.get("ownerStaffId"));
            Long ownerUserId = ownerStaffId == null ? null : Db.asLong(db.str("SELECT user_id FROM org_staff_profile WHERE id=?", ownerStaffId));
            if (ownerUserId == null) ownerUserId = Db.asLong(db.str("SELECT user_id FROM sys_user WHERE dept_id=? AND user_type='STAFF' AND id IN " +
                    "(SELECT ur.user_id FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE r.role_code='DEPT_ADMIN' AND ur.deleted=0) AND deleted=0 ORDER BY id LIMIT 1", plan.get("deptId")));
            planService.pushMessage(ownerUserId, "SCALE_HIGH_RISK", "量表高风险管理提醒",
                    "患者 " + patient.get("patientName") + " 的 " + plan.get("timepointName") + " 随访结果提示：" + result.get("tipText") +
                            "（总分 " + result.get("totalScore") + "，风险等级 " + result.get("riskLevel") + "），请关注并及时跟进。",
                    "FOLLOWUP_RECORD", recordId);
        }
        audit.log("FOLLOW", isSupplement == 1 ? "FOLLOW_SUPPLEMENT" : "FOLLOW_SUBMIT", "FOLLOWUP_RECORD", recordId, "SUCCESS",
                "提交随访问卷 " + plan.get("timepointName") + "，总分 " + result.get("totalScore") + "，及时性 " + timeliness, null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("recordId", recordId);
        out.put("planId", planId);
        out.put("scaleId", scaleId);
        out.put("scaleName", result.get("scaleName"));
        out.put("scaleVersion", result.get("scaleVersion"));
        out.put("totalScore", result.get("totalScore"));
        out.put("dimensionScores", result.get("dimensionScores"));
        out.put("riskLevel", result.get("riskLevel"));
        out.put("suggestHuman", suggestHuman);
        out.put("tipText", result.get("tipText"));
        out.put("timelinessStatus", timeliness);
        out.put("isSupplement", isSupplement);
        out.put("matchedRuleId", result.get("matchedRuleId"));
        return out;
    }

    private String calcTimeliness(LocalDate planDate, LocalDateTime submitTime, int graceDays) {
        if (planDate == null) return "ONTIME";
        LocalDate submitDate = submitTime.toLocalDate();
        if (!submitDate.isAfter(planDate)) return "ONTIME";
        long lateDays = ChronoUnit.DAYS.between(planDate, submitDate);
        return lateDays <= graceDays ? "DELAYED" : "OVERDUE";
    }

    private static class BigDecimalHolder {
        final java.math.BigDecimal value;

        BigDecimalHolder(Object o) {
            if (o instanceof java.math.BigDecimal b) value = b;
            else if (o == null) value = java.math.BigDecimal.ZERO;
            else value = new java.math.BigDecimal(String.valueOf(o));
        }
    }
}