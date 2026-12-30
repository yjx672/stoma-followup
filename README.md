# 重医附一院胃肠外科造口术后随访系统

- 学号：249971343
- 姓名：余佳鑫
- 班级：软工7班

面向结直肠癌等造口术后患者的院外随访管理系统：覆盖**患者绑定与档案、随访计划与量表、健康宣教、AI 智能问答与急症硬拦截、人工工单、满意度调查、公益活动、康复报告与 PDF 导出、注销与匿名化**等业务闭环。系统包含管理/医护端 PC（Vue 3 + Element Plus）、患者端 H5（Vue 3 + Vant）和 Spring Boot 3 后端。

## 技术栈

- 后端：Spring Boot 3.3.5、JDK 17、Maven、Spring Security + JWT、Spring JDBC（配置驱动通用 Db） + MyBatis-Plus 依赖、OpenPDF（内嵌 SimHei 中文字体）、ZXing、H2（演示）/ MySQL 8
- 管理端 / 医护端：Vue 3 + Vite + Element Plus + Pinia + Vue Router（33 个业务页面）
- 患者端 H5：Vue 3 + Vite + Vant + Pinia（15 个页面/组件，一屏一题、大字模式、底部 TabBar）
- 数据库：共 49 张表，MySQL 8.0 / H2（MySQL 兼容模式）
- 大模型：通义千问兼容 API / Ollama / 本地 Mock（知识库检索优先，失败自动降级）

## 目录结构

```text
stoma-followup/
├── backend/                     # Spring Boot 3 后端（13 个业务模块 + 定时任务 + 集成测试）
│   ├── src/main/resources/
│   │   ├── db/                  # schema-h2/data-h2、schema-mysql/data-mysql 建表与演示数据
│   │   ├── fonts/simhei.ttf     # PDF 中文字体（内嵌）
│   │   ├── application.yml
│   │   ├── application-h2.yml   # 本地免 MySQL 演示环境
│   │   ├── application-mysql.yml
│   │   └── application-local.yml.example
│   └── src/test/java/           # 全链路 + CRUD 集成测试（MockMvc + H2）
├── frontend-admin/              # 管理端 / 医护端 PC（默认 5173）
├── frontend-patient/            # 患者端 H5（默认 5174）
├── docs/
│   ├── 骨架设计文档.md
│   ├── sql/                     # MySQL 建表与演示数据 SQL
│   ├── design_diagrams/         # 设计图归档（架构、用例、E-R、原型）
│   └── figma_export/            # 原型图导出
├── README.md
└── .gitignore
```

## 快速开始（H2 免 MySQL 演示，推荐答辩/验收）

需要 JDK 17、Maven 3.8+、Node.js 18+。三个终端分别启动：

```powershell
# 终端 1：后端（H2 内存库，自动建表并加载演示数据）
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
# 健康检查：http://localhost:8080/api/health
```

```powershell
# 终端 2：管理端 / 医护端
cd frontend-admin
npm install
npm run dev
# 浏览器打开 http://localhost:5173
```

```powershell
# 终端 3：患者端 H5
cd frontend-patient
npm install
npm run dev
# 浏览器打开 http://localhost:5174（建议 F12 手机模拟 390×844 视口）
```

> H2 为内存库，每次重启后端数据会重置为种子演示数据，便于反复演示。

### 演示账号

| 端 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理/医护端 | `admin` | `Admin@123` | 科室负责人（可审批、管理配置、管理用户） |
| 管理/医护端 | `doctor` | `Doctor@123` | 普通医护（首次登录需修改初始密码） |
| 患者端 | 绑定码登录 | 绑定码 + 手机号 | 测试患者 A：手机号 `13800000001`；绑定码由管理端「患者与绑定」生成 |

### 首次演示准备（H2 重启后）

配置类数据初始为 `PENDING_CONFIRM`，演示前用 `admin` 登录管理端逐项点击「确认生效」，或按以下顺序调用接口（也可直接运行仓库外的联调脚本）：

1. 配置确认：量表（3 个）→ 随访模板（1 个）→ 响应时效规则 / 工作时间 / 审批流（2 个）→ AI 提示词 / 急症关键词（5 个）
2. 管理端进入「患者与绑定」→ 为「测试患者A」生成绑定码
3. 患者端输入绑定码 + 手机号 `13800000001` 完成绑定，即可体验完整随访流程

## 核心业务闭环

1. **患者绑定与设备自动登录**：管理端生成 6 位一次性绑定码（含二维码）→ 患者扫码/输码并核验手机号 → 签发患者 JWT + 64 位设备令牌；支持解绑、改绑、重置、档案合并、操作留痕。
2. **随访计划**：按「病种随访模板（D0/D7/D30/D90/D180）」自动生成 5 期计划；支持医护代录、超期未访标记、窗口内免审批调整、超次数/超窗口转科室负责人审批。
3. **量表答题**：患者端一屏一题、进度条、草稿自动保存/恢复、提交后按评分规则计算总分与风险等级并给出提示；支持查看结果详情与维度分。
4. **AI 智能问答与急症拦截**：急症关键词先行硬拦截（不调用大模型，直接返回急救提示并自动建人工工单）；普通问题走知识库检索，未命中时调用大模型，超时/失败自动降级到本地模拟回复。
5. **人工工单**：患者主动咨询或 AI 急症自动建单 → 科室工单池认领 / 转派 / 回复 → 响应超时标红 → 患者端查看回复。
6. **健康宣教**：管理端文章 CRUD、发布/下线、按患者推送；患者端查看已发布文章并回写已读状态。
7. **满意度调查**：管理端推送 → 患者端匿名填写（5 题量表 + 建议）→ 管理端汇总分布与建议列表，结果不关联患者身份。
8. **公益活动**：创建/发布/取消活动 → 患者端查看名额并报名/取消 → 重复报名拦截、并发名额控制、管理端查看脱敏报名名单。
9. **康复报告**：按统计周期汇总按时完成率、各时点得分趋势并生成快照；支持管理端/患者端详情查看与水印 PDF 导出（内嵌 SimHei 中文字体）。
10. **注销与匿名化**：患者提交注销申请 → 科室负责人审批 → 负责人执行匿名化（姓名脱敏、设备令牌失效、原设备自动登录返回 40101），全流程留痕。
11. **系统管理**：用户/角色/菜单/字典、医院/科室/医护档案、操作日志、绑定日志、流程定义、AI 配置管理、站内消息与定时任务。

## MySQL 8 部署方式

1. 创建数据库 `stoma_followup_dev`（或自定义并通过环境变量指定）。
2. 导入 `docs/sql/01_schema.sql` 与 `docs/sql/02_seed_demo_config.sql`（或让后端读取 `db/schema-mysql.sql`、`db/data-mysql.sql`）。
3. 配置环境变量（或复制 `backend/src/main/resources/application-local.yml.example` 为 `application-local.yml`）：

```powershell
$env:SPRING_PROFILES_ACTIVE = "mysql"
$env:MYSQL_HOST = "localhost"; $env:MYSQL_PORT = "3306"; $env:MYSQL_DB = "stoma_followup_dev"
$env:MYSQL_USER = "root"; $env:MYSQL_PASSWORD = "your-password"
cd backend; mvn spring-boot:run
```

### 大模型配置（可选）

默认 `AI_PROVIDER=mock`，不配置密钥也能演示完整问答与急症拦截流程。接入真实模型时设置：

```powershell
$env:AI_PROVIDER = "qwen"        # 或 ollama
$env:QWEN_API_KEY = "sk-..."      # 通义千问兼容模式密钥
$env:QWEN_MODEL = "qwen-plus"     # 可选
```

其他可配置项见 `application.yml`：`JWT_SECRET`、`PHONE_SALT`、`PHONE_AES_KEY`、`STOMA_FILE_ROOT`、`PUBLIC_BASE_URL`、`OLLAMA_BASE_URL`、`OLLAMA_MODEL` 等。密钥仅通过环境变量或本地 `application-local.yml` 提供，不提交 Git。

## 测试与质量

```powershell
cd backend
mvn test
# JaCoCo 报告：target/site/jacoco/index.html
```

当前测试（3 个测试类、8 个用例，MockMvc + H2）：

- `ApiFlowIntegrationTest`：管理员登录与全配置确认 → 计划生成 → 绑定码/扫码绑定 → 草稿/提交/结果详情 → 医护代录 → 计划调整与越限审批 → AI 普通问答/急症拦截/人工工单认领回复 → 满意度推送与匿名提交 → 公益活动发布报名取消 → 宣教/消息/文件上传鉴权下载 → 康复报告与 PDF 导出 → 注销审批与匿名化。
- `CrudIntegrationTest`：管理端用户/角色/字典、医院/科室/医护档案、量表/模板/评分规则、医护规则/工作时间、AI 知识库/提示词/急症词、宣教、患者档案与绑定、访前评估/手术记录/出院宣教、活动更新取消、定时任务方法。
- `StomaFollowupApplicationTests`：H2 上下文启动校验。

最近一次执行结果：**8 个测试全部通过，行覆盖率 83.8%、分支覆盖率 46.6%**（JaCoCo，统计范围含 DTO/实体等）。

前端构建验证：

```powershell
cd frontend-admin; npm run build
cd frontend-patient; npm run build
```

## 文档与设计图

- 需求规格说明书、系统设计说明书、`docs/骨架设计文档.md`
- 系统架构图：`docs/design_diagrams/sys_fig2_1_arch.png`
- 功能层次结构图：`docs/design_diagrams/sys_fig3_1_func_tree.png`
- E-R 图：`docs/design_diagrams/sys_fig6_1_er.png`
- 业务流程图 / 分角色用例图：`docs/design_diagrams/srs_fig2_1_swimlane.png`、`srs_fig3_1_usecase_patient.png`、`srs_fig3_2_usecase_staff.png`
- 原型图：`docs/figma_export/`（登录、医护工作台、患者首页/随访计划、量表/AI 咨询等）
- 数据库脚本说明：`docs/sql/README.md`

## 免责声明

本系统量表结果、AI 回答与康复报告仅用于术后健康管理参考，不构成医学诊断或治疗意见；如出现剧痛、大出血、晕厥、造口颜色异常等情况，请立即线下就医或拨打 120。

## 其他说明

- `node_modules/`、`dist/`、`target/`、`.env*`、`application-local.yml`、`backend/data/` 不提交 Git。
- 仓库用途：软件综合实训项目（需求文档、原型、前后端代码、测试与交付文档）。