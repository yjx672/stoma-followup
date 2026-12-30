package com.hospital.stoma.modules.report;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.PdfService;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.config.AppProperties;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ReportService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final PdfService pdfService;
    private final AppProperties props;

    public ReportService(Db db, DataScopeService scope, AccessAuditService audit, PdfService pdfService, AppProperties props) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.pdfService = pdfService;
        this.props = props;
    }

    @Transactional
    public Map<String, Object> generate(Long patientId, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate periodEnd = Req.date(body, "periodEnd");
        if (periodEnd == null) periodEnd = LocalDate.now();
        LocalDate periodStart = Req.date(body, "periodStart");
        if (periodStart == null) periodStart = Db.asDate(patient.get("dischargeDate"));
        if (periodStart == null) {
            Map<String, Object> firstPlan = db.one("SELECT MIN(plan_date) AS min_date FROM followup_plan WHERE patient_id=? AND deleted=0 AND plan_status<>'CANCELLED'", patientId);
            periodStart = firstPlan == null ? null : Db.asDate(firstPlan.get("minDate"));
        }
        if (periodStart == null) periodStart = periodEnd.minusDays(30);
        if (periodStart.isAfter(periodEnd)) throw BizException.badRequest("统计开始日期不能晚于结束日期");
        List<Map<String, Object>> plans = db.list("SELECT pl.id, pl.timepoint_code, pl.timepoint_name, pl.plan_date, pl.plan_status, " +
                "r.id AS record_id, r.submit_time, r.timeliness_status, r.total_score, r.risk_level, r.is_supplement " +
                "FROM followup_plan pl LEFT JOIN followup_record r ON r.plan_id=pl.id AND r.deleted=0 " +
                "WHERE pl.patient_id=? AND pl.deleted=0 AND pl.plan_status<>'CANCELLED' AND pl.plan_date BETWEEN ? AND ? " +
                "ORDER BY pl.plan_date ASC, pl.id ASC", patientId, periodStart, periodEnd);
        int totalPlanCount = plans.size();
        int completedCount = 0;
        int ontimeCount = 0;
        List<Map<String, Object>> trend = new ArrayList<>();
        for (Map<String, Object> p : plans) {
            if (p.get("recordId") == null) continue;
            completedCount++;
            if ("ONTIME".equals(p.get("timelinessStatus"))) ontimeCount++;
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("planId", p.get("id"));
            t.put("timepointCode", p.get("timepointCode"));
            t.put("timepointName", p.get("timepointName"));
            t.put("planDate", Db.asStr(p.get("planDate")));
            t.put("submitTime", formatDateTime(p.get("submitTime")));
            t.put("totalScore", p.get("totalScore"));
            t.put("riskLevel", p.get("riskLevel"));
            t.put("timelinessStatus", p.get("timelinessStatus"));
            t.put("isSupplement", p.get("isSupplement"));
            trend.add(t);
        }
        BigDecimal rate = totalPlanCount == 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(ontimeCount * 100.0 / totalPlanCount).setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();
        String reportNo = generateReportNo(now, patientId);
        long id = db.insert("INSERT INTO rehab_report(patient_id, dept_id, report_no, period_start, period_end, ontime_rate, completed_count, total_plan_count, " +
                        "trend_json, watermark_text, generated_by, generated_at, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                patientId, patient.get("deptId"), reportNo, periodStart, periodEnd, rate, completedCount, totalPlanCount,
                JsonUtil.toJson(trend), props.getWatermarkText(), scope.current().getUserId(), now, now, now, scope.current().getUserId());
        audit.log("REPORT", "REPORT_GENERATE", "REHAB_REPORT", id, "SUCCESS", "生成康复报告快照 " + reportNo, null);
        return detailInternal(id, patient);
    }

    private String generateReportNo(LocalDateTime now, Long patientId) {
        String prefix = "R" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + patientId + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
        String no = prefix;
        int i = 0;
        while (db.count("SELECT COUNT(*) FROM rehab_report WHERE report_no=?", no) > 0) {
            no = prefix + i++;
        }
        return no;
    }

    private Map<String, Object> detailInternal(Long id, Map<String, Object> patient) {
        Map<String, Object> report = db.one("SELECT r.*, p.patient_name, p.phone_masked, p.gender, p.disease_code, p.discharge_date " +
                "FROM rehab_report r JOIN patient_profile p ON p.id=r.patient_id WHERE r.id=? AND r.deleted=0", id);
        if (report == null) throw BizException.notFound("康复报告不存在");
        report.put("trend", JsonUtil.parseList(report.get("trendJson") == null ? "[]" : String.valueOf(report.get("trendJson"))));
        report.put("disclaimer", props.getWatermarkText() + "；本报告不构成医学诊断或治疗意见。");
        if (patient != null) report.put("patient", patient);
        return report;
    }

    public List<Map<String, Object>> listForPatientStaff(Long patientId) {
        scope.requireStaff();
        Map<String, Object> patient = scope.patientForStaff(patientId);
        List<Map<String, Object>> rows = db.list("SELECT r.*, u.display_name AS generated_by_name FROM rehab_report r LEFT JOIN sys_user u ON u.id=r.generated_by " +
                "WHERE r.patient_id=? AND r.deleted=0 ORDER BY r.id DESC", patientId);
        for (Map<String, Object> r : rows) {
            r.put("trend", JsonUtil.parseList(r.get("trendJson") == null ? "[]" : String.valueOf(r.get("trendJson"))));
            r.put("disclaimer", props.getWatermarkText() + "；本报告不构成医学诊断或治疗意见。");
        }
        return rows;
    }

    public Map<String, Object> detailStaff(Long id) {
        scope.requireStaff();
        Map<String, Object> report = db.one("SELECT r.*, u.display_name AS generated_by_name FROM rehab_report r LEFT JOIN sys_user u ON u.id=r.generated_by " +
                "WHERE r.id=? AND r.deleted=0", id);
        if (report == null) throw BizException.notFound("康复报告不存在");
        scope.patientForStaff(Db.asLong(report.get("patientId")));
        return detailInternal(id, null);
    }

    public List<Map<String, Object>> patientReports() {
        Long patientId = scope.currentPatientId();
        List<Map<String, Object>> rows = db.list("SELECT * FROM rehab_report WHERE patient_id=? AND deleted=0 ORDER BY id DESC", patientId);
        for (Map<String, Object> r : rows) {
            r.put("trend", JsonUtil.parseList(r.get("trendJson") == null ? "[]" : String.valueOf(r.get("trendJson"))));
            r.put("disclaimer", props.getWatermarkText() + "；本报告不构成医学诊断或治疗意见。");
        }
        return rows;
    }

    public Map<String, Object> patientReportDetail(Long id) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> report = db.one("SELECT * FROM rehab_report WHERE id=? AND patient_id=? AND deleted=0", id, patientId);
        if (report == null) throw BizException.notFound("康复报告不存在");
        report.put("trend", JsonUtil.parseList(report.get("trendJson") == null ? "[]" : String.valueOf(report.get("trendJson"))));
        report.put("disclaimer", props.getWatermarkText() + "；本报告不构成医学诊断或治疗意见。");
        return report;
    }

    public byte[] exportPdf(Long id) {
        Map<String, Object> report = db.one("SELECT * FROM rehab_report WHERE id=? AND deleted=0", id);
        if (report == null) throw BizException.notFound("康复报告不存在");
        Long patientId = Db.asLong(report.get("patientId"));
        Map<String, Object> patient;
        if (scope.isPatient()) {
            Long current = scope.currentPatientId();
            if (!current.equals(patientId)) throw new org.springframework.security.access.AccessDeniedException("无权导出他人康复报告");
            patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        } else {
            scope.requireStaff();
            patient = scope.patientForStaff(patientId);
        }
        String viewerName = db.str("SELECT display_name FROM sys_user WHERE id=?", scope.current().getUserId());
        if (viewerName == null) viewerName = "授权用户";
        List<Map<String, Object>> trend = JsonUtil.parseList(report.get("trendJson") == null ? "[]" : String.valueOf(report.get("trendJson")));
        String watermark = props.getWatermarkText() + "｜查看人：" + viewerName;
        byte[] bytes = pdfService.renderRehabReport(patient, report, trend, viewerName, watermark);
        audit.log("REPORT", "REPORT_EXPORT_PDF", "REHAB_REPORT", id, "SUCCESS", "导出带免责声明与查看人水印的 PDF", null);
        return bytes;
    }

    public Map<String, Object> deptStats(Map<String, Object> query) {
        scope.requireStaff();
        Long deptId = scope.deptId();
        boolean medicalOnly = !scope.isAdmin();
        String ownerClause = medicalOnly ? " AND p.owner_staff_id=?" : "";
        List<Object> ownerArgs = medicalOnly ? List.of(scope.staffId()) : List.of();
        long totalPatients = db.count("SELECT COUNT(*) FROM patient_profile p WHERE p.dept_id=? AND p.deleted=0" + ownerClause, concat(deptId, ownerArgs));
        long totalPlans = db.count("SELECT COUNT(*) FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id " +
                "WHERE pl.deleted=0 AND pl.dept_id=? AND pl.plan_status<>'CANCELLED'" + ownerClause, concat(deptId, ownerArgs));
        long completedPlans = db.count("SELECT COUNT(*) FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id " +
                "WHERE pl.deleted=0 AND pl.dept_id=? AND pl.plan_status='COMPLETED'" + ownerClause, concat(deptId, ownerArgs));
        long overdueUnvisited = db.count("SELECT COUNT(*) FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id " +
                "WHERE pl.deleted=0 AND pl.dept_id=? AND pl.plan_status='OVERDUE_UNVISITED'" + ownerClause, concat(deptId, ownerArgs));
        long pendingAdjust = db.count("SELECT COUNT(*) FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id " +
                "WHERE pl.deleted=0 AND pl.dept_id=? AND pl.plan_status='ADJUST_PENDING_APPROVAL'" + ownerClause, concat(deptId, ownerArgs));
        long totalRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=?" + ownerClause, concat(deptId, ownerArgs));
        long ontimeRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=? AND r.timeliness_status='ONTIME'" + ownerClause, concat(deptId, ownerArgs));
        long delayedRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=? AND r.timeliness_status='DELAYED'" + ownerClause, concat(deptId, ownerArgs));
        long overdueRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=? AND r.timeliness_status='OVERDUE'" + ownerClause, concat(deptId, ownerArgs));
        long highRiskRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=? AND r.suggest_human=1" + ownerClause, concat(deptId, ownerArgs));
        long supplementRecords = db.count("SELECT COUNT(*) FROM followup_record r JOIN patient_profile p ON p.id=r.patient_id " +
                "WHERE r.deleted=0 AND r.dept_id=? AND r.is_supplement=1" + ownerClause, concat(deptId, ownerArgs));
        long openTickets = db.count("SELECT COUNT(*) FROM consult_ticket WHERE deleted=0 AND dept_id=? AND status IN ('PENDING','CLAIMED')", deptId);
        long totalSurveys = db.count("SELECT COUNT(*) FROM survey_response WHERE deleted=0 AND dept_id=?", deptId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("deptId", deptId);
        res.put("scope", medicalOnly ? "OWN_PATIENTS" : "DEPT");
        res.put("totalPatients", totalPatients);
        res.put("totalPlans", totalPlans);
        res.put("completedPlans", completedPlans);
        res.put("overdueUnvisited", overdueUnvisited);
        res.put("pendingAdjust", pendingAdjust);
        res.put("totalRecords", totalRecords);
        res.put("ontimeRecords", ontimeRecords);
        res.put("delayedRecords", delayedRecords);
        res.put("overdueRecords", overdueRecords);
        res.put("highRiskRecords", highRiskRecords);
        res.put("supplementRecords", supplementRecords);
        res.put("completionRate", percent(completedPlans, totalPlans));
        res.put("ontimeRate", percent(ontimeRecords, totalPlans));
        res.put("openTickets", openTickets);
        res.put("totalSurveys", totalSurveys);
        return res;
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return BigDecimal.valueOf(numerator * 100.0 / denominator).setScale(2, RoundingMode.HALF_UP);
    }

    private Object[] concat(Object first, List<Object> rest) {
        Object[] arr = new Object[rest.size() + 1];
        arr[0] = first;
        for (int i = 0; i < rest.size(); i++) arr[i + 1] = rest.get(i);
        return arr;
    }

    private String formatDateTime(Object o) {
        LocalDateTime dt = Db.asDateTime(o);
        return dt == null ? "" : dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
}