# 重医附一院肠外科造口术术后随访系统

- 学号：249971343
- 姓名：余佳鑫
- 班级：软工7班

## 技术栈
- 后端：Spring Boot 3 + JDK 17 + Maven
- 前端：Vue 3 + Element Plus（管理端/医护端）、Vue 3 + Vant（患者 H5）
- 数据库：MySQL 8.0
- 大模型：通义千问 API

## 目录结构

```text
stoma-followup/
├── backend/                 # Spring Boot 3 后端骨架
├── frontend-admin/          # 管理端 / 医护端 PC（Vue 3 + Element Plus）
├── frontend-patient/        # 患者端 H5（Vue 3 + Vant）
├── docs/
│   ├── figma_export/        # 原型图
│   ├── design_diagrams/     # 设计图归档
│   └── sql/                 # 后续放 49 张表的 DDL 与演示数据 SQL
├── README.md
└── .gitignore
```

## 本地启动

### 后端

```powershell
cd backend
mvn spring-boot:run
# 健康检查：http://localhost:8080/api/health
```

### 管理端 / 医护端

```powershell
cd frontend-admin
npm install
npm run dev
# http://localhost:5173
```

### 患者端 H5

```powershell
cd frontend-patient
npm install
npm run dev
# http://localhost:5174
```

## 说明

本仓库用于软件综合实训项目：需求文档、原型、代码与实验报告。
原型图和设计文档放在 `docs/` 下；`node_modules/`、`dist/`、`target/`、`.env` 与 `application-local.yml` 不提交 Git。