package com.hospital.stoma;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.stoma.modules.scheduler.ScheduledTasks;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** 管理端基础数据、组织、医疗、宣教、绑定、规则、AI 配置、量表 CRUD 与定时任务覆盖测试（独立 H2 库）。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:stoma_test_crud;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class CrudIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired ScheduledTasks scheduledTasks;

    private JsonNode call(MockHttpServletRequestBuilder b) throws Exception {
        MvcResult r = mvc.perform(b).andReturn();
        JsonNode n = om.readTree(new String(r.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8));
        return n;
    }

    private JsonNode data(JsonNode res) {
        assertEquals(200, res.path("code").asInt(), "unexpected: " + res);
        return res.path("data");
    }

    private JsonNode apiPost(String url, String jwt, Object body) throws Exception {
        MockHttpServletRequestBuilder b = post(url).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + jwt);
        if (body != null) b.content(om.writeValueAsString(body));
        return call(b);
    }

    private JsonNode apiPost(String url, String jwt) throws Exception {
        return apiPost(url, jwt, null);
    }

    private JsonNode apiPut(String url, String jwt, Object body) throws Exception {
        MockHttpServletRequestBuilder b = put(url).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + jwt);
        if (body != null) b.content(om.writeValueAsString(body));
        return call(b);
    }

    private JsonNode apiGet(String url, String jwt) throws Exception {
        return call(get(url).header("Authorization", "Bearer " + jwt));
    }

    private String login() throws Exception {
        return data(apiPost("/api/auth/staff/login", null, Map.of("username", "admin", "password", "Admin@123"))).path("jwt").asText();
    }

    @Test
    void crudAndSchedulerCoverage() throws Exception {
        String admin = login();

        // ---------- 管理员：用户/角色/字典 ----------
        Map<String, Object> userBody = new LinkedHashMap<>();
        userBody.put("username", "nurse_test01"); userBody.put("password", "Nurse@123"); userBody.put("displayName", "测试护士");
        userBody.put("roleCode", "MEDICAL"); userBody.put("deptId", 1); userBody.put("phone", "13900000001");
        userBody.put("staffNo", "T001"); userBody.put("realName", "测试护士"); userBody.put("title", "护师");
        JsonNode createdUser = data(apiPost("/api/adm/users", admin, userBody));
        long uid = createdUser.path("id").asLong();
        assertTrue(uid > 0);
        // 重复账号
        assertNotEquals(200, apiPost("/api/adm/users", admin, userBody).path("code").asInt());
        data(apiPut("/api/adm/users/" + uid, admin, Map.of("displayName", "测试护士2", "realName", "测试护士2", "title", "主管护师", "staffPosition", "STOMA_THERAPIST", "roleCode", "DEPT_ADMIN", "phone", "13900000002")));
        data(apiPut("/api/adm/users/" + uid + "/status", admin, Map.of("status", "DISABLED")));
        data(apiPut("/api/adm/users/" + uid + "/status", admin, Map.of("status", "ACTIVE")));
        data(apiPut("/api/adm/users/" + uid + "/reset-password", admin, Map.of("newPassword", "Reset@1234")));
        data(apiGet("/api/adm/users?keyword=nurse&pageNum=1&pageSize=10", admin));

        data(apiPost("/api/adm/roles", admin, Map.of("roleCode", "TEST_ROLE", "roleName", "测试角色", "dataScope", "DEPT", "menuIds", List.of(1, 2))));
        JsonNode roles = data(apiGet("/api/adm/roles", admin));
        long roleId = -1;
        for (JsonNode r : roles) if ("TEST_ROLE".equals(r.path("roleCode").asText())) roleId = r.path("id").asLong();
        assertTrue(roleId > 0);
        data(apiPut("/api/adm/roles/" + roleId, admin, Map.of("roleName", "测试角色改", "menuIds", List.of(1))));

        JsonNode dict = data(apiPost("/api/adm/dicts", admin, Map.of("dictCode", "test_dict", "dictName", "测试字典", "remark", "备注",
                "items", List.of(Map.of("itemValue", "A", "itemLabel", "甲", "sortOrder", 1)))));
        long dictId = dict.path("id").asLong();
        data(apiPut("/api/adm/dicts/" + dictId, admin, Map.of("dictName", "测试字典改", "status", 1, "remark", "更新")));
        data(apiGet("/api/adm/dicts?keyword=test", admin));
        data(apiGet("/api/adm/dicts/items?dictCode=test_dict", admin));
        data(apiGet("/api/adm/dicts/items?dictTypeId=" + dictId, admin));
        JsonNode item = data(apiPost("/api/adm/dicts/items", admin, Map.of("dictCode", "test_dict", "itemValue", "B", "itemLabel", "乙", "sortOrder", 2, "extJson", Map.of("k", "v"))));
        data(apiPut("/api/adm/dicts/items/" + item.path("id").asLong(), admin, Map.of("itemLabel", "乙改", "sortOrder", 3)));

        // ---------- 组织机构 ----------
        long hid = data(apiPost("/api/org/hospitals", admin, Map.of("hospitalCode", "TEST_H", "hospitalName", "测试医院", "levelName", "三级甲等"))).path("id").asLong();
        data(apiPut("/api/org/hospitals/" + hid, admin, Map.of("hospitalName", "测试医院改", "levelName", "三级甲等", "status", 1)));
        long did = data(apiPost("/api/org/departments", admin, Map.of("hospitalId", 1, "deptCode", "TEST_D", "deptName", "测试科室", "isPilot", 1))).path("id").asLong();
        data(apiPut("/api/org/departments/" + did, admin, Map.of("deptName", "测试科室改", "isPilot", 1, "status", 1)));
        data(apiGet("/api/org/departments?hospitalId=1&keyword=测试&status=1", admin));
        JsonNode staff = data(apiPost("/api/org/staff", admin, Map.of("username", "staff_test01", "realName", "测试员工", "roleCode", "MEDICAL",
                "deptId", 1, "phone", "13900000003", "staffNo", "T002", "title", "护师")));
        long sid = staff.path("id").asLong();
        data(apiPut("/api/org/staff/" + sid, admin, Map.of("realName", "测试员工改", "title", "主管护师", "phone", "13900000004", "workStatus", 1, "deptId", 1, "displayName", "测试员工改")));
        data(apiGet("/api/org/staff?keyword=测试&staffPosition=STOMA_THERAPIST&deptId=1", admin));

        // ---------- 量表配置 CRUD ----------
        long scaleId = data(apiPost("/api/scale/scales", admin, Map.of("scaleCode", "TEST_SCALE", "scaleName", "测试量表", "description", "描述",
                "totalScoreMax", 10, "disclaimerText", "仅供参考"))).path("id").asLong();
        data(apiPut("/api/scale/scales/" + scaleId, admin, Map.of("scaleName", "测试量表改", "description", "描述2")));
        Map<String, Object> item1 = new LinkedHashMap<>();
        item1.put("itemNo", 1); item1.put("questionText", "您今天感觉如何？"); item1.put("dimensionCode", "DIM"); item1.put("dimensionName", "总体");
        item1.put("questionType", "SINGLE"); item1.put("requiredFlag", 1);
        item1.put("options", List.of(Map.of("optionText", "很好", "score", 0), Map.of("optionText", "较差", "score", 5)));
        data(apiPut("/api/scale/scales/" + scaleId + "/items", admin, Map.of("items", List.of(item1))));
        data(apiGet("/api/scale/scales/" + scaleId + "/score-rules", admin));
        data(apiPost("/api/scale/scales/" + scaleId + "/score-rules", admin, Map.of("rules", List.of(Map.of(
                "ruleScope", "TOTAL", "compareOp", "GTE", "thresholdMin", 5, "riskLevel", "HIGH", "suggestHuman", 1, "tipText", "建议联系医护", "priority", 1)))));
        data(apiPut("/api/scale/scales/" + scaleId + "/score-rules", admin, Map.of(
                "ruleScope", "TOTAL", "compareOp", "GTE", "thresholdMin", 4, "riskLevel", "HIGH", "suggestHuman", 1, "tipText", "建议联系医护", "priority", 2)));
        data(apiPost("/api/scale/scales/" + scaleId + "/confirm", admin));
        data(apiGet("/api/scale/scales?keyword=测试", admin));
        data(apiGet("/api/scale/scales/" + scaleId + "/detail", admin));

        long tplId = data(apiPost("/api/scale/templates", admin, Map.of("templateCode", "TEST_TPL", "templateName", "测试模板", "diseaseCode", "colorectal_cancer",
                "items", List.of(Map.of("timepointCode", "D1", "timepointName", "术后第1天", "offsetDays", 1, "scaleId", scaleId, "defaultMethod", "ONLINE",
                        "adjustWindowDays", 3, "maxAdjustCount", 1, "overdueGraceDays", 2))))).path("id").asLong();
        data(apiPut("/api/scale/templates/" + tplId, admin, Map.of("templateName", "测试模板改", "configStatus", "DRAFT")));
        data(apiPut("/api/scale/templates/" + tplId, admin, Map.of("templateName", "测试模板改2", "isDefault", 1)));
        data(apiPost("/api/scale/templates/" + tplId + "/confirm", admin));

        // ---------- 医护规则/工作时间 ----------
        long ruleId = data(apiPost("/api/human/rules", admin, Map.of("ruleCode", "TEST_RULE_12H", "responseLimitHours", 12, "dispatchMode", "DEPT_POOL",
                "overdueHighlight", 1, "allowTransfer", 1))).path("id").asLong();
        data(apiPut("/api/human/rules/" + ruleId, admin, Map.of("responseLimitHours", 18, "dispatchMode", "DEPT_POOL", "overdueHighlight", 1, "allowTransfer", 0)));
        data(apiPost("/api/human/rules/" + ruleId + "/confirm", admin));
        long wtId = data(apiPost("/api/human/work-times", admin, Map.of("configType", "SPECIAL", "specialDate", "2027-01-01", "workStartTime", "09:00", "workEndTime", "12:00", "remark", "元旦"))).path("id").asLong();
        data(apiPut("/api/human/work-times/" + wtId, admin, Map.of("workStartTime", "09:30", "workEndTime", "13:00", "remark", "元旦调整")));
        data(apiPost("/api/human/work-times/" + wtId + "/confirm", admin));

        // ---------- AI 知识库/提示词/急症词 ----------
        long kid = data(apiPost("/api/ai/knowledge", admin, Map.of("docTitle", "造口袋渗漏处理", "categoryCode", "CARE", "keywords", "渗漏,底盘", "content", "底盘渗漏时应检查裁剪尺寸并更换造口袋，必要时到造口门诊评估。", "publishStatus", "PUBLISHED"))).path("id").asLong();
        data(apiGet("/api/ai/knowledge/" + kid, admin));
        data(apiPut("/api/ai/knowledge/" + kid, admin, Map.of("docTitle", "造口袋渗漏处理（更新）", "content", "更新后的知识库内容，用于测试更新接口。")));
        data(apiGet("/api/ai/knowledge?keyword=渗漏&pageNum=1&pageSize=10", admin));
        long promptId = data(apiPost("/api/ai/prompts", admin, Map.of("promptCode", "TEST_PROMPT", "promptName", "测试提示词", "systemPrompt", "你是造口专科护士，请用通俗语言回答。", "modelProvider", "MOCK", "temperature", 0.2, "maxTokens", 500))).path("id").asLong();
        data(apiPut("/api/ai/prompts/" + promptId, admin, Map.of("promptName", "测试提示词改", "systemPrompt", "更新后的提示词。")));
        data(apiPost("/api/ai/prompts/" + promptId + "/confirm", admin));
        data(apiGet("/api/ai/prompts", admin));
        long kwId = data(apiPost("/api/ai/emergency-keywords", admin, Map.of("keyword", "测试急症词", "categoryCode", "EMERGENCY", "matchType", "CONTAINS", "alertMessage", "请立即就医或拨打120", "autoCreateTicket", 1))).path("id").asLong();
        data(apiPut("/api/ai/emergency-keywords/" + kwId, admin, Map.of("alertMessage", "请立即就医或拨打120！", "enabled", 1)));
        data(apiPost("/api/ai/emergency-keywords/" + kwId + "/confirm", admin));
        data(apiGet("/api/ai/emergency-keywords", admin));
        data(apiGet("/api/ai/qa-records?pageNum=1&pageSize=10", admin));

        // ---------- 宣教 ----------
        long artId = data(apiPost("/api/edu/articles", admin, Map.of("categoryCode", "DAILY_CARE", "title", "测试宣教文章", "summary", "摘要", "contentHtml", "<p>正文内容</p>"))).path("id").asLong();
        data(apiPut("/api/edu/articles/" + artId, admin, Map.of("title", "测试宣教文章改", "summary", "摘要更新")));
        data(apiPost("/api/edu/articles/" + artId + "/publish", admin, Map.of("publishStatus", "PUBLISHED")));
        data(apiPost("/api/edu/push", admin, Map.of("articleId", artId, "patientIds", List.of(1))));
        data(apiGet("/api/edu/articles/" + artId, admin));
        data(apiGet("/api/edu/articles?keyword=测试&pageNum=1&pageSize=10", admin));
        data(apiPost("/api/edu/articles/" + artId + "/publish", admin, Map.of("publishStatus", "OFFLINE")));
        data(apiPost("/api/edu/articles/" + artId + "/publish", admin, Map.of("publishStatus", "PUBLISHED")));

        // ---------- 患者档案与绑定 ----------
        Map<String, Object> pBody = new LinkedHashMap<>();
        pBody.put("patientName", "测试患者B"); pBody.put("phone", "13900001111"); pBody.put("gender", "F"); pBody.put("birthYm", "1980-05");
        pBody.put("admissionNo", "ZY002"); pBody.put("diseaseCode", "colorectal_cancer"); pBody.put("dischargeDate", "2026-12-28"); pBody.put("ownerStaffId", 2);
        JsonNode createdB = data(apiPost("/api/patients", admin, pBody));
        long pid = createdB.path("patientId").asLong();
        assertTrue(pid > 0, "created=" + createdB);
        data(apiGet("/api/patients/" + pid, admin));
        data(apiPut("/api/patients/" + pid, admin, Map.of("patientName", "测试患者B改", "phone", "13900001112", "gender", "F", "birthYm", "1980-06", "admissionNo", "ZY002", "diseaseCode", "colorectal_cancer", "dischargeDate", "2026-12-28")));
        // 绑定患者1以完成患者端确认宣教
        String code1 = data(apiPost("/api/bind/codes", admin, Map.of("patientId", 1))).path("bindCode").asText();
        String p1Jwt = data(apiPost("/api/public/patient/bind", null, Map.of("bindCode", code1, "phone", "13800000001"))).path("jwt").asText();
        assertFalse(p1Jwt.isBlank());
        // 管理端绑定码列表
        data(apiGet("/api/bind/codes?pageNum=1&pageSize=10", admin));
        // 新患者绑定
        String codeB = data(apiPost("/api/bind/codes", admin, Map.of("patientId", pid))).path("bindCode").asText();
        JsonNode boundB = data(apiPost("/api/public/patient/bind", null, Map.of("bindCode", codeB, "phone", "13900001112")));
        assertFalse(boundB.path("jwt").asText().isBlank());
        data(apiPost("/api/bind/patients/" + pid + "/unbind", admin, Map.of("reason", "测试解绑")));
        data(apiPost("/api/bind/patients/" + pid + "/rebind", admin, Map.of("staffId", 1, "reason", "测试改绑")));
        data(apiPost("/api/bind/patients/" + pid + "/reset", admin, Map.of("reason", "测试重置")));
        // 合并：校验不能合并同一患者
        assertNotEquals(200, apiPost("/api/bind/patients/merge", admin, Map.of("sourcePatientId", pid, "targetPatientId", pid)).path("code").asInt());

        // ---------- 医疗：访前评估/手术造口/出院宣教 ----------
        long preId = data(apiPost("/api/med/pre-assessments", admin, Map.of("patientId", 1, "assessDate", "2026-12-29", "selfCareLevel", "PARTIAL", "familySupport", "GOOD", "summary", "初次评估", "status", "DRAFT"))).path("id").asLong();
        data(apiPut("/api/med/pre-assessments/" + preId, admin, Map.of("status", "SUBMITTED", "summary", "复评完成")));
        data(apiGet("/api/med/pre-assessments?patientId=1&pageNum=1&pageSize=10", admin));
        long surgId = data(apiPost("/api/med/surgeries", admin, Map.of("patientId", 1, "surgeryDate", "2026-12-27", "dischargeDate", "2026-12-28",
                "stomaTypeCode", "COLOSTOMY", "stomaPosition", "右下腹", "diseaseCode", "colorectal_cancer", "surgeryName", "直肠癌根治术", "remark", "测试"))).path("id").asLong();
        data(apiPut("/api/med/surgeries/" + surgId, admin, Map.of("surgeryName", "直肠癌根治术（更新）", "remark", "恢复良好")));
        data(apiGet("/api/med/surgeries?patientId=1&pageNum=1&pageSize=10", admin));
        long eduId = data(apiPost("/api/med/discharge-edu", admin, Map.of("patientId", 1, "eduDate", "2026-12-28", "eduContent", "出院宣教：造口护理要点", "eduArticleIds", List.of(1, 2)))).path("id").asLong();
        data(apiGet("/api/med/discharge-edu?patientId=1", admin));
        data(apiGet("/api/patient/discharge-edu", p1Jwt));
        data(apiPost("/api/patient/discharge-edu/" + eduId + "/confirm", p1Jwt, null));

        // ---------- 公益活动更新与取消 ----------
        long aid = data(apiPost("/api/act/activities", admin, Map.of("title", "测试活动", "activityTime", LocalDate.now().plusDays(10) + " 09:00:00",
                "location", "门诊大厅", "quota", 30, "intro", "活动简介", "status", "DRAFT"))).path("id").asLong();
        data(apiPut("/api/act/activities/" + aid, admin, Map.of("title", "测试活动改", "quota", 40, "intro", "更新简介")));
        data(apiPost("/api/act/activities/" + aid + "/publish", admin, Map.of("status", "PUBLISHED")));
        data(apiGet("/api/act/activities/" + aid, admin));
        data(apiGet("/api/act/activities?status=PUBLISHED&keyword=测试&pageNum=1&pageSize=10", admin));
        data(apiPost("/api/act/activities/" + aid + "/cancel", admin, Map.of("reason", "测试取消活动")));

        // ---------- 流程定义更新与定时任务 ----------
        data(apiGet("/api/flow/defs", admin));
        data(apiPost("/api/auth/staff/logout", admin, null));

        // 计划生成后执行定时任务，覆盖提醒/逾期/重提/超时/清理逻辑
        data(apiPost("/api/plan/generate", login(), Map.of("patientId", 1, "force", true)));
        scheduledTasks.remindDuePlans(LocalDate.parse("2026-12-28"));
        scheduledTasks.markOverdueUnvisited(LocalDate.now().plusDays(60));
        scheduledTasks.resendUnreadMessages(LocalDateTime.now().plusDays(3));
        scheduledTasks.scanOverdueTickets(LocalDateTime.now().plusDays(3));
        scheduledTasks.cleanupExpired(LocalDateTime.now().plusDays(60));
        scheduledTasks.dailyFollowupReminders();
        scheduledTasks.markOverdueUnvisited();
        scheduledTasks.resendUnreadMessages();
        scheduledTasks.scanOverdueTickets();
        scheduledTasks.cleanupExpired();
    }
}