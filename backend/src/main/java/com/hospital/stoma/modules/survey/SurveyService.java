package com.hospital.stoma.modules.survey;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SurveyService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public SurveyService(Db db, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
    }

    @Transactional
    public Map<String, Object> push(Map<String, Object> body) {
        scope.requireStaff();
        List<Object> rawIds = Req.list(body, "patientIds");
        Long single = Req.longVal(body, "patientId");
        if (rawIds.isEmpty() && single != null) rawIds.add(single);
        if (rawIds.isEmpty()) throw BizException.badRequest("请选择要推送满意度问卷的患者");
        Long planId = Req.longVal(body, "planId");
        LocalDateTime now = LocalDateTime.now();
        int pushed = 0, skipped = 0;
        List<Long> taskIds = new ArrayList<>();
        for (Object raw : rawIds) {
            Long patientId = Db.asLong(raw);
            if (patientId == null) continue;
            Map<String, Object> patient = scope.patientForStaff(patientId);
            if (db.count("SELECT COUNT(*) FROM survey_task WHERE patient_id=? AND dept_id=? AND status='PENDING' AND deleted=0", patientId, scope.deptId()) > 0) {
                skipped++;
                continue;
            }
            long taskId = db.insert("INSERT INTO survey_task(patient_id, dept_id, pushed_by, plan_id, status, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?)",
                    patientId, scope.deptId(), scope.current().getUserId(), planId, "PENDING", now, now, scope.current().getUserId());
            taskIds.add(taskId);
            Long userId = Db.asLong(patient.get("userId"));
            if (userId != null) {
                db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        userId, "SURVEY_PUSH", "满意度调查邀请",
                        "感谢您对本科室医疗服务的支持，诚邀您填写匿名满意度问卷，您的反馈将帮助我们持续改进服务。", "SURVEY_TASK", taskId, 0, 1, now, now, now);
            }
            pushed++;
        }
        audit.log("SURVEY", "SURVEY_PUSH", "SURVEY_TASK", null, "SUCCESS", "推送满意度问卷 " + pushed + " 份，跳过已有待填 " + skipped + " 份", null);
        return Req.map("pushedCount", pushed, "skippedCount", skipped, "taskIds", taskIds);
    }

    public List<Map<String, Object>> pending() {
        Long patientId = scope.currentPatientId();
        return db.list("SELECT id, plan_id, status, create_time FROM survey_task WHERE patient_id=? AND status='PENDING' AND deleted=0 ORDER BY id DESC", patientId);
    }

    @Transactional
    public Map<String, Object> submit(Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Long taskId = Req.longReq(body, "taskId", "满意度任务");
        Map<String, Object> task = db.one("SELECT * FROM survey_task WHERE id=? AND patient_id=? AND deleted=0", taskId, patientId);
        if (task == null) throw BizException.notFound("满意度任务不存在");
        if (!"PENDING".equals(task.get("status"))) throw BizException.conflict("该满意度问卷已提交，请勿重复提交");
        String[] opts = new String[5];
        for (int i = 1; i <= 5; i++) {
            String v = Req.strReq(body, "q" + i + "Option", "第" + i + "题选项");
            if (v.length() > 16) throw BizException.badRequest("第" + i + "题选项值过长");
            opts[i - 1] = v.toUpperCase();
        }
        String suggestion = Req.str(body, "suggestion");
        if (suggestion != null && suggestion.length() > 512) throw BizException.badRequest("建议内容不能超过 512 字");
        LocalDateTime now = LocalDateTime.now();
        int updated = db.update("UPDATE survey_task SET status='SUBMITTED', submitted_at=?, update_time=? WHERE id=? AND status='PENDING' AND deleted=0",
                now, now, taskId);
        if (updated == 0) throw BizException.conflict("该满意度问卷已提交，请勿重复提交");
        // 匿名答卷：不写 patient_id、task_id、create_by 等任何可关联患者的信息
        long responseId = db.insert("INSERT INTO survey_response(dept_id, q1_option, q2_option, q3_option, q4_option, q5_option, suggestion, submit_date, " +
                        "create_time, update_time, create_by, update_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                task.get("deptId"), opts[0], opts[1], opts[2], opts[3], opts[4], suggestion, LocalDate.now(), now, now, null, null);
        audit.log("SURVEY", "SURVEY_SUBMIT", "SURVEY_RESPONSE", responseId, "SUCCESS", "提交匿名满意度问卷", null);
        return Req.map("responseId", responseId, "submittedAt", now, "anonymous", true);
    }

    public Map<String, Object> summary(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder where = new StringBuilder(" WHERE deleted=0 AND dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        LocalDate from = Db.asDate(query.get("dateFrom"));
        if (from != null) { where.append(" AND submit_date>=?"); args.add(from); }
        LocalDate to = Db.asDate(query.get("dateTo"));
        if (to != null) { where.append(" AND submit_date<=?"); args.add(to); }
        List<Map<String, Object>> rows = db.list("SELECT q1_option, q2_option, q3_option, q4_option, q5_option FROM survey_response" + where, args.toArray());
        Map<String, Map<String, Integer>> distributions = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) distributions.put("q" + i, new LinkedHashMap<>());
        for (Map<String, Object> row : rows) {
            for (int i = 1; i <= 5; i++) {
                String key = row.get("q" + i + "Option") == null ? "" : String.valueOf(row.get("q" + i + "Option"));
                distributions.get("q" + i).merge(key, 1, Integer::sum);
            }
        }
        List<Map<String, Object>> suggestions = db.list("SELECT id, suggestion, submit_date, create_time FROM survey_response" + where +
                " AND suggestion IS NOT NULL AND suggestion <> '' ORDER BY id DESC LIMIT 100", args.toArray());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("total", rows.size());
        res.put("distributions", distributions);
        res.put("suggestionCount", db.count("SELECT COUNT(*) FROM survey_response" + where + " AND suggestion IS NOT NULL AND suggestion <> ''", args.toArray()));
        res.put("suggestions", suggestions);
        return res;
    }
}