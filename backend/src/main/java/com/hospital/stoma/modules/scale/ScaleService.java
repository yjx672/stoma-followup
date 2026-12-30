package com.hospital.stoma.modules.scale;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import com.hospital.stoma.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ScaleService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public ScaleService(Db db, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
    }

    private Map<String, Object> staffDept() {
        scope.requireStaff();
        Long staffId = scope.staffId();
        Map<String, Object> staff = db.one("SELECT hospital_id, dept_id FROM org_staff_profile WHERE id=? AND deleted=0", staffId);
        if (staff == null) throw BizException.badRequest("医护档案不存在");
        return staff;
    }

    // ================= 随访模板 =================
    public List<Map<String, Object>> listTemplates(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder sql = new StringBuilder("SELECT t.*, d.dept_name FROM followup_template t LEFT JOIN org_department d ON d.id=t.dept_id WHERE t.deleted=0 AND t.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "configStatus");
        if (status != null) { sql.append(" AND t.config_status=?"); args.add(status); }
        String diseaseCode = Req.str(query, "diseaseCode");
        if (diseaseCode != null) { sql.append(" AND t.disease_code=?"); args.add(diseaseCode); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { sql.append(" AND (t.template_name LIKE ? OR t.template_code LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        sql.append(" ORDER BY t.is_default DESC, t.id DESC");
        List<Map<String, Object>> templates = db.list(sql.toString(), args.toArray());
        for (Map<String, Object> t : templates) {
            t.put("items", db.list("SELECT i.*, s.scale_name, s.scale_code, s.config_status AS scale_config_status FROM followup_template_item i " +
                    "LEFT JOIN scale s ON s.id=i.scale_id WHERE i.template_id=? AND i.deleted=0 ORDER BY i.sort_order, i.id", t.get("id")));
        }
        return templates;
    }

    @Transactional
    public Map<String, Object> createTemplate(Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        String code = Req.strReq(body, "templateCode", "模板编码");
        String name = Req.strReq(body, "templateName", "模板名称");
        String diseaseCode = Req.strReq(body, "diseaseCode", "适用病种");
        String configStatus = Req.str(body, "configStatus");
        if (configStatus == null || !List.of("DRAFT", "PENDING_CONFIRM").contains(configStatus)) configStatus = "PENDING_CONFIRM";
        if (db.count("SELECT COUNT(*) FROM followup_template WHERE dept_id=? AND template_code=? AND deleted=0 AND version=1", staff.get("deptId"), code) > 0) {
            throw BizException.conflict("模板编码已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        int isDefault = Req.intVal(body, "isDefault", 0);
        if (isDefault == 1) {
            db.update("UPDATE followup_template SET is_default=0, update_time=? WHERE dept_id=? AND disease_code=? AND deleted=0",
                    now, staff.get("deptId"), diseaseCode);
        }
        long id = db.insert("INSERT INTO followup_template(hospital_id, dept_id, template_code, template_name, disease_code, is_default, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                staff.get("hospitalId"), staff.get("deptId"), code, name, diseaseCode, isDefault, configStatus, 1, now, now, scope.current().getUserId());
        saveTemplateItems(id, body.get("items"), configStatus, 1);
        audit.log("SCALE", "TEMPLATE_CREATE", "FOLLOWUP_TEMPLATE", id, "SUCCESS", "新增随访模板 " + code, null);
        return getTemplate(id);
    }

    @Transactional
    public Map<String, Object> updateTemplate(Long id, Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        Map<String, Object> t = db.one("SELECT * FROM followup_template WHERE id=? AND deleted=0", id);
        if (t == null) throw BizException.notFound("随访模板不存在");
        if (!Db.asLong(t.get("deptId")).equals(Db.asLong(staff.get("deptId")))) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室模板");
        LocalDateTime now = LocalDateTime.now();
        String currentStatus = String.valueOf(t.get("configStatus"));
        String newStatus = "DRAFT".equals(Req.str(body, "configStatus")) ? "DRAFT" : "PENDING_CONFIRM";
        int newVersion = Db.asInt(t.get("version")) == null ? 1 : Db.asInt(t.get("version"));
        if ("CONFIRMED".equals(currentStatus)) newVersion++;
        String diseaseCode = Req.str(body, "diseaseCode") == null ? String.valueOf(t.get("diseaseCode")) : Req.str(body, "diseaseCode");
        int isDefault = Req.intVal(body, "isDefault", Db.asInt(t.get("isDefault")) == null ? 0 : Db.asInt(t.get("isDefault")));
        if (isDefault == 1) {
            db.update("UPDATE followup_template SET is_default=0, update_time=? WHERE dept_id=? AND disease_code=? AND id<>? AND deleted=0",
                    now, staff.get("deptId"), diseaseCode, id);
        }
        db.update("UPDATE followup_template SET template_name=?, disease_code=?, is_default=?, config_status=?, version=?, effective_date=NULL, " +
                        "confirmed_by=NULL, confirmed_at=NULL, update_time=?, update_by=? WHERE id=?",
                Req.str(body, "templateName") == null ? t.get("templateName") : Req.str(body, "templateName"),
                diseaseCode, isDefault, newStatus, newVersion, now, scope.current().getUserId(), id);
        if (body.containsKey("items")) {
            db.update("UPDATE followup_template_item SET deleted=1, update_time=? WHERE template_id=? AND deleted=0", now, id);
            saveTemplateItems(id, body.get("items"), newStatus, newVersion);
        } else {
            db.update("UPDATE followup_template_item SET config_status=?, version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE template_id=? AND deleted=0",
                    newStatus, newVersion, now, id);
        }
        audit.log("SCALE", "TEMPLATE_UPDATE", "FOLLOWUP_TEMPLATE", id, "SUCCESS", "更新随访模板，状态重置为待确认", null);
        return getTemplate(id);
    }

    private void saveTemplateItems(Long templateId, Object itemsObj, String configStatus, int version) {
        List<Map<String, Object>> items = Db.castList(itemsObj);
        if (items.isEmpty()) return;
        LocalDateTime now = LocalDateTime.now();
        Set<String> codes = new HashSet<>();
        int sort = 0;
        for (Map<String, Object> item : items) {
            sort++;
            String timepointCode = Req.strReq(item, "timepointCode", "时点编码");
            if (!codes.add(timepointCode)) throw BizException.badRequest("时点编码重复：" + timepointCode);
            Integer offsetDays = Req.intVal(item, "offsetDays", null);
            if (offsetDays == null || offsetDays < 0) throw BizException.badRequest("时点偏移天数必须为非负整数");
            String method = Req.str(item, "defaultMethod");
            if (method == null) method = "ONLINE";
            Long scaleId = Req.longVal(item, "scaleId");
            if (scaleId != null) {
                Map<String, Object> scale = db.one("SELECT id, dept_id FROM scale WHERE id=? AND deleted=0", scaleId);
                if (scale == null) throw BizException.badRequest("绑定的量表不存在：" + scaleId);
            }
            int window = Req.intVal(item, "adjustWindowDays", 7);
            int maxAdjust = Req.intVal(item, "maxAdjustCount", 2);
            int grace = Req.intVal(item, "overdueGraceDays", 3);
            if (window < 0 || maxAdjust < 0 || grace < 0) throw BizException.badRequest("调整窗口、调整次数、延迟容忍天数不能为负数");
            db.insert("INSERT INTO followup_template_item(template_id, timepoint_code, timepoint_name, offset_days, scale_id, default_method, " +
                            "adjust_window_days, max_adjust_count, overdue_grace_days, required_flag, sort_order, config_status, version, " +
                            "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    templateId, timepointCode, Req.str(item, "timepointName") == null ? timepointCode : Req.str(item, "timepointName"),
                    offsetDays, scaleId, method, window, maxAdjust, grace, Req.intVal(item, "requiredFlag", 1),
                    Req.intVal(item, "sortOrder", sort), configStatus, version, now, now);
        }
    }

    private Map<String, Object> getTemplate(Long id) {
        Map<String, Object> t = db.one("SELECT t.*, d.dept_name FROM followup_template t LEFT JOIN org_department d ON d.id=t.dept_id WHERE t.id=? AND t.deleted=0", id);
        if (t == null) throw BizException.notFound("随访模板不存在");
        t.put("items", db.list("SELECT i.*, s.scale_name, s.scale_code, s.config_status AS scale_config_status FROM followup_template_item i " +
                "LEFT JOIN scale s ON s.id=i.scale_id WHERE i.template_id=? AND i.deleted=0 ORDER BY i.sort_order, i.id", id));
        return t;
    }

    @Transactional
    public Map<String, Object> confirmTemplate(Long id) {
        scope.requireAdmin();
        Map<String, Object> t = db.one("SELECT * FROM followup_template WHERE id=? AND deleted=0", id);
        if (t == null) throw BizException.notFound("随访模板不存在");
        if (!Db.asLong(t.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权确认其他科室模板");
        List<Map<String, Object>> items = db.list("SELECT * FROM followup_template_item WHERE template_id=? AND deleted=0 ORDER BY sort_order, id", id);
        if (items.isEmpty()) throw BizException.badRequest("模板至少需要配置一个随访时点");
        for (Map<String, Object> item : items) {
            Object scaleId = item.get("scaleId");
            if (scaleId != null) {
                Map<String, Object> scale = db.one("SELECT config_status FROM scale WHERE id=? AND deleted=0", scaleId);
                if (scale == null || !"CONFIRMED".equals(scale.get("configStatus"))) {
                    throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "模板关联的量表配置待医护确认，请先确认量表");
                }
            }
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        db.update("UPDATE followup_template SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                today, scope.current().getUserId(), now, now, id);
        db.update("UPDATE followup_template_item SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE template_id=? AND deleted=0",
                today, scope.current().getUserId(), now, now, id);
        audit.log("SCALE", "TEMPLATE_CONFIRM", "FOLLOWUP_TEMPLATE", id, "SUCCESS", "确认随访模板生效", null);
        return getTemplate(id);
    }

    // ================= 量表主表与结构 =================
    public List<Map<String, Object>> listScales(Map<String, Object> query) {
        scope.requireStaff();
        StringBuilder sql = new StringBuilder("SELECT s.*, d.dept_name, " +
                "(SELECT COUNT(*) FROM scale_item i WHERE i.scale_id=s.id AND i.deleted=0) AS item_count, " +
                "(SELECT COUNT(*) FROM scale_score_rule r WHERE r.scale_id=s.id AND r.deleted=0) AS rule_count " +
                "FROM scale s LEFT JOIN org_department d ON d.id=s.dept_id WHERE s.deleted=0 AND s.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "configStatus");
        if (status != null) { sql.append(" AND s.config_status=?"); args.add(status); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { sql.append(" AND (s.scale_name LIKE ? OR s.scale_code LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        sql.append(" ORDER BY s.id DESC");
        return db.list(sql.toString(), args.toArray());
    }

    @Transactional
    public Map<String, Object> createScale(Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        String code = Req.strReq(body, "scaleCode", "量表编码");
        String name = Req.strReq(body, "scaleName", "量表名称");
        if (db.count("SELECT COUNT(*) FROM scale WHERE dept_id=? AND scale_code=? AND version=1 AND deleted=0", staff.get("deptId"), code) > 0) {
            throw BizException.conflict("量表编码已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO scale(hospital_id, dept_id, scale_code, scale_name, description, total_score_max, disclaimer_text, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                staff.get("hospitalId"), staff.get("deptId"), code, name, Req.str(body, "description"),
                Req.intVal(body, "totalScoreMax", null), Req.str(body, "disclaimerText") == null ? "本量表仅用于健康管理参考，不作诊疗依据。" : Req.str(body, "disclaimerText"),
                "PENDING_CONFIRM", 1, now, now, scope.current().getUserId());
        audit.log("SCALE", "SCALE_CREATE", "SCALE", id, "SUCCESS", "新增量表 " + code, null);
        return detailInternal(id, true);
    }

    @Transactional
    public Map<String, Object> updateScale(Long id, Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        Map<String, Object> s = db.one("SELECT * FROM scale WHERE id=? AND deleted=0", id);
        if (s == null) throw BizException.notFound("量表不存在");
        if (!Db.asLong(s.get("deptId")).equals(Db.asLong(staff.get("deptId")))) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室量表");
        int newVersion = Db.asInt(s.get("version")) == null ? 1 : Db.asInt(s.get("version"));
        if ("CONFIRMED".equals(s.get("configStatus"))) newVersion++;
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE scale SET scale_name=?, description=?, total_score_max=?, disclaimer_text=?, config_status='PENDING_CONFIRM', " +
                        "version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=?, update_by=? WHERE id=?",
                Req.str(body, "scaleName") == null ? s.get("scaleName") : Req.str(body, "scaleName"),
                body.containsKey("description") ? Req.str(body, "description") : s.get("description"),
                body.containsKey("totalScoreMax") ? Req.intVal(body, "totalScoreMax", null) : s.get("totalScoreMax"),
                body.containsKey("disclaimerText") ? Req.str(body, "disclaimerText") : s.get("disclaimerText"),
                newVersion, now, scope.current().getUserId(), id);
        audit.log("SCALE", "SCALE_UPDATE", "SCALE", id, "SUCCESS", "更新量表信息，状态重置为待确认", null);
        return detailInternal(id, true);
    }

    @Transactional
    public Map<String, Object> saveItems(Long scaleId, Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        Map<String, Object> scale = db.one("SELECT * FROM scale WHERE id=? AND deleted=0", scaleId);
        if (scale == null) throw BizException.notFound("量表不存在");
        if (!Db.asLong(scale.get("deptId")).equals(Db.asLong(staff.get("deptId")))) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室量表");
        List<Map<String, Object>> items = Db.castList(body.get("items"));
        if (items.isEmpty()) throw BizException.badRequest("量表至少需要一道题目");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE scale_option SET deleted=1, update_time=? WHERE scale_id=?", now, scaleId);
        db.update("UPDATE scale_item SET deleted=1, update_time=? WHERE scale_id=?", now, scaleId);
        int totalMax = 0;
        Set<Integer> itemNos = new HashSet<>();
        int sort = 0;
        for (Map<String, Object> item : items) {
            sort++;
            Integer itemNo = Req.intVal(item, "itemNo", sort);
            if (!itemNos.add(itemNo)) throw BizException.badRequest("题号重复：" + itemNo);
            String q = Req.strReq(item, "questionText", "题干");
            List<Map<String, Object>> options = Db.castList(item.get("options"));
            if (options.size() < 2) throw BizException.badRequest("第 " + itemNo + " 题至少需要两个选项");
            long itemId = db.insert("INSERT INTO scale_item(scale_id, dimension_code, dimension_name, item_no, question_text, question_type, required_flag, " +
                            "config_status, version, create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    scaleId, Req.str(item, "dimensionCode"), Req.str(item, "dimensionName"), itemNo, q,
                    Req.str(item, "questionType") == null ? "SINGLE" : Req.str(item, "questionType"),
                    Req.intVal(item, "requiredFlag", 1), "PENDING_CONFIRM", 1, now, now);
            int maxOpt = Integer.MIN_VALUE;
            int optSort = 0;
            for (Map<String, Object> opt : options) {
                optSort++;
                String text = Req.strReq(opt, "optionText", "选项文案");
                Integer score = Req.intVal(opt, "score", null);
                if (score == null) throw BizException.badRequest("第 " + itemNo + " 题选项分值不能为空");
                if (score < 0) throw BizException.badRequest("选项分值不能为负数");
                maxOpt = Math.max(maxOpt, score);
                String code = Req.str(opt, "optionCode");
                if (code == null) code = String.valueOf((char) ('A' + optSort - 1));
                db.insert("INSERT INTO scale_option(scale_id, scale_item_id, option_code, option_text, score, sort_order, config_status, version, " +
                                "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?)",
                        scaleId, itemId, code, text, score, Req.intVal(opt, "sortOrder", optSort), "PENDING_CONFIRM", 1, now, now);
            }
            totalMax += maxOpt;
        }
        int newVersion = Db.asInt(scale.get("version")) == null ? 1 : Db.asInt(scale.get("version"));
        if ("CONFIRMED".equals(scale.get("configStatus"))) newVersion++;
        db.update("UPDATE scale SET total_score_max=?, config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                totalMax, newVersion, now, scaleId);
        audit.log("SCALE", "SCALE_ITEMS_SAVE", "SCALE", scaleId, "SUCCESS", "批量保存量表题目与选项", null);
        return detailInternal(scaleId, true);
    }

    public List<Map<String, Object>> listRules(Long scaleId) {
        scope.requireStaff();
        return db.list("SELECT * FROM scale_score_rule WHERE scale_id=? AND deleted=0 ORDER BY priority DESC, id", scaleId);
    }

    @Transactional
    public List<Map<String, Object>> saveRules(Long scaleId, Map<String, Object> body) {
        Map<String, Object> staff = staffDept();
        Map<String, Object> scale = db.one("SELECT * FROM scale WHERE id=? AND deleted=0", scaleId);
        if (scale == null) throw BizException.notFound("量表不存在");
        if (!Db.asLong(scale.get("deptId")).equals(Db.asLong(staff.get("deptId")))) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室量表");
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> rules;
        if (body.get("rules") instanceof List<?>) {
            rules = Db.castList(body.get("rules"));
            db.update("UPDATE scale_score_rule SET deleted=1, update_time=? WHERE scale_id=? AND deleted=0", now, scaleId);
            if (rules.isEmpty()) throw BizException.badRequest("至少需要配置一条评分规则");
            for (Map<String, Object> rule : rules) insertRule(scaleId, rule, now);
        } else {
            if (!body.containsKey("id")) {
                rules = List.of(body);
                insertRule(scaleId, body, now);
            } else {
                Long ruleId = Req.longVal(body, "id");
                updateRuleInternal(scaleId, ruleId, body, now);
                rules = List.of(body);
            }
        }
        markScalePending(scale, now);
        audit.log("SCALE", "SCALE_RULES_SAVE", "SCALE", scaleId, "SUCCESS", "保存量表评分规则", null);
        return listRules(scaleId);
    }

    private void insertRule(Long scaleId, Map<String, Object> rule, LocalDateTime now) {
        String op = validateRuleFields(rule);
        db.insert("INSERT INTO scale_score_rule(scale_id, rule_scope, dimension_code, compare_op, threshold_min, threshold_max, risk_level, " +
                        "suggest_human, tip_text, priority, config_status, version, create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                scaleId, rule.get("ruleScope") == null ? "TOTAL" : rule.get("ruleScope"), Req.str(rule, "dimensionCode"), op,
                new BigDecimal(String.valueOf(rule.get("thresholdMin"))),
                rule.get("thresholdMax") == null ? null : new BigDecimal(String.valueOf(rule.get("thresholdMax"))),
                Req.strReq(rule, "riskLevel", "风险等级"), Req.intVal(rule, "suggestHuman", 0),
                Req.strReq(rule, "tipText", "提示文案"), Req.intVal(rule, "priority", 0), "PENDING_CONFIRM", 1, now, now);
    }

    private void updateRuleInternal(Long scaleId, Long ruleId, Map<String, Object> body, LocalDateTime now) {
        Map<String, Object> old = db.one("SELECT * FROM scale_score_rule WHERE id=? AND scale_id=? AND deleted=0", ruleId, scaleId);
        if (old == null) throw BizException.notFound("评分规则不存在");
        Map<String, Object> merged = new LinkedHashMap<>(old);
        merged.putAll(body);
        String op = validateRuleFields(merged);
        db.update("UPDATE scale_score_rule SET rule_scope=?, dimension_code=?, compare_op=?, threshold_min=?, threshold_max=?, risk_level=?, " +
                        "suggest_human=?, tip_text=?, priority=?, config_status='PENDING_CONFIRM', effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                merged.get("ruleScope") == null ? "TOTAL" : merged.get("ruleScope"), Req.str(merged, "dimensionCode"), op,
                new BigDecimal(String.valueOf(merged.get("thresholdMin"))),
                merged.get("thresholdMax") == null ? null : new BigDecimal(String.valueOf(merged.get("thresholdMax"))),
                Req.strReq(merged, "riskLevel", "风险等级"), Req.intVal(merged, "suggestHuman", 0),
                Req.strReq(merged, "tipText", "提示文案"), Req.intVal(merged, "priority", 0), now, ruleId);
    }

    private String validateRuleFields(Map<String, Object> rule) {
        String op = Req.strReq(rule, "compareOp", "比较运算符");
        if (!List.of("GT", "GTE", "LT", "LTE", "BETWEEN").contains(op)) throw BizException.badRequest("比较运算符仅支持 GT/GTE/LT/LTE/BETWEEN");
        if (rule.get("thresholdMin") == null) throw BizException.badRequest("阈值不能为空");
        if ("BETWEEN".equals(op)) {
            if (rule.get("thresholdMax") == null) throw BizException.badRequest("BETWEEN 规则必须填写阈值上限");
            BigDecimal min = new BigDecimal(String.valueOf(rule.get("thresholdMin")));
            BigDecimal max = new BigDecimal(String.valueOf(rule.get("thresholdMax")));
            if (min.compareTo(max) > 0) throw BizException.badRequest("阈值上限不能小于下限");
        }
        if ("DIMENSION".equals(rule.get("ruleScope")) && Req.str(rule, "dimensionCode") == null) {
            throw BizException.badRequest("维度规则必须填写维度编码");
        }
        return op;
    }

    private void markScalePending(Map<String, Object> scale, LocalDateTime now) {
        int newVersion = Db.asInt(scale.get("version")) == null ? 1 : Db.asInt(scale.get("version"));
        if ("CONFIRMED".equals(scale.get("configStatus"))) newVersion++;
        db.update("UPDATE scale SET config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                newVersion, now, scale.get("id"));
    }

    @Transactional
    public Map<String, Object> confirmScale(Long scaleId) {
        scope.requireAdmin();
        Map<String, Object> scale = db.one("SELECT * FROM scale WHERE id=? AND deleted=0", scaleId);
        if (scale == null) throw BizException.notFound("量表不存在");
        if (!Db.asLong(scale.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权确认其他科室量表");
        long itemCount = db.count("SELECT COUNT(*) FROM scale_item WHERE scale_id=? AND deleted=0", scaleId);
        if (itemCount == 0) throw BizException.badRequest("量表尚未配置题目，无法确认生效");
        long badOpt = db.count("SELECT COUNT(*) FROM scale_item i WHERE i.scale_id=? AND i.deleted=0 AND " +
                "(SELECT COUNT(*) FROM scale_option o WHERE o.scale_item_id=i.id AND o.deleted=0) < 2", scaleId);
        if (badOpt > 0) throw BizException.badRequest("量表存在选项少于两个的题目，无法确认生效");
        long ruleCount = db.count("SELECT COUNT(*) FROM scale_score_rule WHERE scale_id=? AND deleted=0", scaleId);
        if (ruleCount == 0) throw BizException.badRequest("量表尚未配置评分与阈值规则，无法确认生效");
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        Long uid = scope.current().getUserId();
        db.update("UPDATE scale SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                today, uid, now, now, scaleId);
        db.update("UPDATE scale_item SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE scale_id=? AND deleted=0",
                today, uid, now, now, scaleId);
        db.update("UPDATE scale_option SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE scale_id=? AND deleted=0",
                today, uid, now, now, scaleId);
        db.update("UPDATE scale_score_rule SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE scale_id=? AND deleted=0",
                today, uid, now, now, scaleId);
        audit.log("SCALE", "SCALE_CONFIRM", "SCALE", scaleId, "SUCCESS", "确认量表与评分阈值生效", null);
        return detailInternal(scaleId, true);
    }

    public Map<String, Object> detail(Long scaleId) {
        boolean patient = SecurityUtils.hasRole("PATIENT");
        if (patient) {
            Long patientId = scope.currentPatientId();
            Map<String, Object> p = db.one("SELECT dept_id FROM patient_profile WHERE id=?", patientId);
            Map<String, Object> s = db.one("SELECT dept_id, config_status FROM scale WHERE id=? AND deleted=0", scaleId);
            if (s == null) throw BizException.notFound("量表不存在");
            if (!Db.asLong(s.get("deptId")).equals(Db.asLong(p.get("deptId")))) throw new org.springframework.security.access.AccessDeniedException("无权访问该量表");
            if (!"CONFIRMED".equals(s.get("configStatus"))) throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "当前量表配置待医护确认");
            Map<String, Object> d = detailInternal(scaleId, false);
            d.remove("rules");
            return d;
        }
        scope.requireStaff();
        Map<String, Object> s = db.one("SELECT dept_id FROM scale WHERE id=? AND deleted=0", scaleId);
        if (s == null) throw BizException.notFound("量表不存在");
        if (!Db.asLong(s.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室量表");
        return detailInternal(scaleId, true);
    }

    private Map<String, Object> detailInternal(Long scaleId, boolean includeRules) {
        Map<String, Object> scale = db.one("SELECT s.*, d.dept_name FROM scale s LEFT JOIN org_department d ON d.id=s.dept_id WHERE s.id=? AND s.deleted=0", scaleId);
        if (scale == null) throw BizException.notFound("量表不存在");
        List<Map<String, Object>> items = db.list("SELECT * FROM scale_item WHERE scale_id=? AND deleted=0 ORDER BY item_no, id", scaleId);
        for (Map<String, Object> item : items) {
            item.put("options", db.list("SELECT * FROM scale_option WHERE scale_item_id=? AND deleted=0 ORDER BY sort_order, id", item.get("id")));
        }
        scale.put("items", items);
        if (includeRules) {
            scale.put("rules", db.list("SELECT * FROM scale_score_rule WHERE scale_id=? AND deleted=0 ORDER BY priority DESC, id", scaleId));
        }
        return scale;
    }
}