package com.hospital.stoma.modules.ai;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.config.AppProperties;
import com.hospital.stoma.modules.ai.provider.AiProvider;
import com.hospital.stoma.modules.ai.provider.MockAiProvider;
import com.hospital.stoma.modules.ai.provider.OllamaAiProvider;
import com.hospital.stoma.modules.ai.provider.QwenAiProvider;
import com.hospital.stoma.modules.human.HumanService;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class AiService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final AppProperties props;
    private final MockAiProvider mockProvider;
    private final QwenAiProvider qwenProvider;
    private final OllamaAiProvider ollamaProvider;
    private final HumanService humanService;

    public AiService(Db db, DataScopeService scope, AccessAuditService audit, AppProperties props,
                     MockAiProvider mockProvider, QwenAiProvider qwenProvider, OllamaAiProvider ollamaProvider,
                     HumanService humanService) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.props = props;
        this.mockProvider = mockProvider;
        this.qwenProvider = qwenProvider;
        this.ollamaProvider = ollamaProvider;
        this.humanService = humanService;
    }

    // ================= 知识库管理 =================
    public PageResult<Map<String, Object>> listKnowledge(Map<String, Object> query) {
        scope.requireAdmin();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE d.deleted=0 AND d.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "publishStatus");
        if (status != null) { where.append(" AND d.publish_status=?"); args.add(status); }
        String category = Req.str(query, "categoryCode");
        if (category != null) { where.append(" AND d.category_code=?"); args.add(category); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (d.doc_title LIKE ? OR d.keywords LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        long total = db.count("SELECT COUNT(*) FROM ai_knowledge_doc d" + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT d.*, e.title AS source_edu_title FROM ai_knowledge_doc d LEFT JOIN edu_article e ON e.id=d.source_edu_id" +
                where + " ORDER BY d.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> getKnowledge(Long id) {
        scope.requireAdmin();
        return requireKnowledge(id);
    }

    private Map<String, Object> requireKnowledge(Long id) {
        Map<String, Object> doc = db.one("SELECT * FROM ai_knowledge_doc WHERE id=? AND deleted=0", id);
        if (doc == null) throw BizException.notFound("知识库文档不存在");
        if (!Db.asLong(doc.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室知识库");
        return doc;
    }

    @Transactional
    public Map<String, Object> createKnowledge(Map<String, Object> body) {
        scope.requireAdmin();
        String publishStatus = Req.str(body, "publishStatus");
        if (publishStatus == null) publishStatus = "DRAFT";
        if (!List.of("DRAFT", "PUBLISHED", "OFFLINE").contains(publishStatus)) throw BizException.badRequest("发布状态不合法");
        boolean confirmed = "PUBLISHED".equals(publishStatus);
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO ai_knowledge_doc(dept_id, doc_title, category_code, keywords, content, source_edu_id, publish_status, config_status, " +
                        "version, effective_date, confirmed_by, confirmed_at, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), Req.strReq(body, "docTitle", "文档标题"), Req.str(body, "categoryCode"), Req.str(body, "keywords"),
                Req.strReq(body, "content", "文档内容"), Req.longVal(body, "sourceEduId"), publishStatus,
                confirmed ? "CONFIRMED" : "PENDING_CONFIRM", 1, confirmed ? LocalDate.now() : null,
                confirmed ? scope.current().getUserId() : null, confirmed ? now : null, now, now, scope.current().getUserId());
        audit.log("AI", "KB_CREATE", "AI_KNOWLEDGE_DOC", id, "SUCCESS", "新增 AI 知识库文档：" + publishStatus, null);
        return requireKnowledge(id);
    }

    @Transactional
    public Map<String, Object> updateKnowledge(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> doc = requireKnowledge(id);
        String publishStatus = Req.str(body, "publishStatus");
        if (publishStatus == null) publishStatus = String.valueOf(doc.get("publishStatus"));
        if (!List.of("DRAFT", "PUBLISHED", "OFFLINE").contains(publishStatus)) throw BizException.badRequest("发布状态不合法");
        int version = Db.asInt(doc.get("version")) == null ? 1 : Db.asInt(doc.get("version"));
        boolean wasConfirmed = "CONFIRMED".equals(doc.get("configStatus"));
        boolean confirmed = "PUBLISHED".equals(publishStatus);
        if (wasConfirmed && (!publishStatus.equals(doc.get("publishStatus")) || body.containsKey("content"))) version++;
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE ai_knowledge_doc SET doc_title=?, category_code=?, keywords=?, content=?, source_edu_id=?, publish_status=?, config_status=?, " +
                        "version=?, effective_date=?, confirmed_by=?, confirmed_at=?, update_time=?, update_by=? WHERE id=?",
                Req.str(body, "docTitle") == null ? doc.get("docTitle") : Req.str(body, "docTitle"),
                body.containsKey("categoryCode") ? Req.str(body, "categoryCode") : doc.get("categoryCode"),
                body.containsKey("keywords") ? Req.str(body, "keywords") : doc.get("keywords"),
                Req.str(body, "content") == null ? doc.get("content") : Req.str(body, "content"),
                body.containsKey("sourceEduId") ? Req.longVal(body, "sourceEduId") : doc.get("sourceEduId"),
                publishStatus, confirmed ? "CONFIRMED" : "PENDING_CONFIRM", version,
                confirmed ? LocalDate.now() : null, confirmed ? scope.current().getUserId() : null, confirmed ? now : null,
                now, scope.current().getUserId(), id);
        audit.log("AI", "KB_UPDATE", "AI_KNOWLEDGE_DOC", id, "SUCCESS", "更新 AI 知识库文档：" + publishStatus, null);
        return requireKnowledge(id);
    }

    // ================= 提示词管理 =================
    public List<Map<String, Object>> listPrompts() {
        scope.requireAdmin();
        return db.list("SELECT p.*, u.display_name AS confirmed_by_name FROM ai_prompt_template p LEFT JOIN sys_user u ON u.id=p.confirmed_by " +
                "WHERE p.dept_id=? AND p.deleted=0 ORDER BY p.id DESC", scope.deptId());
    }

    private Map<String, Object> requirePrompt(Long id) {
        Map<String, Object> p = db.one("SELECT * FROM ai_prompt_template WHERE id=? AND deleted=0", id);
        if (p == null) throw BizException.notFound("提示词模板不存在");
        if (!Db.asLong(p.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室提示词模板");
        return p;
    }

    @Transactional
    public Map<String, Object> createPrompt(Map<String, Object> body) {
        scope.requireAdmin();
        String code = Req.strReq(body, "promptCode", "提示词编码").toUpperCase();
        if (db.count("SELECT COUNT(*) FROM ai_prompt_template WHERE dept_id=? AND prompt_code=? AND deleted=0", scope.deptId(), code) > 0) {
            throw BizException.conflict("提示词编码已存在");
        }
        String provider = Req.str(body, "modelProvider");
        if (provider == null) provider = "QWEN";
        provider = provider.toUpperCase();
        if (!List.of("QWEN", "OLLAMA", "MOCK").contains(provider)) throw BizException.badRequest("模型提供方仅支持 QWEN/OLLAMA/MOCK");
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO ai_prompt_template(dept_id, prompt_code, prompt_name, system_prompt, model_provider, temperature, max_tokens, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), code, Req.strReq(body, "promptName", "模板名称"), Req.strReq(body, "systemPrompt", "系统提示词"), provider,
                body.get("temperature") == null ? new BigDecimal("0.30") : new BigDecimal(String.valueOf(body.get("temperature"))),
                Req.intVal(body, "maxTokens", 600), "PENDING_CONFIRM", 1, now, now, scope.current().getUserId());
        audit.log("AI", "PROMPT_CREATE", "AI_PROMPT_TEMPLATE", id, "SUCCESS", "新增提示词模板", null);
        return requirePrompt(id);
    }

    @Transactional
    public Map<String, Object> updatePrompt(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> p = requirePrompt(id);
        int version = Db.asInt(p.get("version")) == null ? 1 : Db.asInt(p.get("version"));
        if ("CONFIRMED".equals(p.get("configStatus"))) version++;
        String provider = Req.str(body, "modelProvider");
        if (provider != null) {
            provider = provider.toUpperCase();
            if (!List.of("QWEN", "OLLAMA", "MOCK").contains(provider)) throw BizException.badRequest("模型提供方仅支持 QWEN/OLLAMA/MOCK");
        } else provider = String.valueOf(p.get("modelProvider"));
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE ai_prompt_template SET prompt_name=?, system_prompt=?, model_provider=?, temperature=?, max_tokens=?, " +
                        "config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                Req.str(body, "promptName") == null ? p.get("promptName") : Req.str(body, "promptName"),
                Req.str(body, "systemPrompt") == null ? p.get("systemPrompt") : Req.str(body, "systemPrompt"), provider,
                body.get("temperature") == null ? p.get("temperature") : new BigDecimal(String.valueOf(body.get("temperature"))),
                Req.intVal(body, "maxTokens", Db.asInt(p.get("maxTokens"))), version, now, id);
        audit.log("AI", "PROMPT_UPDATE", "AI_PROMPT_TEMPLATE", id, "SUCCESS", "更新提示词模板，状态重置为待确认", null);
        return requirePrompt(id);
    }

    @Transactional
    public Map<String, Object> confirmPrompt(Long id) {
        scope.requireAdmin();
        requirePrompt(id);
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE ai_prompt_template SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                LocalDate.now(), scope.current().getUserId(), now, now, id);
        audit.log("AI", "PROMPT_CONFIRM", "AI_PROMPT_TEMPLATE", id, "SUCCESS", "确认提示词模板生效", null);
        return requirePrompt(id);
    }

    // ================= 急症词库管理 =================
    public List<Map<String, Object>> listKeywords() {
        scope.requireAdmin();
        return db.list("SELECT * FROM ai_emergency_keyword WHERE dept_id=? AND deleted=0 ORDER BY id", scope.deptId());
    }

    private Map<String, Object> requireKeyword(Long id) {
        Map<String, Object> k = db.one("SELECT * FROM ai_emergency_keyword WHERE id=? AND deleted=0", id);
        if (k == null) throw BizException.notFound("急症关键词不存在");
        if (!Db.asLong(k.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室急症词库");
        return k;
    }

    @Transactional
    public Map<String, Object> createKeyword(Map<String, Object> body) {
        scope.requireAdmin();
        String keyword = Req.strReq(body, "keyword", "关键词").trim();
        String matchType = Req.str(body, "matchType") == null ? "CONTAINS" : Req.str(body, "matchType").toUpperCase();
        validateKeyword(keyword, matchType);
        if (db.count("SELECT COUNT(*) FROM ai_emergency_keyword WHERE dept_id=? AND keyword=? AND deleted=0", scope.deptId(), keyword) > 0) {
            throw BizException.conflict("该急症关键词已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO ai_emergency_keyword(dept_id, keyword, category_code, match_type, alert_message, auto_create_ticket, enabled, " +
                        "config_status, version, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), keyword, Req.str(body, "categoryCode"), matchType, Req.strReq(body, "alertMessage", "警示文案"),
                Req.intVal(body, "autoCreateTicket", 1), Req.intVal(body, "enabled", 1), "PENDING_CONFIRM", 1, now, now, scope.current().getUserId());
        audit.log("AI", "KEYWORD_CREATE", "AI_EMERGENCY_KEYWORD", id, "SUCCESS", "新增急症关键词：" + keyword, null);
        return requireKeyword(id);
    }

    @Transactional
    public Map<String, Object> updateKeyword(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> k = requireKeyword(id);
        String keyword = Req.str(body, "keyword") == null ? String.valueOf(k.get("keyword")) : Req.str(body, "keyword").trim();
        String matchType = Req.str(body, "matchType") == null ? String.valueOf(k.get("matchType")) : Req.str(body, "matchType").toUpperCase();
        validateKeyword(keyword, matchType);
        if (db.count("SELECT COUNT(*) FROM ai_emergency_keyword WHERE dept_id=? AND keyword=? AND id<>? AND deleted=0", scope.deptId(), keyword, id) > 0) {
            throw BizException.conflict("该急症关键词已存在");
        }
        int version = Db.asInt(k.get("version")) == null ? 1 : Db.asInt(k.get("version"));
        if ("CONFIRMED".equals(k.get("configStatus"))) version++;
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE ai_emergency_keyword SET keyword=?, category_code=?, match_type=?, alert_message=?, auto_create_ticket=?, enabled=?, " +
                        "config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE id=?",
                keyword, body.containsKey("categoryCode") ? Req.str(body, "categoryCode") : k.get("categoryCode"), matchType,
                Req.str(body, "alertMessage") == null ? k.get("alertMessage") : Req.str(body, "alertMessage"),
                Req.intVal(body, "autoCreateTicket", Db.asInt(k.get("autoCreateTicket"))),
                Req.intVal(body, "enabled", Db.asInt(k.get("enabled"))), version, now, id);
        audit.log("AI", "KEYWORD_UPDATE", "AI_EMERGENCY_KEYWORD", id, "SUCCESS", "更新急症关键词，状态重置为待确认", null);
        return requireKeyword(id);
    }

    @Transactional
    public Map<String, Object> confirmKeyword(Long id) {
        scope.requireAdmin();
        requireKeyword(id);
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE ai_emergency_keyword SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?",
                LocalDate.now(), scope.current().getUserId(), now, now, id);
        audit.log("AI", "KEYWORD_CONFIRM", "AI_EMERGENCY_KEYWORD", id, "SUCCESS", "确认急症关键词生效", null);
        return requireKeyword(id);
    }

    private void validateKeyword(String keyword, String matchType) {
        if (!List.of("CONTAINS", "EXACT", "REGEX").contains(matchType)) throw BizException.badRequest("匹配类型仅支持 CONTAINS/EXACT/REGEX");
        if ("REGEX".equals(matchType)) {
            try {
                Pattern.compile(keyword);
            } catch (Exception e) {
                throw BizException.badRequest("正则表达式格式非法");
            }
        }
    }

    // ================= 问答记录查询（医护端） =================
    public PageResult<Map<String, Object>> listQaRecords(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE q.deleted=0 AND q.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND p.owner_staff_id=?");
            args.add(scope.staffId());
        }
        String patientName = Req.str(query, "patientName");
        if (patientName != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(patientName)); }
        Boolean hitEmergency = Req.boolVal(query, "hitEmergency", null);
        if (hitEmergency != null) { where.append(" AND q.hit_emergency=?"); args.add(hitEmergency ? 1 : 0); }
        Boolean degraded = Req.boolVal(query, "degraded", null);
        if (degraded != null) { where.append(" AND q.degraded=?"); args.add(degraded ? 1 : 0); }
        String sourceType = Req.str(query, "sourceType");
        if (sourceType != null) { where.append(" AND q.source_type=?"); args.add(sourceType); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (q.question_text LIKE ? OR q.answer_text LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        LocalDate dateFrom = Db.asDate(query.get("dateFrom"));
        if (dateFrom != null) { where.append(" AND q.create_time>=?"); args.add(dateFrom.atStartOfDay()); }
        LocalDate dateTo = Db.asDate(query.get("dateTo"));
        if (dateTo != null) { where.append(" AND q.create_time<?"); args.add(dateTo.plusDays(1).atStartOfDay()); }
        String from = " FROM ai_qa_record q JOIN patient_profile p ON p.id=q.patient_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT q.*, p.patient_name, p.phone_masked" + from + where +
                " ORDER BY q.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        for (Map<String, Object> r : rows) {
            r.put("citedKbIds", JsonUtil.parseObjectList(r.get("citedKbIds") == null ? "[]" : String.valueOf(r.get("citedKbIds"))));
        }
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    // ================= 患者自助问答 =================
    public Map<String, Object> ask(Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw BizException.notFound("患者不存在");
        Long deptId = Db.asLong(patient.get("deptId"));
        String question = Req.strReq(body, "questionText", "咨询问题");
        if (question.length() > 1000) throw BizException.badRequest("问题内容不能超过 1000 字");
        List<?> fileIds = body.get("attachmentFileIds") instanceof List<?> l ? l : List.of();
        String sessionKey = Req.str(body, "sessionKey");
        long startMs = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();

        // 1) 急症词前置硬拦截：命中不调用任何大模型
        List<Map<String, Object>> keywords = db.list("SELECT * FROM ai_emergency_keyword WHERE dept_id=? AND enabled=1 AND deleted=0 ORDER BY id", deptId);
        Map<String, Object> matchedKeyword = null;
        for (Map<String, Object> kw : keywords) {
            if (matchesKeyword(question, kw)) { matchedKeyword = kw; break; }
        }
        if (matchedKeyword != null) {
            String alert = String.valueOf(matchedKeyword.get("alertMessage"));
            Long ticketId = null;
            String ticketNote = null;
            if (Db.asInt(matchedKeyword.get("autoCreateTicket")) != null && Db.asInt(matchedKeyword.get("autoCreateTicket")) == 1) {
                try {
                    Map<String, Object> ticket = humanService.createTicketForPatient(patientId, deptId, "AI_EMERGENCY", null, question, fileIds);
                    ticketId = Db.asLong(ticket.get("id"));
                } catch (Exception e) {
                    ticketNote = e instanceof BizException ? e.getMessage() : "人工工单暂未创建，请立即前往急诊或拨打120";
                }
            }
            int latency = (int) (System.currentTimeMillis() - startMs);
            long recordId = insertQaRecord(patientId, deptId, sessionKey, question, fileIds, 1, String.valueOf(matchedKeyword.get("keyword")),
                    alert, "EMERGENCY", List.of(), 0, latency, ticketId);
            if (ticketId != null) {
                db.update("UPDATE consult_ticket SET source_ref_id=?, update_time=? WHERE id=?", recordId, now, ticketId);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("recordId", recordId);
            res.put("answerText", alert);
            res.put("hitEmergency", true);
            res.put("matchedKeyword", matchedKeyword.get("keyword"));
            res.put("sourceType", "EMERGENCY");
            res.put("citedKbIds", new ArrayList<>());
            res.put("degraded", false);
            res.put("latencyMs", latency);
            res.put("ticketId", ticketId);
            if (ticketNote != null) res.put("ticketNote", ticketNote);
            audit.log("AI", "EMERGENCY_INTERCEPT", "AI_QA_RECORD", recordId, "SUCCESS", "急症词命中：" + matchedKeyword.get("keyword") + "，未调用大模型", null);
            return res;
        }

        // 2) 院内已发布知识库检索
        List<KbHit> hits = retrieveKnowledge(deptId, question);
        List<Long> citedIds = new ArrayList<>();
        StringBuilder kbContext = new StringBuilder();
        int idx = 1;
        for (KbHit hit : hits) {
            citedIds.add(hit.id);
            kbContext.append("【资料").append(idx++).append("：").append(hit.title).append("】")
                    .append(clip(hit.content, 450)).append("\n");
        }

        // 3) 取提示词模板（优先已确认，其次最新），调用配置的 AiProvider；失败/超时降级 Mock
        Map<String, Object> prompt = db.one("SELECT * FROM ai_prompt_template WHERE dept_id=? AND prompt_code='STOMA_QA_SYSTEM' AND deleted=0 " +
                "ORDER BY CASE WHEN config_status='CONFIRMED' THEN 0 ELSE 1 END, id DESC LIMIT 1", deptId);
        String systemPrompt = prompt == null || prompt.get("systemPrompt") == null
                ? "你是医院造口术后随访健康管理助手。请仅依据提供的院内知识库资料，用通俗简洁的中文回答；不得作出诊断或调整用药建议；提醒患者如有不适及时线下就医。"
                : String.valueOf(prompt.get("systemPrompt"));
        Map<String, Object> options = new LinkedHashMap<>();
        if (prompt != null) {
            options.put("temperature", prompt.get("temperature"));
            options.put("maxTokens", prompt.get("maxTokens"));
        }
        String configured = props.getAiProvider() == null ? "mock" : props.getAiProvider().trim().toLowerCase();
        AiProvider provider;
        String providerName;
        if ("qwen".equals(configured)) { provider = qwenProvider; providerName = "qwen"; }
        else if ("ollama".equals(configured)) { provider = ollamaProvider; providerName = "ollama"; }
        else { provider = mockProvider; providerName = "mock"; }

        String answer;
        String sourceType;
        boolean degraded = false;
        if ("mock".equals(providerName)) {
            answer = mockProvider.answer(systemPrompt, question, kbContext.toString(), options);
            sourceType = hits.isEmpty() ? "MOCK" : "KB";
        } else {
            try {
                answer = provider.answer(systemPrompt, question, kbContext.toString(), options);
                if (answer == null || answer.isBlank()) throw new IllegalStateException("模型返回空内容");
                answer = ensureDisclaimer(answer.trim());
                sourceType = "LLM";
            } catch (Exception e) {
                degraded = true;
                answer = mockProvider.answer(systemPrompt, question, kbContext.toString(), options);
                sourceType = "MOCK";
            }
        }
        int latency = (int) (System.currentTimeMillis() - startMs);
        long recordId = insertQaRecord(patientId, deptId, sessionKey, question, fileIds, 0, null, answer, sourceType, citedIds, degraded ? 1 : 0, latency, null);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("recordId", recordId);
        res.put("answerText", answer);
        res.put("hitEmergency", false);
        res.put("sourceType", sourceType);
        res.put("citedKbIds", citedIds);
        res.put("degraded", degraded);
        res.put("latencyMs", latency);
        res.put("provider", providerName);
        res.put("aiConfigPending", prompt == null || !"CONFIRMED".equals(prompt.get("configStatus")));
        audit.log("AI", "QA_ASK", "AI_QA_RECORD", recordId, "SUCCESS", "问答完成，来源 " + sourceType + "，降级 " + degraded + "，耗时 " + latency + "ms", null);
        return res;
    }

    public List<Map<String, Object>> patientHistory(Map<String, Object> query) {
        Long patientId = scope.currentPatientId();
        int limit = Math.min(Math.max(Req.intVal(query, "limit", 50), 1), 100);
        List<Map<String, Object>> rows = db.list("SELECT q.id, q.session_key, q.question_text, q.attachment_file_ids, q.hit_emergency, q.matched_keyword, " +
                "q.answer_text, q.source_type, q.cited_kb_ids, q.degraded, q.latency_ms, q.ticket_id, q.create_time, t.ticket_no " +
                "FROM ai_qa_record q LEFT JOIN consult_ticket t ON t.id=q.ticket_id WHERE q.patient_id=? AND q.deleted=0 ORDER BY q.id DESC LIMIT ?", patientId, limit);
        for (Map<String, Object> r : rows) {
            r.put("citedKbIds", JsonUtil.parseObjectList(r.get("citedKbIds") == null ? "[]" : String.valueOf(r.get("citedKbIds"))));
            r.put("attachmentFileIds", JsonUtil.parseObjectList(r.get("attachmentFileIds") == null ? "[]" : String.valueOf(r.get("attachmentFileIds"))));
        }
        return rows;
    }

    private long insertQaRecord(Long patientId, Long deptId, String sessionKey, String question, List<?> fileIds, int hitEmergency,
                                String matchedKeyword, String answer, String sourceType, List<Long> citedIds, int degraded, int latencyMs, Long ticketId) {
        LocalDateTime now = LocalDateTime.now();
        return db.insert("INSERT INTO ai_qa_record(patient_id, dept_id, session_key, question_text, attachment_file_ids, hit_emergency, matched_keyword, " +
                        "answer_text, source_type, cited_kb_ids, degraded, latency_ms, ticket_id, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                patientId, deptId, sessionKey, question, fileIds == null || fileIds.isEmpty() ? null : JsonUtil.toJson(fileIds), hitEmergency,
                matchedKeyword, answer, sourceType, citedIds == null || citedIds.isEmpty() ? null : JsonUtil.toJson(citedIds), degraded,
                latencyMs, ticketId, now, now, scope.current().getUserId());
    }

    private boolean matchesKeyword(String question, Map<String, Object> kw) {
        String keyword = kw.get("keyword") == null ? "" : String.valueOf(kw.get("keyword")).trim();
        if (keyword.isEmpty()) return false;
        String type = kw.get("matchType") == null ? "CONTAINS" : String.valueOf(kw.get("matchType")).toUpperCase();
        String qLower = question.toLowerCase();
        return switch (type) {
            case "EXACT" -> qLower.equals(keyword.toLowerCase());
            case "REGEX" -> {
                try { yield Pattern.compile(keyword, Pattern.CASE_INSENSITIVE).matcher(question).find(); }
                catch (Exception e) { yield false; }
            }
            default -> qLower.contains(keyword.toLowerCase());
        };
    }

    private List<KbHit> retrieveKnowledge(Long deptId, String question) {
        List<Map<String, Object>> docs = db.list("SELECT id, doc_title, keywords, content, category_code FROM ai_knowledge_doc " +
                "WHERE dept_id=? AND deleted=0 AND publish_status='PUBLISHED' AND config_status='CONFIRMED'", deptId);
        String qLower = question.toLowerCase();
        List<KbHit> hits = new ArrayList<>();
        for (Map<String, Object> doc : docs) {
            int score = 0;
            String keywords = doc.get("keywords") == null ? "" : String.valueOf(doc.get("keywords"));
            for (String kw : keywords.split("[,，;；、\\s]+")) {
                String k = kw.trim();
                if (k.isEmpty()) continue;
                if (qLower.contains(k.toLowerCase())) score += Math.max(2, k.length() * 2);
            }
            String title = doc.get("docTitle") == null ? "" : String.valueOf(doc.get("docTitle"));
            for (String token : title.split("[,，。、\\s/]+")) {
                String t = token.trim();
                if (t.length() >= 2 && qLower.contains(t.toLowerCase())) score += 2;
            }
            if (score > 0) {
                hits.add(new KbHit(Db.asLong(doc.get("id")), title, String.valueOf(doc.get("content")), score));
            }
        }
        hits.sort(Comparator.comparingInt((KbHit h) -> h.score).reversed().thenComparing(h -> h.id));
        return hits.size() > 3 ? new ArrayList<>(hits.subList(0, 3)) : hits;
    }

    private String clip(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "……";
    }

    private String ensureDisclaimer(String answer) {
        if (answer.contains("不作诊疗依据")) return answer;
        return answer + "\n\n温馨提示：以上内容仅供健康管理参考，不作诊疗依据；如有不适请及时线下就医。";
    }

    private record KbHit(Long id, String title, String content, int score) {
    }
}