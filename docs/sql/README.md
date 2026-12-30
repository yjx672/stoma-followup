# 数据库 SQL 目录（49 张表）

本目录存放 MySQL 8.0 可执行的建表脚本与演示配置数据，字段与 `backend/src/main/resources/db/` 下的运行脚本保持一致（由同一份设计基线同步而来）：

- `01_schema.sql`：49 张表的建表 DDL（含主键、唯一约束、索引与逻辑删除字段）
- `02_seed_demo_config.sql`：演示基础数据（医院、科室、角色/菜单、演示账号、测试患者A、示例量表/模板/规则/审批流/知识库/宣教文章/活动等）；临床配置类数据初始为 `DRAFT` / `PENDING_CONFIRM`，需在管理端确认后生效

## 导入方式

```powershell
# 创建数据库
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS stoma_followup_dev DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"

# 导入结构与演示数据
mysql -uroot -p stoma_followup_dev < docs/sql/01_schema.sql
mysql -uroot -p stoma_followup_dev < docs/sql/02_seed_demo_config.sql
```

## 与后端运行方式的关系

- **H2 演示环境（默认推荐）**：无需手工导入，`mvn spring-boot:run "-Dspring-boot.run.profiles=h2"` 启动时自动执行 `backend/src/main/resources/db/schema-h2.sql` 与 `data-h2.sql`（内存库，每次重启重置）。
- **MySQL 环境**：`SPRING_PROFILES_ACTIVE=mysql` 且 `spring.sql.init.mode=never`，需先按上面命令导入本目录 SQL（或使用 `db/schema-mysql.sql`、`db/data-mysql.sql`）。

## 主要表分组

| 分组 | 实际表名（共 49 张） |
| --- | --- |
| 组织与权限（9） | `sys_user`、`sys_role`、`sys_user_role`、`sys_menu`、`sys_role_menu`、`sys_dict_type`、`sys_dict_item`、`sys_oper_log`、`org_hospital` |
| 组织与患者（4） | `org_department`、`org_staff_profile`、`patient_profile`、`patient_bind_code` |
| 绑定/医疗（6） | `patient_bind_log`、`patient_device_token`、`med_pre_assessment`、`med_surgery_record`、`med_discharge_edu`、`followup_template` |
| 随访与量表（12） | `followup_template_item`、`scale`、`scale_item`、`scale_option`、`scale_score_rule`、`followup_plan`、`followup_plan_adjust_log`、`sys_message`、`followup_record`、`followup_record_answer`、`followup_draft`、`edu_article` |
| 宣教、AI 与人工（9） | `edu_push_log`、`ai_knowledge_doc`、`ai_prompt_template`、`ai_emergency_keyword`、`ai_qa_record`、`work_order_rule`、`work_time_config`、`consult_ticket`、`activity` |
| 活动/满意度/报告（5） | `activity_registration`、`survey_task`、`survey_response`、`rehab_report`、`file_asset` |
| 流程与注销（4） | `approval_flow`、`approval_node`、`approval_instance`、`patient_cancellation_request` |