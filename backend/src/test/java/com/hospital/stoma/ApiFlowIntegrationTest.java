package com.hospital.stoma;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 全链路集成测试（H2 内存库 + MockMvc）：
 * 登录与配置确认 -> 计划生成 -> 患者绑定 -> 量表答题/草稿/结果 -> 医护代录 -> 计划调整与审批
 * -> AI 问答/急症拦截/人工工单 -> 满意度 -> 公益活动 -> 宣教/消息/文件 -> 康复报告与 PDF -> 注销匿名化。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    private static String adminJwt;
    private static String doctorJwt;
    private static String patientJwt;
    private static String patientDevice;
    private static Long submittedRecordId;
    private static Long adjustPlanId;
    private static Long manualTicketId;

    private JsonNode call(MockHttpServletRequestBuilder builder) throws Exception {
        MvcResult r = mvc.perform(builder).andReturn();
        String body = new String(r.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(body.isBlank(), "empty response body");
        return om.readTree(body);
    }

    private JsonNode apiPost(String url, String jwt, Object body) throws Exception {
        MockHttpServletRequestBuilder b = post(url).contentType(MediaType.APPLICATION_JSON);
        if (jwt != null) b.header("Authorization", "Bearer " + jwt);
        if (body != null) b.content(om.writeValueAsString(body));
        return call(b);
    }

    private JsonNode apiPut(String url, String jwt, Object body) throws Exception {
        MockHttpServletRequestBuilder b = put(url).contentType(MediaType.APPLICATION_JSON);
        if (jwt != null) b.header("Authorization", "Bearer " + jwt);
        if (body != null) b.content(om.writeValueAsString(body));
        return call(b);
    }

    private JsonNode apiGet(String url, String jwt) throws Exception {
        MockHttpServletRequestBuilder b = get(url);
        if (jwt != null) b.header("Authorization", "Bearer " + jwt);
        return call(b);
    }

    private JsonNode okData(JsonNode res) {
        assertEquals(200, res.path("code").asInt(), "expected success but got: " + res);
        return res.path("data");
    }

    private List<Map<String, Object>> answers(JsonNode detail, boolean maxScore) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (JsonNode item : detail.path("items")) {
            Map<String, Object> a = new LinkedHashMap<>();
            a.put("itemId", item.path("id").asLong());
            JsonNode opts = item.path("options");
            if (opts.isArray() && opts.size() > 0) {
                JsonNode chosen = opts.get(0);
                if (maxScore) {
                    double best = Double.NEGATIVE_INFINITY;
                    for (JsonNode o : opts) {
                        double s = o.path("score").asDouble();
                        if (s > best) { best = s; chosen = o; }
                    }
                }
                a.put("optionId", chosen.path("id").asLong());
                a.put("textAnswer", null);
            } else {
                a.put("optionId", null);
                a.put("textAnswer", "按医嘱坚持护理，整体情况稳定");
            }
            list.add(a);
        }
        return list;
    }

    @Test
    @Order(1)
    void stage1_authAndConfigConfirm() throws Exception {
        // 错误密码
        JsonNode bad = apiPost("/api/auth/staff/login", null, Map.of("username", "admin", "password", "wrong"));
        assertNotEquals(200, bad.path("code").asInt());

        adminJwt = okData(apiPost("/api/auth/staff/login", null, Map.of("username", "admin", "password", "Admin@123"))).path("jwt").asText();
        assertFalse(adminJwt.isBlank());

        // 医生首次登录需强制改密
        JsonNode docLogin = okData(apiPost("/api/auth/staff/login", null, Map.of("username", "doctor", "password", "Doctor@123")));
        assertTrue(docLogin.path("mustChangePassword").asBoolean() || docLogin.path("pwdMustChange").asInt() == 1);
        doctorJwt = docLogin.path("jwt").asText();

        // 未登录访问受保护接口
        mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());

        for (int id = 1; id <= 3; id++) okData(apiPost("/api/scale/scales/" + id + "/confirm", adminJwt, null));
        for (JsonNode t : okData(apiGet("/api/scale/templates", adminJwt))) {
            okData(apiPost("/api/scale/templates/" + t.path("id").asLong() + "/confirm", adminJwt, null));
        }
        confirmList("/api/human/rules");
        confirmList("/api/human/work-times");
        confirmList("/api/flow/defs");
        confirmList("/api/ai/prompts");
        confirmList("/api/ai/emergency-keywords");

        // 普通医护不可访问科室负责人专属的用户管理
        mvc.perform(get("/api/adm/users").header("Authorization", "Bearer " + doctorJwt)).andExpect(status().isForbidden());
    }

    private void confirmList(String path) throws Exception {
        JsonNode data = okData(apiGet(path, adminJwt));
        JsonNode arr = data.isArray() ? data : data.path("records");
        for (JsonNode x : arr) {
            okData(apiPost(path + "/" + x.path("id").asLong() + "/confirm", adminJwt, null));
        }
    }

    @Test
    @Order(2)
    void stage2_planBindAndQuestionnaire() throws Exception {
        assertNotNull(adminJwt);
        JsonNode patients = okData(apiGet("/api/patients", adminJwt)).path("records");
        assertEquals("测试患者A", patients.get(0).path("patientName").asText());
        if ("BOUND".equals(patients.get(0).path("bindStatus").asText())) {
            apiPost("/api/bind/patients/1/unbind", adminJwt, Map.of("reason", "test reset"));
        }
        JsonNode plans = okData(apiPost("/api/plan/generate", adminJwt, Map.of("patientId", 1, "force", true)));
        assertEquals(5, plans.size());

        String bindCode = okData(apiPost("/api/bind/codes", adminJwt, Map.of("patientId", 1))).path("bindCode").asText();
        assertFalse(bindCode.isBlank());
        JsonNode bound = okData(apiPost("/api/public/patient/bind", null, Map.of("bindCode", bindCode, "phone", "13800000001")));
        patientJwt = bound.path("jwt").asText();
        patientDevice = bound.path("patientDeviceToken").asText();
        assertEquals(64, patientDevice.length());

        // 绑定错误验证码
        assertNotEquals(200, apiPost("/api/public/patient/bind", null, Map.of("bindCode", "000000", "phone", "13800000001")).path("code").asInt());

        assertEquals("测试患者A", okData(apiGet("/api/patient/me/profile", patientJwt)).path("patientName").asText());
        // 患者令牌访问管理端接口被拒绝
        mvc.perform(get("/api/patients").header("Authorization", "Bearer " + patientJwt)).andExpect(status().isForbidden());

        JsonNode myPlans = okData(apiGet("/api/patient/plans", patientJwt));
        assertEquals(5, myPlans.size());
        JsonNode target = null;
        for (JsonNode p : myPlans) if (p.path("canSubmit").asBoolean()) { target = p; break; }
        assertNotNull(target);

        JsonNode detail = okData(apiGet("/api/scale/scales/" + target.path("scaleId").asLong() + "/detail", patientJwt));
        List<Map<String, Object>> ans = answers(detail, false);
        assertFalse(ans.isEmpty());

        Map<String, Object> draftBody = Map.of("answers", ans.subList(0, Math.min(1, ans.size())), "currentItemNo", 1);
        okData(apiPut("/api/patient/follow/plans/" + target.path("id").asLong() + "/draft", patientJwt, draftBody));
        JsonNode draft = okData(apiGet("/api/patient/follow/plans/" + target.path("id").asLong() + "/draft", patientJwt));
        assertTrue(draft.path("hasDraft").asBoolean());

        JsonNode submit = okData(apiPost("/api/patient/follow/plans/" + target.path("id").asLong() + "/submit", patientJwt, Map.of("answers", ans)));
        submittedRecordId = submit.path("recordId").asLong();
        assertTrue(submittedRecordId > 0);
        JsonNode rec = okData(apiGet("/api/patient/follow/records/" + submittedRecordId, patientJwt));
        assertEquals(ans.size(), rec.path("answers").size());

        // 已提交计划重复提交应被拒绝
        assertNotEquals(200, apiPost("/api/patient/follow/plans/" + target.path("id").asLong() + "/submit", patientJwt, Map.of("answers", ans)).path("code").asInt());

        // 医护代录另一条待随访计划
        JsonNode adminPlans = okData(apiGet("/api/plan/plans", adminJwt)).path("records");
        JsonNode proxy = null;
        for (JsonNode p : adminPlans) if (p.path("patientId").asInt() == 1 && "PENDING".equals(p.path("planStatus").asText())) { proxy = p; break; }
        assertNotNull(proxy);
        JsonNode sd = okData(apiGet("/api/scale/scales/" + proxy.path("scaleId").asLong() + "/detail", adminJwt));
        Map<String, Object> proxyBody = new LinkedHashMap<>();
        proxyBody.put("planId", proxy.path("id").asLong());
        proxyBody.put("answers", answers(sd, false));
        proxyBody.put("remark", "患者电话口述代录");
        long proxyRecord = okData(apiPost("/api/follow/records/proxy-submit", adminJwt, proxyBody)).path("recordId").asLong();
        assertEquals(ans.size(), okData(apiGet("/api/follow/records/" + proxyRecord, adminJwt)).path("answers").size());
    }

    @Test
    @Order(3)
    void stage3_planAdjustAndApproval() throws Exception {
        JsonNode rows = okData(apiGet("/api/plan/plans", adminJwt)).path("records");
        JsonNode latest = null;
        for (JsonNode p : rows) {
            if (p.path("patientId").asInt() == 1 && "PENDING".equals(p.path("planStatus").asText())) {
                if (latest == null || p.path("planDate").asText().compareTo(latest.path("planDate").asText()) > 0) latest = p;
            }
        }
        assertNotNull(latest);
        adjustPlanId = latest.path("id").asLong();
        LocalDate old = LocalDate.parse(latest.path("planDate").asText().substring(0, 10));

        okData(apiPost("/api/plan/plans/" + adjustPlanId + "/adjust", adminJwt, Map.of("planDate", old.plusDays(1).toString(), "reason", "临时外出")));
        okData(apiPost("/api/plan/plans/" + adjustPlanId + "/adjust", adminJwt, Map.of("planDate", old.plusDays(2).toString(), "reason", "复查时间调整")));

        JsonNode over = apiPost("/api/plan/plans/" + adjustPlanId + "/adjust", adminJwt, Map.of("planDate", old.plusDays(15).toString(), "reason", "需延后较长时间"));
        assertEquals(42206, over.path("code").asInt());

        JsonNode todos = okData(apiGet("/api/flow/instances/todos", adminJwt));
        JsonNode todo = null;
        for (JsonNode t : todos) {
            if ("PLAN_ADJUST".equals(t.path("bizType").asText()) && t.path("bizId").asLong() == adjustPlanId) todo = t;
        }
        assertNotNull(todo);
        okData(apiPost("/api/flow/instances/" + todo.path("id").asLong() + "/action", adminJwt, Map.of("action", "APPROVE", "comment", "同意")));

        JsonNode after = okData(apiGet("/api/plan/plans", adminJwt)).path("records");
        for (JsonNode p : after) {
            if (p.path("id").asLong() == adjustPlanId) {
                assertEquals(old.plusDays(15).toString(), p.path("planDate").asText().substring(0, 10));
                assertEquals("PENDING", p.path("planStatus").asText());
            }
        }
        assertTrue(okData(apiGet("/api/plan/plans/" + adjustPlanId + "/adjust-logs", adminJwt)).size() >= 2);
    }

    @Test
    @Order(4)
    void stage4_aiTicketsSurveyActivities() throws Exception {
        JsonNode normal = okData(apiPost("/api/patient/ai/ask", patientJwt, Map.of("questionText", "造口周围皮肤红肿怎么办", "sessionKey", "test")));
        assertFalse(normal.path("hitEmergency").asBoolean());
        assertEquals("KB", normal.path("sourceType").asText());

        JsonNode emg = okData(apiPost("/api/patient/ai/ask", patientJwt, Map.of("questionText", "我现在大出血而且头晕", "sessionKey", "test")));
        assertTrue(emg.path("hitEmergency").asBoolean());
        assertTrue(emg.path("ticketId").asLong() > 0);
        assertTrue(emg.path("answerText").asText().contains("120"));

        JsonNode hist = okData(apiGet("/api/patient/ai/history?limit=10", patientJwt));
        assertTrue(hist.size() >= 2);

        manualTicketId = okData(apiPost("/api/patient/tickets", patientJwt, Map.of("questionText", "底盘最近总是渗漏", "sourceType", "PATIENT_ACTIVE"))).path("id").asLong();
        JsonNode pool = okData(apiGet("/api/human/tickets", adminJwt)).path("records");
        assertTrue(pool.size() >= 2);
        okData(apiGet("/api/human/tickets/" + manualTicketId, adminJwt));
        okData(apiPost("/api/human/tickets/" + manualTicketId + "/claim", adminJwt, Map.of()));
        okData(apiPost("/api/human/tickets/" + manualTicketId + "/reply", adminJwt, Map.of("replyText", "建议携带造口袋到造口门诊评估更换。")));
        JsonNode myTickets = okData(apiGet("/api/patient/tickets", patientJwt));
        boolean replied = false;
        for (JsonNode t : myTickets) if (t.path("id").asLong() == manualTicketId) replied = "REPLIED".equals(t.path("status").asText());
        assertTrue(replied);

        // 满意度
        assertEquals(1, okData(apiPost("/api/survey/push", adminJwt, Map.of("patientId", 1))).path("pushedCount").asInt());
        JsonNode pending = okData(apiGet("/api/patient/survey/pending", patientJwt));
        assertEquals(1, pending.size());
        Map<String, Object> survey = new LinkedHashMap<>();
        survey.put("taskId", pending.get(0).path("id").asLong());
        survey.put("q1Option", "A"); survey.put("q2Option", "A"); survey.put("q3Option", "B"); survey.put("q4Option", "A"); survey.put("q5Option", "A");
        survey.put("suggestion", "希望增加线上复诊预约");
        assertTrue(okData(apiPost("/api/patient/survey/submit", patientJwt, survey)).path("anonymous").asBoolean());
        JsonNode summary = okData(apiGet("/api/survey/summary", adminJwt));
        assertTrue(summary.path("total").asInt() >= 1);
        assertEquals(1, summary.path("suggestionCount").asInt());

        // 公益活动
        Map<String, Object> actBody = new LinkedHashMap<>();
        actBody.put("title", "造口护理病友交流会（测试）");
        actBody.put("activityTime", LocalDate.now().plusDays(5) + " 09:00:00");
        actBody.put("location", "门诊大厅健康宣教室");
        actBody.put("quota", 20);
        actBody.put("intro", "造口治疗师现场讲解");
        actBody.put("status", "DRAFT");
        long aid = okData(apiPost("/api/act/activities", adminJwt, actBody)).path("id").asLong();
        okData(apiPost("/api/act/activities/" + aid + "/publish", adminJwt, Map.of("status", "PUBLISHED")));
        JsonNode acts = okData(apiGet("/api/patient/activities", patientJwt));
        boolean visible = false;
        for (JsonNode a : acts) if (a.path("id").asLong() == aid && a.path("canRegister").asBoolean()) visible = true;
        assertTrue(visible);
        okData(apiPost("/api/patient/activities/" + aid + "/register", patientJwt, Map.of("applicantName", "测试患者A", "phone", "13800000001")));
        assertNotEquals(200, apiPost("/api/patient/activities/" + aid + "/register", patientJwt, Map.of("applicantName", "测试患者A", "phone", "13800000001")).path("code").asInt());
        JsonNode regs = okData(apiGet("/api/act/activities/" + aid + "/registrations", adminJwt));
        assertEquals(1, regs.size());
        assertEquals("138****0001", regs.get(0).path("phoneMasked").asText());
        okData(apiPost("/api/patient/activities/" + aid + "/cancel", patientJwt, Map.of()));
    }

    @Test
    @Order(5)
    void stage5_eduMessagesFilesReportsPdf() throws Exception {
        JsonNode arts = okData(apiGet("/api/patient/edu/articles", patientJwt));
        assertTrue(arts.size() >= 1);
        long artId = arts.get(0).path("id").asLong();
        JsonNode artDetail = okData(apiGet("/api/patient/edu/articles/" + artId, patientJwt));
        assertFalse(artDetail.path("contentHtml").asText().isBlank());

        JsonNode msgs = okData(apiGet("/api/messages?pageNum=1&pageSize=50", patientJwt));
        assertTrue(msgs.path("total").asInt() >= 1);
        if (msgs.path("records").size() > 0) {
            long mid = msgs.path("records").get(0).path("id").asLong();
            assertEquals(1, okData(apiPut("/api/messages/" + mid + "/read", patientJwt, null)).path("isRead").asInt());
        }

        // 文件上传与鉴权下载
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4});
        MvcResult upRes = mvc.perform(multipart("/api/files/upload").file(file).param("bizType", "CONSULT")
                .header("Authorization", "Bearer " + patientJwt)).andReturn();
        JsonNode up = om.readTree(new String(upRes.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8));
        long fid = okData(up).path("id").asLong();
        MvcResult dl = mvc.perform(get("/api/files/" + fid + "/download").header("Authorization", "Bearer " + patientJwt)).andExpect(status().isOk()).andReturn();
        assertEquals(12, dl.getResponse().getContentAsByteArray().length);
        mvc.perform(get("/api/files/" + fid + "/download")).andExpect(status().isUnauthorized());

        // 康复报告 + PDF
        JsonNode report = okData(apiPost("/api/report/patients/1/generate", adminJwt, Map.of()));
        long rid = report.path("id").asLong();
        assertTrue(rid > 0);
        assertTrue(report.path("trend").size() >= 1);
        assertFalse(okData(apiGet("/api/report/" + rid, adminJwt)).path("reportNo").asText().isBlank());
        assertTrue(okData(apiGet("/api/report/patients/1", adminJwt)).size() >= 1);
        assertTrue(okData(apiGet("/api/patient/reports", patientJwt)).size() >= 1);
        okData(apiGet("/api/patient/reports/" + rid, patientJwt));

        MvcResult pdfAdmin = mvc.perform(get("/api/report/" + rid + "/export-pdf").header("Authorization", "Bearer " + adminJwt)).andExpect(status().isOk()).andReturn();
        byte[] bytes = pdfAdmin.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 20000, "pdf too small: " + bytes.length);
        assertEquals("%PDF", new String(bytes, 0, 4));
        MvcResult pdfPatient = mvc.perform(get("/api/report/" + rid + "/export-pdf").header("Authorization", "Bearer " + patientJwt)).andExpect(status().isOk()).andReturn();
        assertTrue(pdfPatient.getResponse().getContentAsByteArray().length > 20000);
        JsonNode stats = okData(apiGet("/api/report/dept/stats", adminJwt));
        assertTrue(stats.path("totalPatients").asInt() >= 1);
    }

    @Test
    @Order(6)
    void stage6_adminListsAndCancellationAnonymize() throws Exception {
        for (String path : List.of("/api/adm/roles", "/api/adm/menus/tree", "/api/adm/dicts", "/api/adm/oper-logs",
                "/api/org/hospitals", "/api/org/departments", "/api/org/staff", "/api/bind/logs", "/api/flow/defs",
                "/api/follow/todos", "/api/follow/records", "/api/flow/cancellations", "/api/act/activities")) {
            assertEquals(200, apiGet(path, adminJwt).path("code").asInt(), "failed list api: " + path);
        }

        okData(apiPost("/api/patient/cancellation-requests", patientJwt, Map.of("reason", "测试注销")));
        JsonNode todos = okData(apiGet("/api/flow/instances/todos", adminJwt));
        JsonNode cancelTodo = null;
        for (JsonNode t : todos) if (t.path("bizType").asText().startsWith("PATIENT_CANCEL")) cancelTodo = t;
        assertNotNull(cancelTodo);
        okData(apiPost("/api/flow/instances/" + cancelTodo.path("id").asLong() + "/action", adminJwt, Map.of("action", "APPROVE", "comment", "同意")));

        JsonNode cancels = okData(apiGet("/api/flow/cancellations", adminJwt)).path("records");
        long cancelId = -1;
        for (JsonNode c : cancels) if (c.path("patientId").asInt() == 1) { cancelId = c.path("id").asLong(); assertEquals("APPROVED", c.path("status").asText()); }
        assertTrue(cancelId > 0);
        okData(apiPost("/api/flow/cancellations/" + cancelId + "/execute-anonymize", adminJwt, Map.of()));

        // 通过请求头携带设备令牌验证失效
        JsonNode res = call(post("/api/public/patient/auto-login").header("X-Patient-Token", patientDevice));
        assertEquals(40101, res.path("code").asInt());

        JsonNode after = okData(apiGet("/api/flow/cancellations", adminJwt)).path("records");
        for (JsonNode c : after) if (c.path("id").asLong() == cancelId) assertEquals("ANONYMIZED", c.path("status").asText());
    }
}