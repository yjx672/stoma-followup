package com.hospital.stoma.modules.med;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.modules.plan.PlanService;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MedService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final PlanService planService;

    public MedService(Db db, DataScopeService scope, AccessAuditService audit, PlanService planService) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.planService = planService;
    }

    private String scopeWhere(String alias, List<Object> args) {
        if (scope.isAdmin()) {
            args.add(scope.deptId());
            return " AND " + alias + ".dept_id=?";
        }
        args.add(scope.staffId());
        return " AND " + alias + ".staff_id=?";
    }

    // ================= 访前评估 =================
    public PageResult<Map<String, Object>> listPreAssessments(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE a.deleted=0");
        List<Object> args = new ArrayList<>();
        where.append(scopeWhere("a", args));
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND a.patient_id=?"); args.add(patientId); }
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND a.status=?"); args.add(status); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(keyword)); }
        String from = " FROM med_pre_assessment a JOIN patient_profile p ON p.id=a.patient_id LEFT JOIN org_staff_profile s ON s.id=a.staff_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT a.*, p.patient_name, s.real_name AS staff_name" + from + where + " ORDER BY a.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional
    public Map<String, Object> createPreAssessment(Map<String, Object> body) {
        scope.requireStaff();
        Long patientId = Req.longReq(body, "patientId", "患者");
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate assessDate = Req.date(body, "assessDate");
        if (assessDate == null) assessDate = LocalDate.now();
        String status = Req.str(body, "status");
        if (status == null) status = "DRAFT";
        if (!status.equals("DRAFT") && !status.equals("SUBMITTED")) throw BizException.badRequest("状态仅支持 DRAFT 或 SUBMITTED");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO med_pre_assessment(patient_id, dept_id, staff_id, assess_date, self_care_level, family_support, summary, status, " +
                        "create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                patientId, patient.get("deptId"), scope.staffId(), assessDate, Req.str(body, "selfCareLevel"), Req.str(body, "familySupport"),
                Req.str(body, "summary"), status, now, now, scope.current().getUserId());
        audit.log("MED", "PRE_ASSESS_CREATE", "MED_PRE_ASSESSMENT", id, "SUCCESS", "新增访前评估", null);
        return db.one("SELECT * FROM med_pre_assessment WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> updatePreAssessment(Long id, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> row = db.one("SELECT * FROM med_pre_assessment WHERE id=? AND deleted=0", id);
        if (row == null) throw BizException.notFound("访前评估不存在");
        scope.patientForStaff(Db.asLong(row.get("patientId")));
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE med_pre_assessment SET assess_date=?, self_care_level=?, family_support=?, summary=?, status=?, update_time=?, update_by=? WHERE id=?",
                body.containsKey("assessDate") ? Req.date(body, "assessDate") : row.get("assessDate"),
                body.containsKey("selfCareLevel") ? Req.str(body, "selfCareLevel") : row.get("selfCareLevel"),
                body.containsKey("familySupport") ? Req.str(body, "familySupport") : row.get("familySupport"),
                body.containsKey("summary") ? Req.str(body, "summary") : row.get("summary"),
                Req.str(body, "status") == null ? row.get("status") : Req.str(body, "status"), now, scope.current().getUserId(), id);
        audit.log("MED", "PRE_ASSESS_UPDATE", "MED_PRE_ASSESSMENT", id, "SUCCESS", "更新访前评估", null);
        return db.one("SELECT * FROM med_pre_assessment WHERE id=?", id);
    }

    // ================= 手术与造口 =================
    public PageResult<Map<String, Object>> listSurgeries(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE r.deleted=0");
        List<Object> args = new ArrayList<>();
        where.append(scopeWhere("r", args));
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND r.patient_id=?"); args.add(patientId); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (p.patient_name LIKE ? OR r.surgery_name LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        String from = " FROM med_surgery_record r JOIN patient_profile p ON p.id=r.patient_id LEFT JOIN org_staff_profile s ON s.id=r.staff_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT r.*, p.patient_name, s.real_name AS staff_name" + from + where + " ORDER BY r.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional
    public Map<String, Object> createSurgery(Map<String, Object> body) {
        scope.requireStaff();
        Long patientId = Req.longReq(body, "patientId", "患者");
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate surgeryDate = Req.date(body, "surgeryDate");
        LocalDate dischargeDate = Req.date(body, "dischargeDate");
        if (surgeryDate == null || dischargeDate == null) throw BizException.badRequest("手术日期和出院日期不能为空");
        if (dischargeDate.isBefore(surgeryDate)) throw BizException.badRequest("出院日期不能早于手术日期");
        String stomaType = Req.strReq(body, "stomaTypeCode", "造口类型");
        String diseaseCode = Req.strReq(body, "diseaseCode", "病种编码");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO med_surgery_record(patient_id, dept_id, staff_id, surgery_date, surgery_name, stoma_type_code, stoma_position, " +
                        "disease_code, discharge_date, complication_note, remark, status, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                patientId, patient.get("deptId"), scope.staffId(), surgeryDate, Req.strReq(body, "surgeryName", "手术名称"), stomaType,
                Req.str(body, "stomaPosition"), diseaseCode, dischargeDate, Req.str(body, "complicationNote"), Req.str(body, "remark"),
                Req.str(body, "status") == null ? "SUBMITTED" : Req.str(body, "status"), now, now, scope.current().getUserId());
        LocalDate oldDischarge = Db.asDate(patient.get("dischargeDate"));
        db.update("UPDATE patient_profile SET discharge_date=?, disease_code=?, update_time=? WHERE id=?", dischargeDate, diseaseCode, now, patientId);
        if (oldDischarge != null && !oldDischarge.equals(dischargeDate)) {
            planService.recalcByDischarge(patientId, oldDischarge, dischargeDate, scope.current().getUserId());
        }
        audit.log("MED", "SURGERY_CREATE", "MED_SURGERY_RECORD", id, "SUCCESS", "新增手术与造口记录", null);
        return db.one("SELECT * FROM med_surgery_record WHERE id=?", id);
    }

    @Transactional
    public Map<String, Object> updateSurgery(Long id, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> row = db.one("SELECT * FROM med_surgery_record WHERE id=? AND deleted=0", id);
        if (row == null) throw BizException.notFound("手术记录不存在");
        Long patientId = Db.asLong(row.get("patientId"));
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate oldDischarge = Db.asDate(row.get("dischargeDate"));
        LocalDate newDischarge = body.containsKey("dischargeDate") ? Req.date(body, "dischargeDate") : oldDischarge;
        if (newDischarge == null) throw BizException.badRequest("出院日期不能为空");
        LocalDate surgeryDate = body.containsKey("surgeryDate") ? Req.date(body, "surgeryDate") : Db.asDate(row.get("surgeryDate"));
        if (newDischarge.isBefore(surgeryDate)) throw BizException.badRequest("出院日期不能早于手术日期");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE med_surgery_record SET surgery_date=?, surgery_name=?, stoma_type_code=?, stoma_position=?, disease_code=?, discharge_date=?, " +
                        "complication_note=?, remark=?, status=?, update_time=?, update_by=? WHERE id=?",
                surgeryDate, Req.str(body, "surgeryName") == null ? row.get("surgeryName") : Req.str(body, "surgeryName"),
                Req.str(body, "stomaTypeCode") == null ? row.get("stomaTypeCode") : Req.str(body, "stomaTypeCode"),
                body.containsKey("stomaPosition") ? Req.str(body, "stomaPosition") : row.get("stomaPosition"),
                Req.str(body, "diseaseCode") == null ? row.get("diseaseCode") : Req.str(body, "diseaseCode"),
                newDischarge,
                body.containsKey("complicationNote") ? Req.str(body, "complicationNote") : row.get("complicationNote"),
                body.containsKey("remark") ? Req.str(body, "remark") : row.get("remark"),
                Req.str(body, "status") == null ? row.get("status") : Req.str(body, "status"), now, scope.current().getUserId(), id);
        db.update("UPDATE patient_profile SET discharge_date=?, disease_code=?, update_time=? WHERE id=?",
                newDischarge, Req.str(body, "diseaseCode") == null ? row.get("diseaseCode") : Req.str(body, "diseaseCode"), now, patientId);
        if (!newDischarge.equals(oldDischarge)) {
            LocalDateTime changeTime = LocalDateTime.now();
            planService.recalcByDischarge(patientId, oldDischarge, newDischarge, scope.current().getUserId());
            audit.log("MED", "DISCHARGE_RECALC", "PATIENT", patientId, "SUCCESS", "出院日期 " + oldDischarge + " -> " + newDischarge + "，重算未执行计划", null);
        }
        audit.log("MED", "SURGERY_UPDATE", "MED_SURGERY_RECORD", id, "SUCCESS", "更新手术与造口记录", null);
        return db.one("SELECT * FROM med_surgery_record WHERE id=?", id);
    }

    // ================= 出院宣教 =================
    public List<Map<String, Object>> listDischargeEdu(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder sql = new StringBuilder("SELECT d.*, p.patient_name, s.real_name AS staff_name FROM med_discharge_edu d " +
                "JOIN patient_profile p ON p.id=d.patient_id LEFT JOIN org_staff_profile s ON s.id=d.staff_id WHERE d.deleted=0");
        List<Object> args = new ArrayList<>();
        sql.append(scopeWhere("d", args));
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { sql.append(" AND d.patient_id=?"); args.add(patientId); }
        sql.append(" ORDER BY d.id DESC");
        return db.list(sql.toString(), args.toArray());
    }

    @Transactional
    public Map<String, Object> createDischargeEdu(Map<String, Object> body) {
        scope.requireStaff();
        Long patientId = Req.longReq(body, "patientId", "患者");
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDate eduDate = Req.date(body, "eduDate");
        if (eduDate == null) eduDate = LocalDate.now();
        String content = Req.strReq(body, "eduContent", "宣教内容");
        String articleIdsJson = body.get("eduArticleIds") == null ? null : JsonUtil.toJson(body.get("eduArticleIds"));
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO med_discharge_edu(patient_id, dept_id, staff_id, edu_date, edu_article_ids, edu_content, patient_confirmed, " +
                        "create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?)",
                patientId, patient.get("deptId"), scope.staffId(), eduDate, articleIdsJson, content, 0, now, now, scope.current().getUserId());
        audit.log("MED", "DISCHARGE_EDU_CREATE", "MED_DISCHARGE_EDU", id, "SUCCESS", "记录出院宣教", null);
        return db.one("SELECT * FROM med_discharge_edu WHERE id=?", id);
    }

    public List<Map<String, Object>> patientDischargeEdu() {
        Long patientId = scope.currentPatientId();
        List<Map<String, Object>> rows = db.list("SELECT id, edu_date, edu_article_ids, edu_content, patient_confirmed, confirmed_at, create_time " +
                "FROM med_discharge_edu WHERE patient_id=? AND deleted=0 ORDER BY id DESC", patientId);
        for (Map<String, Object> row : rows) {
            Object ids = row.get("eduArticleIds");
            row.put("eduArticleIds", ids == null ? List.of() : JsonUtil.parseObjectList(String.valueOf(ids)));
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> patientConfirmDischargeEdu(Long id) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> row = db.one("SELECT * FROM med_discharge_edu WHERE id=? AND deleted=0", id);
        if (row == null) throw BizException.notFound("出院宣教记录不存在");
        if (!patientId.equals(Db.asLong(row.get("patientId")))) throw new org.springframework.security.access.AccessDeniedException("无权确认他人出院宣教");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE med_discharge_edu SET patient_confirmed=1, confirmed_at=?, update_time=? WHERE id=?", now, now, id);
        audit.log("MED", "DISCHARGE_EDU_CONFIRM", "MED_DISCHARGE_EDU", id, "SUCCESS", "患者确认已读出院宣教", null);
        return Req.map("id", id, "patientConfirmed", 1, "confirmedAt", now);
    }
}