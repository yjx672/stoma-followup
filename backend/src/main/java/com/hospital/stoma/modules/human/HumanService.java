package com.hospital.stoma.modules.human;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class HumanService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final WorkTimeCalculator calculator;

    public HumanService(Db db, DataScopeService scope, AccessAuditService audit, WorkTimeCalculator calculator) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.calculator = calculator;
    }

    // ================= 配置：响应时效规则 =================
    public List<Map<String, Object>> listRules() {
        scope.requireAdmin();
        return db.list("SELECT r.*, u.display_name AS confirmed_by_name FROM work_order_rule r LEFT JOIN sys_user u ON u.id=r.confirmed_by " +
                "WHERE r.dept_id=? AND r.deleted=0 ORDER BY r.id DESC", scope.deptId());
    }

    @Transactional
    public Map<String, Object> createRule(Map<String, Object> body) {
        scope.requireAdmin();
        String code = Req.strReq(body, "ruleCode", "规则编码");
        if (db.count("SELECT COUNT(*) FROM work_order_rule WHERE dept_id=? AND rule_code=? AND deleted=0", scope.deptId(), code) > 0) {
            throw BizException.conflict("规则编码已存在");
        }
        int hours = Req.intVal(body, "responseLimitHours", 24);
        if (hours <= 0) throw BizException.badRequest("响应时限必须大于 0 小时");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO work_order_rule(dept_id, rule_code, dispatch_mode, response_limit_hours, overdue_highlight, allow_transfer, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), code, Req.str(body, "dispatchMode") == null ? "DEPT_POOL" : Req.str(body, "dispatchMode"), hours,
                Req.intVal(body, "overdueHighlight", 1), Req.intVal(body, "allowTransfer", 1), "PENDING_CONFIRM", 1, now, now, scope.current().getUserId());
        audit.log("HUMAN", "RULE_CREATE", "WORK_ORDER_RULE", id, "SUCCESS", "新增人工工单响应规则", null);
        return db.one("SELECT * FROM work_order_rule WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> updateRule(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> rule = requireRule(id);
        int version = Db.asInt(rule.get("version")) == null ? 1 : Db.asInt(rule.get("version"));
        if ("CONFIRMED".equals(rule.get("configStatus"))) version++;
        Integer hours = Req.intVal(body, "responseLimitHours", Db.asInt(rule.get("responseLimitHours")));
        if (hours == null || hours <= 0) throw BizException.badRequest("响应时限必须大于 0 小时");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE work_order_rule SET dispatch_mode=?, response_limit_hours=?, overdue_highlight=?, allow_transfer=?, config_status='PENDING_CONFIRM', " +
                        "version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                Req.str(body, "dispatchMode") == null ? rule.get("dispatchMode") : Req.str(body, "dispatchMode"), hours,
                Req.intVal(body, "overdueHighlight", Db.asInt(rule.get("overdueHighlight"))),
                Req.intVal(body, "allowTransfer", Db.asInt(rule.get("allowTransfer"))), version, now, id);
        audit.log("HUMAN", "RULE_UPDATE", "WORK_ORDER_RULE", id, "SUCCESS", "更新人工工单响应规则，状态重置为待确认", null);
        return db.one("SELECT * FROM work_order_rule WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> confirmRule(Long id) {
        scope.requireAdmin();
        Map<String, Object> rule = requireRule(id);
        Integer hours = Db.asInt(rule.get("responseLimitHours"));
        if (hours == null || hours <= 0) throw BizException.badRequest("响应时限必须大于 0 小时");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE work_order_rule SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                LocalDate.now(), scope.current().getUserId(), now, now, id);
        audit.log("HUMAN", "RULE_CONFIRM", "WORK_ORDER_RULE", id, "SUCCESS", "确认人工工单响应规则生效", null);
        return db.one("SELECT * FROM work_order_rule WHERE id=?", id);
    }

    private Map<String, Object> requireRule(Long id) {
        Map<String, Object> rule = db.one("SELECT * FROM work_order_rule WHERE id=? AND deleted=0", id);
        if (rule == null) throw BizException.notFound("工单响应规则不存在");
        if (!Db.asLong(rule.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室工单规则");
        return rule;
    }

    // ================= 配置：工作时间排班 =================
    public List<Map<String, Object>> listWorkTimes() {
        scope.requireAdmin();
        return db.list("SELECT w.*, u.display_name AS confirmed_by_name FROM work_time_config w LEFT JOIN sys_user u ON u.id=w.confirmed_by " +
                "WHERE w.dept_id=? AND w.deleted=0 ORDER BY w.id DESC", scope.deptId());
    }

    @Transactional
    public Map<String, Object> createWorkTime(Map<String, Object> body) {
        scope.requireAdmin();
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO work_time_config(dept_id, config_type, weekday_mask, special_date, work_start_time, work_end_time, remark, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), Req.strReq(body, "configType", "配置类型").toUpperCase(), Req.str(body, "weekdayMask"), Req.date(body, "specialDate"),
                parseTime(body.get("workStartTime")), parseTime(body.get("workEndTime")), Req.str(body, "remark"), "PENDING_CONFIRM", 1, now, now, scope.current().getUserId());
        validateWorkTimeRow(db.one("SELECT * FROM work_time_config WHERE id=?", id));
        audit.log("HUMAN", "WORKTIME_CREATE", "WORK_TIME_CONFIG", id, "SUCCESS", "新增工作时间配置", null);
        return db.one("SELECT * FROM work_time_config WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> updateWorkTime(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> c = requireWorkTime(id);
        int version = Db.asInt(c.get("version")) == null ? 1 : Db.asInt(c.get("version"));
        if ("CONFIRMED".equals(c.get("configStatus"))) version++;
        LocalDateTime now = LocalDateTime.now();
        LocalTime start = body.containsKey("workStartTime") ? parseTime(body.get("workStartTime")) : Db.asTime(c.get("workStartTime"));
        LocalTime end = body.containsKey("workEndTime") ? parseTime(body.get("workEndTime")) : Db.asTime(c.get("workEndTime"));
        String type = Req.str(body, "configType") == null ? String.valueOf(c.get("configType")) : Req.str(body, "configType").toUpperCase();
        LocalDate specialDate = body.containsKey("specialDate") ? Req.date(body, "specialDate") : Db.asDate(c.get("specialDate"));
        String mask = body.containsKey("weekdayMask") ? Req.str(body, "weekdayMask") : Req.str(c, "weekdayMask");
        db.update("UPDATE work_time_config SET config_type=?, weekday_mask=?, special_date=?, work_start_time=?, work_end_time=?, remark=?, " +
                        "config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                type, mask, specialDate, start, end,
                body.containsKey("remark") ? Req.str(body, "remark") : Req.str(c, "remark"), version, now, id);
        validateWorkTimeRow(db.one("SELECT * FROM work_time_config WHERE id=?", id));
        audit.log("HUMAN", "WORKTIME_UPDATE", "WORK_TIME_CONFIG", id, "SUCCESS", "更新工作时间配置，状态重置为待确认", null);
        return db.one("SELECT * FROM work_time_config WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> confirmWorkTime(Long id) {
        scope.requireAdmin();
        Map<String, Object> c = requireWorkTime(id);
        validateWorkTimeRow(c);
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE work_time_config SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                LocalDate.now(), scope.current().getUserId(), now, now, id);
        audit.log("HUMAN", "WORKTIME_CONFIRM", "WORK_TIME_CONFIG", id, "SUCCESS", "确认工作时间配置生效", null);
        return db.one("SELECT * FROM work_time_config WHERE id=?", id);
    }

    private Map<String, Object> requireWorkTime(Long id) {
        Map<String, Object> c = db.one("SELECT * FROM work_time_config WHERE id=? AND deleted=0", id);
        if (c == null) throw BizException.notFound("工作时间配置不存在");
        if (!Db.asLong(c.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室工作时间配置");
        return c;
    }

    private void validateWorkTimeRow(Map<String, Object> c) {
        String type = c.get("configType") == null ? "" : String.valueOf(c.get("configType")).toUpperCase();
        LocalDate specialDate = Db.asDate(c.get("specialDate"));
        boolean offType = type.contains("OFF") || type.contains("HOLIDAY") || type.contains("REST");
        if (specialDate != null) {
            if (!offType) {
                LocalTime s = Db.asTime(c.get("workStartTime"));
                LocalTime e = Db.asTime(c.get("workEndTime"));
                if (s != null && e != null && !s.isBefore(e)) throw BizException.badRequest("工作结束时间必须晚于开始时间");
            }
            return;
        }
        if (!"WEEKDAY".equals(type)) throw BizException.badRequest("非 WEEKDAY 配置必须填写特殊日期");
        if (Req.str(c, "weekdayMask") == null && c.get("weekdayMask") == null) throw BizException.badRequest("工作日配置必须填写星期掩码，例如 1,2,3,4,5");
        LocalTime s = Db.asTime(c.get("workStartTime"));
        LocalTime e = Db.asTime(c.get("workEndTime"));
        if (s == null || e == null) throw BizException.badRequest("工作日配置必须填写开始时间和结束时间");
        if (!s.isBefore(e)) throw BizException.badRequest("工作结束时间必须晚于开始时间");
    }

    private LocalTime parseTime(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        if (s.isEmpty()) return null;
        if (s.length() == 5) s = s + ":00";
        try {
            return LocalTime.parse(s, DateTimeFormatter.ofPattern("HH:mm:ss"));
        } catch (Exception e) {
            LocalTime t = Db.asTime(s);
            if (t == null) throw BizException.badRequest("时间格式应为 HH:mm 或 HH:mm:ss");
            return t;
        }
    }

    // ================= 工单 =================
    @Transactional
    public Map<String, Object> createTicketForPatient(Long patientId, Long deptId, String sourceType, Long sourceRefId,
                                                      String questionText, List<?> attachmentFileIds) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = calculator.calculateDeadline(deptId, now);
        Map<String, Object> rule = calculator.requireConfirmedRule(deptId);
        String ticketNo = generateTicketNo(now);
        long id = db.insert("INSERT INTO consult_ticket(ticket_no, patient_id, dept_id, source_type, source_ref_id, question_text, attachment_file_ids, " +
                        "status, deadline_at, is_overdue, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                ticketNo, patientId, deptId, sourceType, sourceRefId, questionText,
                attachmentFileIds == null || attachmentFileIds.isEmpty() ? null : JsonUtil.toJson(attachmentFileIds),
                "PENDING", deadline, 0, now, now, scope.current().getUserId());
        // 通知科室负责人有新建工单待认领/转派
        List<Map<String, Object>> admins = db.list("SELECT u.id FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.id JOIN sys_role r ON r.id=ur.role_id " +
                "WHERE u.dept_id=? AND u.deleted=0 AND u.status='ACTIVE' AND ur.deleted=0 AND r.role_code='DEPT_ADMIN' AND r.deleted=0", deptId);
        for (Map<String, Object> u : admins) {
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    u.get("id"), "TICKET_NEW", "新的人工咨询工单待处理",
                    "工单 " + ticketNo + " 已进入科室共享工单池，响应时限 " + rule.get("responseLimitHours") + " 个工作小时，截止 " + deadline,
                    "CONSULT_TICKET", id, 0, 1, now, now, now);
        }
        audit.log("HUMAN", "TICKET_CREATE", "CONSULT_TICKET", id, "SUCCESS", "创建人工咨询工单 " + ticketNo + "，来源 " + sourceType, null);
        return db.one("SELECT * FROM consult_ticket WHERE id=?", id);
    }

    private String generateTicketNo(LocalDateTime now) {
        String prefix = "T" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int i = 0; i < 10; i++) {
            String no = prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (db.count("SELECT COUNT(*) FROM consult_ticket WHERE ticket_no=?", no) == 0) return no;
        }
        return prefix + System.nanoTime() % 100000;
    }

    @Transactional
    public Map<String, Object> patientCreateTicket(Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw BizException.notFound("患者不存在");
        String question = Req.strReq(body, "questionText", "咨询问题");
        String sourceType = Req.str(body, "sourceType");
        if (sourceType == null) sourceType = "PATIENT_ACTIVE";
        if (!List.of("PATIENT_ACTIVE", "AI_EMERGENCY", "AI_TRANSFER", "SCALE_HIGH_RISK").contains(sourceType)) {
            throw BizException.badRequest("工单来源类型不合法");
        }
        List<?> fileIds = body.get("attachmentFileIds") instanceof List<?> l ? l : List.of();
        return createTicketForPatient(patientId, Db.asLong(patient.get("deptId")), sourceType, Req.longVal(body, "sourceRefId"), question, fileIds);
    }

    public List<Map<String, Object>> myTickets() {
        Long patientId = scope.currentPatientId();
        List<Map<String, Object>> rows = db.list("SELECT t.id, t.ticket_no, t.source_type, t.source_ref_id, t.question_text, t.attachment_file_ids, t.status, " +
                "t.assignee_id, t.claimed_at, t.deadline_at, t.is_overdue, t.reply_text, t.replied_at, t.create_time, t.update_time, " +
                "st.real_name AS assignee_name FROM consult_ticket t LEFT JOIN org_staff_profile st ON st.id=t.assignee_id " +
                "WHERE t.patient_id=? AND t.deleted=0 ORDER BY t.id DESC", patientId);
        for (Map<String, Object> r : rows) {
            r.put("overdue", ("PENDING".equals(r.get("status")) || "CLAIMED".equals(r.get("status")))
                    && Db.asDateTime(r.get("deadlineAt")) != null && Db.asDateTime(r.get("deadlineAt")).isBefore(LocalDateTime.now()));
        }
        return rows;
    }

    public Map<String, Object> myTicketDetail(Long id) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> t = db.one("SELECT t.*, st.real_name AS assignee_name FROM consult_ticket t LEFT JOIN org_staff_profile st ON st.id=t.assignee_id " +
                "WHERE t.id=? AND t.patient_id=? AND t.deleted=0", id, patientId);
        if (t == null) throw BizException.notFound("工单不存在");
        t.put("overdue", ("PENDING".equals(t.get("status")) || "CLAIMED".equals(t.get("status")))
                && Db.asDateTime(t.get("deadlineAt")) != null && Db.asDateTime(t.get("deadlineAt")).isBefore(LocalDateTime.now()));
        return t;
    }

    public PageResult<Map<String, Object>> pool(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        LocalDateTime now = LocalDateTime.now();
        StringBuilder where = new StringBuilder(" WHERE t.deleted=0 AND t.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND t.status=?"); args.add(status); }
        Boolean overdue = Req.boolVal(query, "isOverdue", null);
        if (overdue != null && overdue) {
            where.append(" AND (t.is_overdue=1 OR (t.status IN ('PENDING','CLAIMED') AND t.deadline_at < ?))");
            args.add(now);
        } else if (overdue != null && !overdue) {
            where.append(" AND t.is_overdue=0 AND NOT (t.status IN ('PENDING','CLAIMED') AND t.deadline_at < ?)");
            args.add(now);
        }
        String sourceType = Req.str(query, "sourceType");
        if (sourceType != null) { where.append(" AND t.source_type=?"); args.add(sourceType); }
        Long assigneeId = Req.longVal(query, "assigneeId");
        if (assigneeId != null) { where.append(" AND t.assignee_id=?"); args.add(assigneeId); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) {
            where.append(" AND (t.ticket_no LIKE ? OR p.patient_name LIKE ? OR t.question_text LIKE ?)");
            args.add(Req.like(keyword)); args.add(Req.like(keyword)); args.add(Req.like(keyword));
        }
        String from = " FROM consult_ticket t JOIN patient_profile p ON p.id=t.patient_id LEFT JOIN org_staff_profile st ON st.id=t.assignee_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>();
        qArgs.add(now);
        qArgs.addAll(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT t.id, t.ticket_no, t.patient_id, t.dept_id, t.source_type, t.source_ref_id, t.question_text, " +
                "t.attachment_file_ids, t.status, t.assignee_id, t.claimed_at, t.deadline_at, t.is_overdue, t.reply_text, t.replied_by, t.replied_at, t.create_time, " +
                "p.patient_name, p.phone_masked, st.real_name AS assignee_name, " +
                "CASE WHEN t.is_overdue=1 THEN 0 WHEN t.status IN ('PENDING','CLAIMED') AND t.deadline_at < ? THEN 0 ELSE 1 END AS overdue_rank" +
                from + where + " ORDER BY overdue_rank ASC, t.deadline_at ASC, t.id ASC LIMIT ? OFFSET ?", qArgs.toArray());
        for (Map<String, Object> r : rows) {
            boolean overdueNow = ("PENDING".equals(r.get("status")) || "CLAIMED".equals(r.get("status")))
                    && Db.asDateTime(r.get("deadlineAt")) != null && Db.asDateTime(r.get("deadlineAt")).isBefore(now);
            r.put("overdue", Db.asInt(r.get("isOverdue")) == 1 || overdueNow);
            r.remove("overdueRank");
        }
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> staffTicketDetail(Long id) {
        scope.requireStaff();
        Map<String, Object> t = db.one("SELECT t.*, p.patient_name, p.phone_masked, p.discharge_date, st.real_name AS assignee_name " +
                "FROM consult_ticket t JOIN patient_profile p ON p.id=t.patient_id LEFT JOIN org_staff_profile st ON st.id=t.assignee_id " +
                "WHERE t.id=? AND t.deleted=0", id);
        if (t == null) throw BizException.notFound("工单不存在");
        if (!Db.asLong(t.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室工单");
        return t;
    }

    @Transactional
    public Map<String, Object> claim(Long id) {
        scope.requireStaff();
        Map<String, Object> t = staffTicketDetail(id);
        LocalDateTime now = LocalDateTime.now();
        int updated = db.update("UPDATE consult_ticket SET assignee_id=?, status='CLAIMED', claimed_at=?, is_overdue=CASE WHEN deadline_at < ? THEN 1 ELSE is_overdue END, " +
                "update_time=? WHERE id=? AND status='PENDING' AND deleted=0", scope.staffId(), now, now, now, id);
        if (updated == 0) throw BizException.conflict("工单已被认领或状态已变化，请刷新列表");
        notifyPatient(Db.asLong(t.get("patientId")), "TICKET_CLAIMED", "人工咨询工单已接单",
                "您的人工咨询工单 " + t.get("ticketNo") + " 已由医护接单，请耐心等待回复。", id, now);
        audit.log("HUMAN", "TICKET_CLAIM", "CONSULT_TICKET", id, "SUCCESS", "医护认领工单", null);
        return staffTicketDetail(id);
    }

    @Transactional
    public Map<String, Object> transfer(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> t = staffTicketDetail(id);
        if (!List.of("PENDING", "CLAIMED").contains(String.valueOf(t.get("status")))) throw BizException.conflict("当前工单状态不可转派");
        Map<String, Object> rule = calculator.requireConfirmedRule(scope.deptId());
        if (Db.asInt(rule.get("allowTransfer")) != null && Db.asInt(rule.get("allowTransfer")) == 0) {
            throw BizException.conflict("当前工单规则不允许转派");
        }
        Long targetStaffId = Req.longReq(body, "targetStaffId", "目标医护");
        Map<String, Object> target = db.one("SELECT * FROM org_staff_profile WHERE id=? AND dept_id=? AND deleted=0", targetStaffId, scope.deptId());
        if (target == null) throw BizException.badRequest("目标医护不存在或不属于本科室");
        Long targetUserId = Db.asLong(target.get("userId"));
        String targetName = String.valueOf(target.get("realName"));
        String targetRole = db.str("SELECT r.role_code FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.id JOIN sys_role r ON r.id=ur.role_id " +
                "WHERE u.id=? AND u.deleted=0 AND u.status='ACTIVE' AND ur.deleted=0 AND r.deleted=0 LIMIT 1", targetUserId);
        if (targetRole == null || !List.of("MEDICAL", "DEPT_ADMIN").contains(targetRole)) throw BizException.badRequest("目标账号无医护角色或已停用");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE consult_ticket SET assignee_id=?, status='CLAIMED', claimed_at=COALESCE(claimed_at, ?), update_time=?, update_by=? WHERE id=?",
                targetStaffId, now, now, scope.current().getUserId(), id);
        if (targetUserId != null) {
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    targetUserId, "TICKET_TRANSFER", "人工咨询工单已转派给您",
                    "科室负责人将工单 " + t.get("ticketNo") + " 转派给您，请及时处理。", "CONSULT_TICKET", id, 0, 1, now, now, now);
        }
        audit.log("HUMAN", "TICKET_TRANSFER", "CONSULT_TICKET", id, "SUCCESS", "转派给 " + targetName, null);
        Map<String, Object> res = staffTicketDetail(id);
        res.put("transferredToName", targetName);
        return res;
    }

    @Transactional
    public Map<String, Object> reply(Long id, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> t = staffTicketDetail(id);
        if (!List.of("PENDING", "CLAIMED").contains(String.valueOf(t.get("status")))) throw BizException.conflict("该工单已回复或已关闭，请勿重复回复");
        Long assigneeId = Db.asLong(t.get("assigneeId"));
        Long myStaffId = scope.staffId();
        if (assigneeId != null && !assigneeId.equals(myStaffId) && !scope.isAdmin()) {
            throw new org.springframework.security.access.AccessDeniedException("该工单已由其他医护认领，无权回复");
        }
        String replyText = Req.strReq(body, "replyText", "回复内容");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE consult_ticket SET assignee_id=COALESCE(assignee_id, ?), status='REPLIED', claimed_at=COALESCE(claimed_at, ?), reply_text=?, " +
                        "replied_by=?, replied_at=?, is_overdue=CASE WHEN deadline_at < ? THEN 1 ELSE is_overdue END, update_time=?, update_by=? WHERE id=?",
                myStaffId, now, replyText, scope.current().getUserId(), now, now, now, scope.current().getUserId(), id);
        notifyPatient(Db.asLong(t.get("patientId")), "TICKET_REPLY", "您的人工咨询已回复",
                "您的人工咨询工单 " + t.get("ticketNo") + " 已收到医护人员回复，请查看。", id, now);
        audit.log("HUMAN", "TICKET_REPLY", "CONSULT_TICKET", id, "SUCCESS", "答复工单", null);
        return staffTicketDetail(id);
    }

    private void notifyPatient(Long patientId, String msgType, String title, String content, Long bizId, LocalDateTime now) {
        Long userId = patientId == null ? null : Db.asLong(db.str("SELECT user_id FROM patient_profile WHERE id=?", patientId));
        if (userId == null) return;
        db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                userId, msgType, title, content, "CONSULT_TICKET", bizId, 0, 1, now, now, now);
    }
}