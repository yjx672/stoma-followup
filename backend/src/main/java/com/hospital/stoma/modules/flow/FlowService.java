package com.hospital.stoma.modules.flow;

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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 通用审批流引擎 + 患者注销申请与不可恢复匿名化。 */
@Service
public class FlowService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public FlowService(Db db, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
    }

    // ================= 审批流定义 =================
    public List<Map<String, Object>> listDefs() {
        scope.requireStaff();
        List<Map<String, Object>> flows = db.list("SELECT f.*, d.dept_name FROM approval_flow f LEFT JOIN org_department d ON d.id=f.dept_id " +
                "WHERE f.deleted=0 AND f.dept_id=? ORDER BY f.id", scope.deptId());
        for (Map<String, Object> f : flows) {
            f.put("nodes", db.list("SELECT * FROM approval_node WHERE flow_id=? AND deleted=0 ORDER BY node_order, id", f.get("id")));
        }
        return flows;
    }

    @Transactional
    public Map<String, Object> createDef(Map<String, Object> body) {
        scope.requireAdmin();
        String code = Req.strReq(body, "flowCode", "审批流编码").toUpperCase();
        if (db.count("SELECT COUNT(*) FROM approval_flow WHERE dept_id=? AND flow_code=? AND deleted=0 AND version=1", scope.deptId(), code) > 0) {
            throw BizException.conflict("审批流编码已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO approval_flow(dept_id, flow_code, flow_name, enabled, config_status, version, create_time, update_time) VALUES (?,?,?,?,?,?,?,?)",
                scope.deptId(), code, Req.strReq(body, "flowName", "审批流名称"), Req.intVal(body, "enabled", 1), "PENDING_CONFIRM", 1, now, now);
        saveNodes(id, body.get("nodes"), "PENDING_CONFIRM", 1, now);
        audit.log("FLOW", "FLOW_CREATE", "APPROVAL_FLOW", id, "SUCCESS", "新增审批流 " + code, null);
        return getDef(id);
    }

    @Transactional
    public Map<String, Object> updateDef(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> flow = db.one("SELECT * FROM approval_flow WHERE id=? AND deleted=0", id);
        if (flow == null) throw BizException.notFound("审批流不存在");
        if (!Db.asLong(flow.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权修改其他科室审批流");
        int version = Db.asInt(flow.get("version")) == null ? 1 : Db.asInt(flow.get("version"));
        if ("CONFIRMED".equals(flow.get("configStatus"))) version++;
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE approval_flow SET flow_name=?, enabled=?, config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, " +
                "confirmed_at=NULL, update_time=? WHERE id=?",
                Req.str(body, "flowName") == null ? flow.get("flowName") : Req.str(body, "flowName"),
                Req.intVal(body, "enabled", Db.asInt(flow.get("enabled"))), version, now, id);
        if (body.containsKey("nodes")) {
            db.update("UPDATE approval_node SET deleted=1, update_time=? WHERE flow_id=? AND deleted=0", now, id);
            saveNodes(id, body.get("nodes"), "PENDING_CONFIRM", version, now);
        } else {
            db.update("UPDATE approval_node SET config_status='PENDING_CONFIRM', version=?, effective_date=NULL, confirmed_by=NULL, confirmed_at=NULL, update_time=? WHERE flow_id=? AND deleted=0",
                    version, now, id);
        }
        audit.log("FLOW", "FLOW_UPDATE", "APPROVAL_FLOW", id, "SUCCESS", "更新审批流定义，状态重置为待确认", null);
        return getDef(id);
    }

    private void saveNodes(Long flowId, Object nodesObj, String status, int version, LocalDateTime now) {
        List<Map<String, Object>> nodes = Db.castList(nodesObj);
        if (nodes.isEmpty()) throw BizException.badRequest("审批流至少需要一个审批节点");
        int order = 0;
        for (Map<String, Object> n : nodes) {
            order++;
            int nodeOrder = Req.intVal(n, "nodeOrder", order);
            String role = Req.strReq(n, "approverRole", "审批角色");
            if (!List.of("DEPT_ADMIN", "MEDICAL").contains(role)) throw BizException.badRequest("审批角色仅支持 DEPT_ADMIN 或 MEDICAL");
            String actionType = Req.str(n, "actionType");
            if (actionType == null) actionType = "APPROVE";
            if (!List.of("APPROVE", "EXECUTE_ANONYMIZE").contains(actionType)) throw BizException.badRequest("节点动作类型不合法");
            db.insert("INSERT INTO approval_node(flow_id, node_order, node_code, node_name, approver_role, action_type, config_status, version, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?)",
                    flowId, nodeOrder, Req.str(n, "nodeCode") == null ? "NODE_" + nodeOrder : Req.str(n, "nodeCode"),
                    Req.str(n, "nodeName") == null ? "审批节点" + nodeOrder : Req.str(n, "nodeName"), role, actionType, status, version, now, now);
        }
    }

    private Map<String, Object> getDef(Long id) {
        Map<String, Object> flow = db.one("SELECT f.*, d.dept_name FROM approval_flow f LEFT JOIN org_department d ON d.id=f.dept_id WHERE f.id=? AND f.deleted=0", id);
        if (flow == null) throw BizException.notFound("审批流不存在");
        flow.put("nodes", db.list("SELECT * FROM approval_node WHERE flow_id=? AND deleted=0 ORDER BY node_order, id", id));
        return flow;
    }

    @Transactional
    public Map<String, Object> confirmDef(Long id) {
        scope.requireAdmin();
        Map<String, Object> flow = db.one("SELECT * FROM approval_flow WHERE id=? AND deleted=0", id);
        if (flow == null) throw BizException.notFound("审批流不存在");
        if (!Db.asLong(flow.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权确认其他科室审批流");
        if (db.count("SELECT COUNT(*) FROM approval_node WHERE flow_id=? AND deleted=0", id) == 0) throw BizException.badRequest("审批流至少需要一个节点");
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        Long uid = scope.current().getUserId();
        db.update("UPDATE approval_flow SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE id=?", today, uid, now, now, id);
        db.update("UPDATE approval_node SET config_status='CONFIRMED', effective_date=?, confirmed_by=?, confirmed_at=?, update_time=? WHERE flow_id=? AND deleted=0", today, uid, now, now, id);
        audit.log("FLOW", "FLOW_CONFIRM", "APPROVAL_FLOW", id, "SUCCESS", "确认审批流配置生效", null);
        return getDef(id);
    }

    // ================= 审批实例 =================
    @Transactional
    public Long createInstance(String flowCode, String bizType, Long bizId, Long applicantId, Long deptId, Map<String, Object> initialData) {
        Map<String, Object> flow = db.one("SELECT * FROM approval_flow WHERE dept_id=? AND flow_code=? AND enabled=1 AND config_status='CONFIRMED' AND deleted=0 ORDER BY id DESC LIMIT 1",
                deptId, flowCode);
        if (flow == null) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前审批流程配置待科室负责人确认");
        List<Map<String, Object>> nodes = db.list("SELECT * FROM approval_node WHERE flow_id=? AND deleted=0 ORDER BY node_order, id", flow.get("id"));
        if (nodes.isEmpty()) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "当前审批流程配置待科室负责人确认");
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> applyEvent = new LinkedHashMap<>();
        applyEvent.put("event", "APPLY");
        applyEvent.put("applicantId", applicantId);
        applyEvent.put("time", now.toString());
        applyEvent.put("comment", "发起申请");
        applyEvent.put("data", initialData == null ? new LinkedHashMap<>() : initialData);
        List<Object> history = new ArrayList<>();
        history.add(applyEvent);
        long instanceId = db.insert("INSERT INTO approval_instance(flow_id, flow_code, biz_type, biz_id, applicant_id, current_node_order, status, history_json, " +
                        "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?)",
                flow.get("id"), flowCode, bizType, bizId, applicantId, nodes.get(0).get("nodeOrder"), "PENDING", JsonUtil.toJson(history), now, now);
        notifyApprovers(deptId, String.valueOf(nodes.get(0).get("approverRole")), "审批待办",
                "您有新的审批待办：" + flow.get("flowName"), "APPROVAL_INSTANCE", instanceId);
        return instanceId;
    }

    private void notifyApprovers(Long deptId, String roleCode, String title, String content, String bizType, Long bizId) {
        List<Map<String, Object>> users = db.list("SELECT u.id FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.id JOIN sys_role r ON r.id=ur.role_id " +
                "WHERE u.dept_id=? AND u.deleted=0 AND u.status='ACTIVE' AND ur.deleted=0 AND r.role_code=? AND r.deleted=0", deptId, roleCode);
        LocalDateTime now = LocalDateTime.now();
        for (Map<String, Object> u : users) {
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                            "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    u.get("id"), "APPROVAL_TODO", title, content, bizType, bizId, 0, 1, now, now, now);
        }
    }

    public List<Map<String, Object>> todos() {
        scope.requireStaff();
        String role = scope.current().getRole();
        List<Map<String, Object>> list = db.list("SELECT i.id, i.flow_id, i.flow_code, i.biz_type, i.biz_id, i.applicant_id, i.current_node_order, i.status, " +
                "i.history_json, i.create_time, f.flow_name, f.flow_code AS flow_code_name, n.node_name, n.approver_role, n.action_type, " +
                "u.display_name AS applicant_name " +
                "FROM approval_instance i JOIN approval_flow f ON f.id=i.flow_id " +
                "JOIN approval_node n ON n.flow_id=i.flow_id AND n.node_order=i.current_node_order AND n.deleted=0 " +
                "LEFT JOIN sys_user u ON u.id=i.applicant_id " +
                "WHERE i.status='PENDING' AND i.deleted=0 AND n.approver_role=? AND f.dept_id=? ORDER BY i.id ASC", role, scope.deptId());
        for (Map<String, Object> item : list) {
            enrichInstance(item);
        }
        return list;
    }

    @Transactional
    public Map<String, Object> action(Long instanceId, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> instance = db.one("SELECT * FROM approval_instance WHERE id=? AND deleted=0", instanceId);
        if (instance == null) throw BizException.notFound("审批实例不存在");
        if (!"PENDING".equals(instance.get("status"))) throw BizException.conflict("该审批已处理完成，请勿重复操作");
        Map<String, Object> flow = db.one("SELECT * FROM approval_flow WHERE id=? AND deleted=0", instance.get("flowId"));
        if (flow == null || !Db.asLong(flow.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权审批其他科室事项");
        Map<String, Object> node = db.one("SELECT * FROM approval_node WHERE flow_id=? AND node_order=? AND deleted=0", instance.get("flowId"), instance.get("currentNodeOrder"));
        if (node == null) throw BizException.notFound("当前审批节点不存在");
        if (!scope.current().getRole().equals(node.get("approverRole"))) throw new org.springframework.security.access.AccessDeniedException("当前节点无权审批");
        String action = Req.strReq(body, "action", "审批动作").toUpperCase();
        if (!action.equals("APPROVE") && !action.equals("REJECT")) throw BizException.badRequest("审批动作仅支持 APPROVE 或 REJECT");
        String comment = Req.str(body, "comment");
        List<Map<String, Object>> history = toMapList(JsonUtil.parseObjectList(instance.get("historyJson") == null ? "[]" : String.valueOf(instance.get("historyJson"))));
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("event", action);
        event.put("nodeOrder", instance.get("currentNodeOrder"));
        event.put("nodeName", node.get("nodeName"));
        event.put("operatorId", scope.current().getUserId());
        event.put("operatorName", scope.current().getUserId() == null ? "" : String.valueOf(db.str("SELECT display_name FROM sys_user WHERE id=?", scope.current().getUserId())));
        event.put("comment", comment == null ? "" : comment);
        event.put("time", now.toString());
        history.add(event);
        if ("REJECT".equals(action)) {
            db.update("UPDATE approval_instance SET status='REJECTED', history_json=?, finished_at=?, update_time=? WHERE id=?",
                    JsonUtil.toJson(history), now, now, instanceId);
            onRejected(instance, history, comment);
            audit.log("FLOW", "APPROVAL_REJECT", "APPROVAL_INSTANCE", instanceId, "SUCCESS", "审批驳回：" + comment, null);
            return db.one("SELECT * FROM approval_instance WHERE id=?", instanceId);
        }
        Map<String, Object> next = db.one("SELECT * FROM approval_node WHERE flow_id=? AND node_order>? AND deleted=0 ORDER BY node_order ASC LIMIT 1",
                instance.get("flowId"), instance.get("currentNodeOrder"));
        if (next != null) {
            db.update("UPDATE approval_instance SET current_node_order=?, history_json=?, update_time=? WHERE id=?",
                    next.get("nodeOrder"), JsonUtil.toJson(history), now, instanceId);
            notifyApprovers(Db.asLong(flow.get("deptId")), String.valueOf(next.get("approverRole")), "审批待办",
                    "您有新的审批待办：" + flow.get("flowName"), "APPROVAL_INSTANCE", instanceId);
            audit.log("FLOW", "APPROVAL_PASS_NODE", "APPROVAL_INSTANCE", instanceId, "SUCCESS", "审批通过，流转至下一节点", null);
        } else {
            db.update("UPDATE approval_instance SET status='APPROVED', history_json=?, finished_at=?, update_time=? WHERE id=?",
                    JsonUtil.toJson(history), now, now, instanceId);
            onApproved(instance, history, now);
            audit.log("FLOW", "APPROVAL_APPROVE", "APPROVAL_INSTANCE", instanceId, "SUCCESS", "审批最终通过并执行业务联动", null);
        }
        return db.one("SELECT * FROM approval_instance WHERE id=?", instanceId);
    }

    private void onApproved(Map<String, Object> instance, List<Map<String, Object>> history, LocalDateTime now) {
        String bizType = String.valueOf(instance.get("bizType"));
        Long bizId = Db.asLong(instance.get("bizId"));
        Map<String, Object> initialData = extractInitialData(history);
        Long applicantId = Db.asLong(instance.get("applicantId"));
        if ("PLAN_ADJUST".equals(bizType)) {
            Map<String, Object> plan = db.one("SELECT * FROM followup_plan WHERE id=? AND deleted=0", bizId);
            if (plan != null) {
                LocalDate oldDate = Db.asDate(plan.get("planDate"));
                LocalDate newDate = Db.asDate(initialData.get("requestedPlanDate"));
                if (newDate != null) {
                    db.update("UPDATE followup_plan SET plan_date=?, adjust_count=adjust_count+1, plan_status='PENDING', timeliness_status=NULL, update_time=? WHERE id=?",
                            newDate, now, bizId);
                    db.insert("INSERT INTO followup_plan_adjust_log(plan_id, patient_id, change_type, old_plan_date, new_plan_date, reason, approval_instance_id, operator_id, create_time, update_time) " +
                                    "VALUES (?,?,?,?,?,?,?,?,?,?)",
                            bizId, plan.get("patientId"), "APPROVAL_ADJUST", oldDate, newDate,
                            initialData.get("reason") == null ? "超限计划调整审批通过" : String.valueOf(initialData.get("reason")),
                            instance.get("id"), applicantId == null ? 0L : applicantId, now, now);
                }
                notify(applicantId, "PLAN_ADJUST_APPROVED", "计划调整审批通过", "您的随访计划调整申请已通过审批", "FOLLOWUP_PLAN", bizId);
            }
        } else if ("PATIENT_CANCEL".equals(bizType)) {
            Map<String, Object> req = db.one("SELECT * FROM patient_cancellation_request WHERE id=? AND deleted=0", bizId);
            if (req != null) {
                db.update("UPDATE patient_cancellation_request SET status='APPROVED', approved_by=?, approved_at=?, update_time=? WHERE id=?",
                        scope.current().getUserId(), now, now, bizId);
                Object patientUserId = db.str("SELECT user_id FROM patient_profile WHERE id=?", req.get("patientId"));
                Long uid = Db.asLong(patientUserId);
                notify(uid, "CANCEL_APPROVED", "注销申请审批通过", "您的注销申请已审批通过，科室将在核实后执行账号停用与数据匿名化处理。", "PATIENT_CANCEL", bizId);
            }
        }
    }

    private void onRejected(Map<String, Object> instance, List<Map<String, Object>> history, String comment) {
        String bizType = String.valueOf(instance.get("bizType"));
        Long bizId = Db.asLong(instance.get("bizId"));
        LocalDateTime now = LocalDateTime.now();
        Long applicantId = Db.asLong(instance.get("applicantId"));
        if ("PLAN_ADJUST".equals(bizType)) {
            db.update("UPDATE followup_plan SET plan_status='PENDING', update_time=? WHERE id=? AND plan_status='ADJUST_PENDING_APPROVAL'", now, bizId);
            notify(applicantId, "PLAN_ADJUST_REJECTED", "计划调整审批驳回", "您的随访计划调整申请被驳回" + (comment == null || comment.isBlank() ? "" : "：" + comment), "FOLLOWUP_PLAN", bizId);
        } else if ("PATIENT_CANCEL".equals(bizType)) {
            Map<String, Object> req = db.one("SELECT * FROM patient_cancellation_request WHERE id=? AND deleted=0", bizId);
            if (req != null) {
                db.update("UPDATE patient_cancellation_request SET status='REJECTED', update_time=? WHERE id=?", now, bizId);
                db.update("UPDATE patient_profile SET account_status='ACTIVE', update_time=? WHERE id=? AND account_status='CANCEL_PENDING'", now, req.get("patientId"));
                notify(applicantId, "CANCEL_REJECTED", "注销申请被驳回", "您的注销申请被驳回" + (comment == null || comment.isBlank() ? "" : "：" + comment), "PATIENT_CANCEL", bizId);
            }
        }
    }

    private void enrichInstance(Map<String, Object> item) {
        String bizType = String.valueOf(item.get("bizType"));
        Long bizId = Db.asLong(item.get("bizId"));
        List<Map<String, Object>> history = toMapList(JsonUtil.parseObjectList(item.get("historyJson") == null ? "[]" : String.valueOf(item.get("historyJson"))));
        Map<String, Object> initial = extractInitialData(history);
        item.put("requestData", initial);
        item.put("history", history);
        if ("PLAN_ADJUST".equals(bizType)) {
            Map<String, Object> plan = db.one("SELECT pl.id, pl.timepoint_name, pl.plan_date, pl.plan_status, pl.patient_id, p.patient_name, p.phone_masked " +
                    "FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id WHERE pl.id=?", bizId);
            if (plan != null) {
                item.put("patientName", plan.get("patientName"));
                item.put("phoneMasked", plan.get("phoneMasked"));
                item.put("patientId", plan.get("patientId"));
                item.put("timepointName", plan.get("timepointName"));
                item.put("currentPlanDate", plan.get("planDate"));
                item.put("bizSummary", "计划调整：" + plan.get("patientName") + " / " + plan.get("timepointName"));
            }
        } else if ("PATIENT_CANCEL".equals(bizType)) {
            Map<String, Object> req = db.one("SELECT r.id, r.patient_id, r.reason, r.status, p.patient_name, p.phone_masked FROM patient_cancellation_request r " +
                    "JOIN patient_profile p ON p.id=r.patient_id WHERE r.id=?", bizId);
            if (req != null) {
                item.put("patientName", req.get("patientName"));
                item.put("phoneMasked", req.get("phoneMasked"));
                item.put("patientId", req.get("patientId"));
                item.put("reason", req.get("reason"));
                item.put("requestStatus", req.get("status"));
                item.put("bizSummary", "患者注销申请：" + req.get("patientName"));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractInitialData(List<Map<String, Object>> history) {
        if (history == null) return new LinkedHashMap<>();
        for (Map<String, Object> h : history) {
            if ("APPLY".equals(h.get("event")) && h.get("data") instanceof Map<?, ?> m) {
                Map<String, Object> data = new LinkedHashMap<>();
                m.forEach((k, v) -> data.put(String.valueOf(k), v));
                return data;
            }
        }
        return new LinkedHashMap<>();
    }

    private List<Map<String, Object>> toMapList(List<Object> objects) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object o : objects) {
            if (o instanceof Map<?, ?> m) {
                Map<String, Object> copy = new LinkedHashMap<>();
                m.forEach((k, v) -> copy.put(String.valueOf(k), v));
                list.add(copy);
            }
        }
        return list;
    }

    private void notify(Long receiverId, String msgType, String title, String content, String bizType, Long bizId) {
        if (receiverId == null) return;
        LocalDateTime now = LocalDateTime.now();
        db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                        "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                receiverId, msgType, title, content, bizType, bizId, 0, 1, now, now, now);
    }

    // ================= 患者注销申请 =================
    @Transactional
    public Map<String, Object> applyCancellation(Map<String, Object> body) {
        Long patientId = scope.currentPatientId();
        String reason = Req.strReq(body, "reason", "注销原因");
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw BizException.notFound("患者不存在");
        if (!"ACTIVE".equals(patient.get("accountStatus"))) throw BizException.conflict("当前账号状态无法提交注销申请");
        if (db.count("SELECT COUNT(*) FROM patient_cancellation_request WHERE patient_id=? AND deleted=0 AND status IN ('PENDING','APPROVED')", patientId) > 0) {
            throw BizException.conflict("您已有处理中的注销申请，请勿重复提交");
        }
        LocalDateTime now = LocalDateTime.now();
        long requestId = db.insert("INSERT INTO patient_cancellation_request(patient_id, dept_id, reason, status, create_time, update_time) VALUES (?,?,?,?,?,?)",
                patientId, patient.get("deptId"), reason, "PENDING", now, now);
        Map<String, Object> initial = new LinkedHashMap<>();
        initial.put("reason", reason);
        initial.put("patientName", patient.get("patientName"));
        Long instanceId = createInstance("PATIENT_CANCEL", "PATIENT_CANCEL", requestId, scope.current().getUserId(), Db.asLong(patient.get("deptId")), initial);
        db.update("UPDATE patient_cancellation_request SET approval_instance_id=?, update_time=? WHERE id=?", instanceId, now, requestId);
        db.update("UPDATE patient_profile SET account_status='CANCEL_PENDING', update_time=? WHERE id=?", now, patientId);
        audit.log("FLOW", "CANCEL_APPLY", "PATIENT_CANCELLATION_REQUEST", requestId, "SUCCESS", "患者提交注销申请", null);
        return db.one("SELECT * FROM patient_cancellation_request WHERE id=?", requestId);
    }

    public List<Map<String, Object>> myCancellations() {
        Long patientId = scope.currentPatientId();
        return db.list("SELECT r.*, i.status AS approval_status, i.finished_at AS approval_finished_at, i.history_json " +
                "FROM patient_cancellation_request r LEFT JOIN approval_instance i ON i.id=r.approval_instance_id " +
                "WHERE r.patient_id=? AND r.deleted=0 ORDER BY r.id DESC", patientId);
    }

    public PageResult<Map<String, Object>> listCancellations(Map<String, Object> query) {
        scope.requireAdmin();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE r.deleted=0 AND r.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND r.status=?"); args.add(status); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND p.patient_name LIKE ?"); args.add(Req.like(keyword)); }
        String from = " FROM patient_cancellation_request r JOIN patient_profile p ON p.id=r.patient_id " +
                "LEFT JOIN approval_instance i ON i.id=r.approval_instance_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT r.id, r.patient_id, r.dept_id, r.reason, r.approval_instance_id, r.status, r.approved_by, r.approved_at, " +
                "r.executed_by, r.anonymized_at, r.create_time, p.patient_name, p.phone_masked, i.status AS approval_status, i.finished_at AS approval_finished_at" +
                from + where + " ORDER BY r.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    @Transactional
    public Map<String, Object> executeAnonymize(Long requestId) {
        scope.requireAdmin();
        Map<String, Object> req = db.one("SELECT * FROM patient_cancellation_request WHERE id=? AND deleted=0", requestId);
        if (req == null) throw BizException.notFound("注销申请不存在");
        if (!Db.asLong(req.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权处理其他科室注销申请");
        if (!"APPROVED".equals(req.get("status"))) throw BizException.conflict("仅审批通过且尚未匿名化的注销申请可执行匿名化");
        Long patientId = Db.asLong(req.get("patientId"));
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw BizException.notFound("患者档案不存在");
        LocalDateTime now = LocalDateTime.now();
        String anonymousName = "已注销患者_" + String.format("%04d", patientId % 10000);
        Long userId = Db.asLong(patient.get("userId"));
        db.update("UPDATE patient_profile SET patient_name=?, phone_cipher=NULL, phone_hash=NULL, phone_masked=NULL, gender=NULL, birth_ym=NULL, " +
                        "admission_no=NULL, bind_status='UNBUNDLED', account_status='ANONYMIZED', anonymized_at=?, update_time=? WHERE id=?",
                anonymousName, now, now, patientId);
        if (userId != null) {
            db.update("UPDATE sys_user SET display_name=?, phone_masked=NULL, status='CANCELLED', token_version=token_version+1, update_time=? WHERE id=?",
                    anonymousName, now, userId);
        }
        db.update("UPDATE patient_device_token SET status='REVOKED', revoked_at=?, revoke_reason='CANCEL_APPROVED', update_time=? WHERE patient_id=? AND status='ACTIVE' AND deleted=0",
                now, now, patientId);
        db.update("UPDATE followup_draft SET deleted=1, update_time=? WHERE patient_id=? AND deleted=0", now, patientId);
        db.update("UPDATE patient_cancellation_request SET status='ANONYMIZED', executed_by=?, anonymized_at=?, update_time=? WHERE id=?",
                scope.current().getUserId(), now, now, requestId);
        audit.log("FLOW", "CANCEL_ANONYMIZE", "PATIENT", patientId, "SUCCESS", "患者注销审批通过并完成不可恢复匿名化", null);
        return db.one("SELECT * FROM patient_cancellation_request WHERE id=?", requestId);
    }
}