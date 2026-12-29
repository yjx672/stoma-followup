# -*- coding: utf-8 -*-
"""总体架构图 v4：无白底卡片、扁平色带 + 分栏分隔 + 居中排版，压缩留白。"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from drawlib import *

W = 1200
PAD = 16
LABEL_W = 154
ROW_GAP = 16
HEADER_H = 68
BOTTOM = 12

STYLE = {
    "L1": dict(bg="#D3E8F6", border="#B4D6EC", accent="#1D74AB", div="#9CC6E2"),
    "L2": dict(bg="#D6E2F7", border="#B7CBED", accent="#2F54A3", div="#9FB6E2"),
    "L3": dict(bg="#D4EEDD", border="#B1DDC1", accent="#227648", div="#98D0AC"),
    "L4": dict(bg="#F8E6C5", border="#E7CD9C", accent="#986812", div="#DFC187"),
    "L5": dict(bg="#F4D8E8", border="#E4BAD2", accent="#8D3B68", div="#D9A8C2"),
}
CROSS_STYLE = dict(bg="#E3D8FA", border="#C4B0EF", accent="#5432AE", div="#B5A0E3")

layers = [
    ("表现层", "Presentation Layer", "L1", 70, [
        ("患者端手机 H5",
         "Vue 3 + Vite + Vant · 微信内置浏览器 · 360×640+\n字号≥16px · 按钮≥44px · 一屏一题 · 1.3× 放大"),
        ("医护端 / 管理端 PC Web",
         "Vue 3 + Vite + Element Plus · Chrome / Edge · ≥1360×768\n左菜单 + 顶栏 + 工作台 · 表单暂存 · 二次确认"),
    ], [1, 1]),
    ("网关与接入控制层", "Gateway & Access", "L2", 64, [
        ("Nginx 反向代理",
         "HTTPS 卸载 · 静态托管\n/api 反向代理"),
        ("Spring Security 6 · JWT 过滤链",
         "白名单放行 · 30 分钟令牌 · X-New-Token 续期\n认证过滤 · 登录限流与锁定"),
        ("数据范围隔离",
         "PATIENT / MEDICAL / DEPT_ADMIN\n三级隔离 · 越权 403 记审计"),
    ], [0.76, 1.52, 1.32]),
    ("业务逻辑层", "Business Logic", "L3", 90, [
        ("13 个核心业务模块",
         "ADM 账号权限 · ORG 机构人员 · BIND 绑定管理 · MED 医疗评估\n"
         "SCALE 随访量表 · PLAN 随访计划 · FOLLOW 随访执行 · EDU 健康宣教\n"
         "AI 智能问答 · HUMAN 人工咨询 · ACT 公益活动 · SURVEY 满意度 · REPORT 康复报告"),
        ("通用审批流 FLOW",
         "计划调整超限转审批\n注销申请审批 · 节点可配置"),
        ("定时任务 Scheduler",
         "到期提醒 · 24h 未读重提\n工单超时标红 · 草稿清理"),
    ], [2.5, 0.86, 0.86]),
    ("数据访问与集成层", "Data Access & Integration", "L4", 70, [
        ("MyBatis-Plus 3.5",
         "自增 ID · @TableLogic 逻辑删除\n统一分页 · 参数化查询"),
        ("AI 适配器 AiProvider",
         "急症词前置拦截 → 院内知识库检索\n→ qwen-plus / Ollama / Mock 降级"),
        ("PDF 与二维码",
         "OpenPDF 水印康复报告\nZXing 绑定二维码"),
        ("受控文件服务",
         "按 patientId 分目录\n图片 / 语音附件鉴权读取"),
    ], [1.03, 1.15, 0.9, 0.98]),
    ("基础设施与数据层", "Infrastructure & Data", "L5", 70, [
        ("MySQL 8.0",
         "InnoDB · utf8mb4_0900_ai_ci\n49 张表 · 逻辑外键 · 每日备份"),
        ("服务器本地磁盘",
         "宣教图 / 患者图音 / 水印 PDF\n02:00 全量备份（保留 7 天）"),
        ("通义千问 qwen-plus API",
         "HTTPS 调用 · API Key 走环境变量\n预留 Ollama 本地替换"),
    ], [1, 1, 1]),
]
CROSS_GAP = 12
CROSS_H = 76
cross = [
    ("安全与合规防线", "BCrypt 哈希 · 连错 5 次锁定 15 分钟\n手机号中间 4 位脱敏"),
    ("全配置化治理", "config_status 三态管理\nDRAFT / PENDING_CONFIRM / CONFIRMED"),
    ("医疗口径安全", "全端免责声明 · 急症不调模型\n报告不下诊断结论"),
    ("可观测与审计", "关键操作留痕 ≥1 年\nApifox 接口文档基线"),
]

rows_h = sum(l[3] for l in layers) + ROW_GAP * (len(layers) - 1)
H = HEADER_H + rows_h + CROSS_GAP + CROSS_H + BOTTOM


def draw_band(ax, y, h, label_top, name, en, st, items, weights):
    box(ax, PAD, y, W - 2 * PAD, h, st["bg"], st["border"], 9, lw=0.9, z=1)
    # 左侧实色标签块
    lx = PAD + 5
    ly = y + 4
    lh = h - 8
    box(ax, lx, ly, LABEL_W - 4, lh, st["accent"], st["accent"], 6, lw=0, z=3)
    text(ax, label_top, lx + 10, ly + 9, 8.0, True, "#FFFFFF", va="top", zorder=6)
    text(ax, name, lx + 10, ly + 22, 14.6, True, "#FFFFFF", va="top", zorder=6)
    text(ax, en, lx + 10, ly + lh - 9, 7.9, False, "#FFFFFF", va="center", zorder=6)

    content_x = PAD + LABEL_W + 8
    content_w = W - PAD - content_x - 2
    unit = content_w / sum(weights)
    x = content_x
    for i, ((title, desc), wt) in enumerate(zip(items, weights)):
        cw = unit * wt
        cx = x + cw / 2
        lines = desc.split("\n")
        n = len(lines)
        desc_size = 12.0
        lh_px = desc_size * 1.38
        total_h = 17 + 4 + n * lh_px
        top = y + (h - total_h) / 2
        text(ax, title, cx, top, 14.3, True, st["accent"], ha="center", va="top", zorder=6)
        text(ax, desc, cx, top + 21, desc_size, False, "#303C51", ha="center", va="top",
             lh=1.38, zorder=6)
        if i > 0:
            line(ax, x, y + 12, x, y + h - 12, st["div"], lw=0.9, z=2)
        x += cw


fig, ax = canvas(W, H, bg="#FFFFFF")
text(ax, "患者术后随访管理系统总体架构模型", W / 2, 25, 22, True, "#1B2840", ha="center")
text(ax, "前后端分离 · 多端统一服务 · 模块化单体 ｜ 五层逻辑架构 + 横切支撑",
     W / 2, 50, 10.7, False, "#63708A", ha="center")
for i, col in enumerate(["#1D74AB", "#2F54A3", "#227648", "#986812", "#8D3B68"]):
    box(ax, W / 2 - 58 + i * 23.2, 60, 19, 2.4, col, col, 1.2, z=2)

y = HEADER_H
for i, (name, en, key, h, items, weights) in enumerate(layers):
    draw_band(ax, y, h, f"LAYER {i + 1}", name, en, STYLE[key], items, weights)
    if i < len(layers) - 1:
        cx = W / 2
        arrow(ax, cx, y + h + 2, cx, y + h + ROW_GAP - 2, color="#72809A", lw=1.1, head=7)
    y += h + ROW_GAP

cy = y - ROW_GAP + CROSS_GAP
st = CROSS_STYLE
# 横切支撑：与五层同构的色带
box(ax, PAD, cy, W - 2 * PAD, CROSS_H, st["bg"], st["border"], 9, lw=0.9, z=1)
lx = PAD + 5; ly = cy + 4; lh = CROSS_H - 8
box(ax, lx, ly, LABEL_W - 4, lh, st["accent"], st["accent"], 6, lw=0, z=3)
text(ax, "CROSS-CUTTING", lx + 10, ly + 9, 7.8, True, "#FFFFFF", va="top", zorder=6)
text(ax, "横切支撑体系", lx + 10, ly + 21, 13.4, True, "#FFFFFF", va="top", zorder=6)
text(ax, "贯穿五层", lx + 10, ly + lh - 9, 8.6, False, "#FFFFFF", va="center", zorder=6)

content_x = PAD + LABEL_W + 8
content_w = W - PAD - content_x - 2
cw = content_w / 4
for i, (title, desc) in enumerate(cross):
    cx = content_x + i * cw + cw / 2
    total_h = 15 + 4 + 2 * (9.9 * 1.38)
    top = cy + (CROSS_H - total_h) / 2
    text(ax, title, cx, top, 12.2, True, st["accent"], ha="center", va="top", zorder=6)
    text(ax, desc, cx, top + 18, 9.9, False, "#37425B", ha="center", va="top", lh=1.38, zorder=6)
    if i > 0:
        line(ax, content_x + i * cw, cy + 12, content_x + i * cw, cy + CROSS_H - 12, st["div"], lw=0.9, z=2)

out1 = os.path.join(os.path.dirname(__file__), "..", "sys_fig2_1_arch.png")
out2 = os.path.join(os.path.dirname(__file__), "..", "design_diagrams", "sys_fig2_1_arch.png")
save(fig, out1)
import shutil
shutil.copy2(out1, out2)
print("saved", out1, "size", W * 2, H * 2, "H", H)