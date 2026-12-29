# -*- coding: utf-8 -*-
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from drawlib import *
OUT = os.path.join(os.path.dirname(__file__), "..")

# ---------- 界面小部件 ----------
def btn(ax, x, y, w, h, s, fc=None, color=None, size=14, r=8, bold=True):
    fc = fc or C["primary"]; color = color or C["white"]
    box(ax, x, y, w, h, fc, fc, r)
    text(ax, s, x + w / 2, y + h / 2, size, bold, color, ha="center")

def input_box(ax, x, y, w, h, ph, size=13):
    box(ax, x, y, w, h, C["white"], "#BFC9D9", 6, 1.2)
    text(ax, ph, x + 14, y + h / 2, size, False, C["sub"])

def icon(ax, cx, cy, kind, color=None, s=7):
    color = color or C["white"]
    if kind == "home":
        polyline(ax, [(cx - s, cy), (cx, cy - s), (cx + s, cy)], color, 1.6, z=6)
        line(ax, cx - s + 2, cy, cx - s + 2, cy + s, color, 1.6, z=6); line(ax, cx + s - 2, cy, cx + s - 2, cy + s, color, 1.6, z=6)
    elif kind == "list":
        for i in range(3):
            line(ax, cx - s, cy - 5 + i * 5, cx + s, cy - 5 + i * 5, color, 1.6, z=6)
    elif kind == "chat":
        box(ax, cx - s, cy - 6, 2 * s, 11, color, color, 3, z=6)
        polygon = Polygon([(cx - 2, cy + 5), (cx + 3, cy + 5), (cx - 1, cy + 9)], fc=hexc(color), ec="none", zorder=6)
        ax.add_patch(polygon)
    elif kind == "user":
        ax.add_patch(Ellipse((cx, cy - 3), 8, 8, fc=hexc(color), ec="none", zorder=6))
        ax.add_patch(Ellipse((cx, cy + 6), 14, 9, fc=hexc(color), ec="none", zorder=6))
    elif kind == "bell":
        polyline(ax, [(cx - 6, cy + 4), (cx - 5, cy - 2), (cx - 3, cy - 6), (cx, cy - 7), (cx + 3, cy - 6), (cx + 5, cy - 2), (cx + 6, cy + 4)], color, 1.5, z=6)
        line(ax, cx - 7, cy + 4, cx + 7, cy + 4, color, 1.5, z=6)
    elif kind == "search":
        ax.add_patch(Ellipse((cx - 1, cy - 1), 9, 9, fc="none", ec=hexc(color), lw=1.6, zorder=6))
        line(ax, cx + 3, cy + 3, cx + 7, cy + 7, color, 1.6, z=6)

# ============ 图7-1 登录页 ============
def fig_login():
    W, H = 1360, 768
    fig, ax = canvas(W, H, "#F0F4FB")
    box(ax, 0, 0, 560, H, "#1A3D60", "#1A3D60", 0)
    ax.add_patch(Ellipse((0, 0), 440, 440, fc=hexc(C["primary"], 0.35), ec="none", zorder=0))
    ax.add_patch(Ellipse((560, 768), 540, 540, fc=hexc(C["primary"], 0.28), ec="none", zorder=0))
    box(ax, 60, 64, 48, 48, "#2973BF", "#2973BF", 12)
    text(ax, "+", 84, 88, 30, True, C["white"], ha="center")
    text(ax, "重医附一院 · 肠外科 / 造口门诊", 124, 88, 14, True, "#D9E8FF")
    text(ax, "患者术后随访管理系统", 60, 270, 30, True, C["white"])
    text(ax, "医护端 / 管理端 PC Web", 60, 312, 16, False, "#CFE0F5")
    for i, b in enumerate(["五时点随访计划自动生成，到期提醒不遗漏", "量表 0—3 分阈值预警，异常一键转人工", "AI 问答前置急症拦截，全程审计留痕"]):
        y = 380 + i * 40
        box(ax, 60, y + 12, 8, 8, "#9CC6F0", "#9CC6F0", 4)
        text(ax, b, 80, y + 16, 14, False, "#E6F0FB")
    text(ax, "一期试点：胃肠外科 / 造口门诊", 60, 690, 12, False, "#B9D2EE")
    # 右侧表单
    box(ax, 760, 150, 440, 470, C["white"], C["border"], 14, 1)
    text(ax, "账号登录", 800, 204, 24, True, C["text"])
    text(ax, "请使用工号 / 手机号与密码登录系统", 800, 236, 12.5, False, C["sub"])
    text(ax, "账号", 800, 280, 12, True)
    text(ax, "*", 838, 280, 12, True, C["red"])
    input_box(ax, 800, 304, 360, 44, "请输入工号或手机号")
    text(ax, "密码", 800, 368, 12, True)
    text(ax, "*", 838, 368, 12, True, C["red"])
    input_box(ax, 800, 392, 360, 44, "请输入密码")
    text(ax, "连续输错 5 次将锁定 15 分钟，并提示剩余锁定时间", 800, 446, 11, False, "#CC7326")
    box(ax, 800, 478, 16, 16, C["white"], "#BFC9D9", 3, 1.2)
    text(ax, "记住账号", 822, 486, 12, False, C["sub"])
    btn(ax, 800, 520, 360, 48, "登  录", size=16)
    box(ax, 760, 640, 440, 60, "#FFF6E0", "#D9A642", 8, 1)
    text(ax, "首次登录需强制修改初始密码；密码重置后旧令牌立即失效。", 772, 670, 11, False, "#99702A", w=416, wrap=True)
    text(ax, "© 重医附一院 · 患者术后随访管理系统  ·  本系统仅供健康管理参考，不作诊疗依据", W / 2, 740, 11, False, C["sub"], ha="center")
    save(fig, os.path.join(OUT, "sys_fig7_1_admin_login.png"))

# ============ 图7-2 医护工作台 ============
def fig_workbench():
    W, H = 1360, 768
    fig, ax = canvas(W, H, "#F2F5FA")
    # sidebar
    box(ax, 0, 0, 220, H, "#1A3357", "#1A3357", 0)
    box(ax, 20, 20, 36, 36, "#2973BF", "#2973BF", 10)
    text(ax, "+", 38, 38, 22, True, C["white"], ha="center")
    text(ax, "随访管理系统", 66, 38, 14, True, C["white"])
    for i, m in enumerate(["工作台", "主管患者", "待访列表", "随访计划", "人工咨询", "量表配置", "康复报告", "基础数据"]):
        y = 90 + i * 46
        if i == 0:
            box(ax, 12, y, 196, 38, "#2973BF", "#2973BF", 8)
        text(ax, m, 28, y + 19, 13.5, i == 0, C["white"] if i == 0 else "#B3C6DE")
    text(ax, "张护士 · 造口治疗师", 20, H - 48, 11, False, "#BFD0E6")
    text(ax, "胃肠外科 / 造口门诊", 20, H - 26, 10.5, False, "#9DB3D0")
    # topbar
    box(ax, 220, 0, W - 220, 56, C["white"], C["border"], 0, 1)
    text(ax, "医护工作台", 244, 28, 16, True, C["text"])
    pill(ax, 700, 17, 96, 22, "今日到期 12", C["orangeBg"], C["orange"])
    pill(ax, 806, 17, 112, 22, "逾期待补录 3", C["redBg"], C["red"])
    pill(ax, 928, 17, 176, 22, "PENDING_CONFIRM 量表 2", C["purpleBg"], C["purple"])
    text(ax, "张护士 ▾", 1260, 28, 12.5, False, C["sub"], ha="right", family=FontProperties(fname=r"C:\Windows\Fonts\msyh.ttc"))
    # stat cards
    sx, sy, sh = 244, 72, 84
    sw = (W - 244 - 24 * 2 - 16 * 3) / 4
    stats = [("今日到期随访", "12", "人", C["primary"], "#E6EFFE"), ("明日到期随访", "9", "人", C["green"], C["greenBg"]),
             ("逾期待补录", "3", "条", C["red"], C["redBg"]), ("超 24h 未答工单", "2", "单", C["orange"], C["orangeBg"])]
    for i, (a, b, c, col, bg) in enumerate(stats):
        x = sx + i * (sw + 16)
        box(ax, x, sy, sw, sh, C["white"], C["border"], 10, 1)
        text(ax, a, x + 18, sy + 24, 12.5, False, C["sub"])
        text(ax, b, x + 18, sy + 56, 28, True, col)
        text(ax, c, x + 18 + measure(b, 28, True) + 4, sy + 62, 12, False, C["sub"])
        box(ax, x + sw - 60, sy + 16, 44, 44, bg, bg, 10)
    # 待访列表
    mx, my = sx, sy + sh + 16
    mw = W - 244 - 24 - 380 - 16
    mh = H - my - 24
    box(ax, mx, my, mw, mh, C["white"], C["border"], 10, 1)
    text(ax, "待访列表（今日 / 明日到期置顶）", mx + 18, my + 24, 14, True, C["text"])
    btn(ax, mx + mw - 140, my + 12, 120, 26, "一键生成绑定码", size=11.5, r=13)
    box(ax, mx + 12, my + 52, mw - 24, 34, "#F3F5F9", "#F3F5F9", 4)
    for name, dx, w in [("患者", 12, 150), ("随访时点", 162, 110), ("计划日期", 272, 110), ("状态", 382, 110), ("操作", 492, 120)]:
        text(ax, name, mx + 12 + dx, my + 69, 11.5, True, C["sub"])
    rows = [("李** · 造口术后", "D0+30", "2026-12-24", "今日到期", "执行随访"), ("王** · 造口术后", "D0+90", "2026-12-25", "明日到期", "执行随访"),
            ("陈** · 造口术后", "D0+30", "2026-12-20", "已逾期", "补录"), ("赵** · 造口术后", "D0+180", "2027-01-10", "未到期", "查看"),
            ("周** · 造口术后", "D0+7", "2026-12-18", "已逾期", "补录")]
    for i, r in enumerate(rows):
        y = my + 90 + i * 44
        if i % 2:
            box(ax, mx + 12, y, mw - 24, 44, "#F9FBFF", "#F9FBFF", 0)
        text(ax, r[0], mx + 24, y + 22, 12, False, C["text"])
        text(ax, r[1], mx + 174, y + 22, 12, True, C["text"])
        text(ax, r[2], mx + 284, y + 22, 12, False, C["text"])
        col = {"已逾期": (C["red"], C["redBg"]), "今日到期": (C["orange"], C["orangeBg"]), "明日到期": (C["primary"], "#E6EFFE")}.get(r[3], (C["sub"], "#F0F2F5"))
        pill(ax, mx + 394, y + 11, 74, 22, r[3], col[1], col[0])
        text(ax, r[4], mx + 504, y + 22, 12, True, C["primary"])
    # 右侧：绑定码 + 工单池
    rx, rw = mx + mw + 16, 380
    box(ax, rx, my, rw, 172, C["white"], C["border"], 10, 1)
    text(ax, "绑定码 / 二维码", rx + 18, my + 26, 14, True, C["text"])
    box(ax, rx + 18, my + 48, 110, 110, "#EDF2F9", "#9BB3D6", 8, 1)
    for i in range(6):
        for j in range(6):
            if (i * 7 + j * 3) % 3 != 0:
                box(ax, rx + 26 + j * 16, my + 56 + i * 16, 12, 12, "#26344A", "#26344A", 2)
    text(ax, "6 位绑定码", rx + 144, my + 60, 11.5, False, C["sub"])
    text(ax, "582 931", rx + 144, my + 92, 26, True, C["primary"])
    text(ax, "有效期 24 小时 · 一次性使用", rx + 144, my + 126, 10.5, False, C["sub"])
    btn(ax, rx + 144, my + 140, 90, 24, "放大出示", size=11, r=12)
    ty = my + 188
    th = H - ty - 24
    box(ax, rx, ty, rw, th, C["white"], C["border"], 10, 1)
    text(ax, "科室共享工单池", rx + 18, ty + 26, 14, True, C["text"])
    pill(ax, rx + rw - 100, ty + 15, 82, 22, "超时标红", C["redBg"], C["red"])
    tickets = [("工单 #20261224-03", "患者诉造口周围皮肤破损", "已超 24h · 待认领", C["red"], C["redBg"]),
               ("工单 #20261224-07", "排便次数增多，咨询饮食", "2h 内 · 待答复", C["orange"], C["orangeBg"]),
               ("工单 #20261223-15", "造口袋渗漏咨询", "已认领 · 张护士", C["green"], C["greenBg"])]
    for i, (a, b, c, col, bg) in enumerate(tickets):
        y = ty + 52 + i * 58
        box(ax, rx + 12, y, rw - 24, 50, bg, bg, 8)
        text(ax, a, rx + 22, y + 14, 11.5, True, C["text"])
        text(ax, b, rx + 22, y + 32, 11, False, C["sub"])
        text(ax, c, rx + 22, y + 44, 10.5, True, col)
        text(ax, "认领 / 转派", rx + rw - 22, y + 32, 11, True, C["primary"], ha="right")
    save(fig, os.path.join(OUT, "sys_fig7_2_staff_workbench.png"))

# ---------- 手机壳 ----------
def phone(ax, x, y, w=360, h=720, title=None):
    box(ax, x, y, w, h, "#111827", "#111827", 36)
    box(ax, x + 8, y + 8, w - 16, h - 16, "#FFFFFF", "#FFFFFF", 30)
    # 状态栏
    text(ax, "9:41", x + 26, y + 30, 11, True, C["text"])
    for i in range(3):
        box(ax, x + w - 70 + i * 6, y + 27 - i * 2, 4, 4 + i * 2, C["text"], C["text"], 1)
    ax.add_patch(Ellipse((x + w - 34, y + 29), 18, 9, fc="none", ec=hexc(C["text"]), lw=1, zorder=6))
    return (x + 8, y + 48, w - 16, h - 16 - 48)  # 内容区

def tabbar(ax, x, y, w, active):
    box(ax, x, y, w, 56, C["white"], "#E5E9F0", 0, 1)
    items = [("首页", "home"), ("随访", "list"), ("咨询", "chat"), ("我的", "user")]
    for i, (s, k) in enumerate(items):
        cx = x + w / 8 + i * w / 4
        col = C["primary"] if i == active else "#9AA3B2"
        icon(ax, cx, y + 18, k, col, 6)
        text(ax, s, cx, y + 40, 10.5, i == active, col, ha="center")

def disclaimer(ax, x, y, w, h=30):
    box(ax, x, y, w, h, "#FFF6E0", "#E3B85A", 6, 1)
    text(ax, "本系统仅供健康管理参考，不作诊疗依据；如遇急症请立即线下就医", x + 10, y + h / 2, 9.5, False, "#8A6A1F", w=w - 20, wrap=True)

# ============ 图7-3 患者首页 + 随访计划 ============
def fig_patient_home():
    W, H = 880, 830
    fig, ax = canvas(W, H, "#EEF2F8")
    title(ax, W, "患者端 H5 首页与“我的随访计划”双屏原型（360px 适老化适配）", y=30, size=20, ssize=11.5)
    # ---- 屏 A：首页 ----
    cx, cy, cw, ch = phone(ax, 40, 70)
    box(ax, cx, cy, cw, 54, C["primary"], C["primary"], 0)
    text(ax, "首页", cx + 18, cy + 27, 18, True, C["white"])
    btn(ax, cx + cw - 104, cy + 12, 86, 30, "字号 1.3×", "#FFFFFF", C["primary"], 11.5, 15, False)
    disclaimer(ax, cx + 12, cy + 64, cw - 24)
    # 倒计时卡
    box(ax, cx + 12, cy + 104, cw - 24, 120, C["white"], "#DCE3EE", 12, 1)
    text(ax, "下次随访倒计时", cx + 28, cy + 126, 13, False, C["sub"])
    text(ax, "3", cx + 28, cy + 172, 44, True, C["primary"])
    text(ax, "天", cx + 60, cy + 180, 16, False, C["text"])
    text(ax, "D0+30 · 2026-12-27", cx + 28, cy + 206, 12, False, C["sub"])
    text(ax, "造口术后随访量表", cx + 92, cy + 172, 13, True, C["text"])
    btn(ax, cx + cw - 132, cy + 150, 108, 46, "去填写", size=15)
    # 快捷入口
    quick = ["健康宣教", "居家咨询", "公益活动"]
    for i, s in enumerate(quick):
        x = cx + 12 + i * ((cw - 24) / 3)
        ww = (cw - 24) / 3 - 8
        box(ax, x, cy + 236, ww, 80, C["white"], "#DCE3EE", 12, 1)
        icon(ax, x + ww / 2, cy + 258, ["list", "chat", "home"][i], C["primary"], 7)
        text(ax, s, x + ww / 2, cy + 296, 12.5, True, C["text"], ha="center")
    # 宣教推荐
    text(ax, "推荐宣教", cx + 18, cy + 344, 14, True, C["text"])
    for i, s in enumerate(["造口袋更换步骤图解", "造口周围皮肤护理要点"]):
        y = cy + 362 + i * 72
        box(ax, cx + 12, y, cw - 24, 62, C["white"], "#DCE3EE", 10, 1)
        box(ax, x := cx + 22, y + 10, 60, 42, "#E6EFFE", "#E6EFFE", 6)
        text(ax, "图", x + 30, y + 31, 11, False, C["primary"], ha="center")
        text(ax, s, x + 72, y + 22, 13, True, C["text"])
        text(ax, "阅读 2 分钟 · 已审核发布", x + 72, y + 44, 10.5, False, C["sub"])
    text(ax, "近期公益活动", cx + 18, cy + 514, 14, True, C["text"])
    box(ax, cx + 12, cy + 532, cw - 24, 64, C["white"], "#DCE3EE", 10, 1)
    text(ax, "造口病友康复交流会", cx + 26, cy + 552, 13, True, C["text"])
    text(ax, "01-10 周六 14:00 · 名额 12 / 30", cx + 26, cy + 578, 11, False, C["sub"])
    btn(ax, cx + cw - 100, cy + 548, 72, 32, "报名", size=12.5, r=16)
    tabbar(ax, cx, cy + ch - 56, cw, 0)
    text(ax, "（a）患者端首页", cx + cw / 2, 70 + 720 + 16, 13, True, C["text"], ha="center")
    # ---- 屏 B：我的随访计划 ----
    cx2, cy2, cw2, ch2 = phone(ax, 470, 70)
    box(ax, cx2, cy2, cw2, 54, C["primary"], C["primary"], 0)
    text(ax, "我的随访计划", cx2 + 18, cy2 + 27, 18, True, C["white"])
    disclaimer(ax, cx2 + 12, cy2 + 64, cw2 - 24)
    text(ax, "五个随访时点", cx2 + 18, cy2 + 118, 14, True, C["text"])
    plans = [("D0", "出院当天", "已完成 · 出院宣教", "done"), ("D0+7", "术后 7 天", "已完成 · 得分 2", "done"),
             ("D0+30", "术后 30 天", "待填写 · 12-27 到期", "todo"), ("D0+90", "术后 90 天", "未开始", "lock"), ("D0+180", "术后 180 天", "未开始", "lock")]
    for i, (d, name, st, kind) in enumerate(plans):
        y = cy2 + 134 + i * 96
        fc = "#F4F9F6" if kind == "done" else (C["white"] if kind == "todo" else "#F7F8FA")
        ec = "#9ED4BC" if kind == "done" else ("#F0B35A" if kind == "todo" else "#E1E5EB")
        box(ax, cx2 + 12, y, cw2 - 24, 86, fc, ec, 12, 1.4 if kind == "todo" else 1)
        text(ax, d, cx2 + 26, y + 24, 15, True, C["primary"] if kind != "lock" else C["sub"])
        text(ax, name, cx2 + 26, y + 48, 12, False, C["sub"])
        text(ax, "造口术后随访量表", cx2 + 26, y + 68, 11.5, False, C["text"])
        col = C["green"] if kind == "done" else (C["orange"] if kind == "todo" else C["sub"])
        text(ax, st, cx2 + cw2 - 24, y + 24, 11, True, col, ha="right")
        if kind == "todo":
            btn(ax, cx2 + cw2 - 112, y + 44, 88, 36, "去填写", size=13, r=18)
        elif kind == "done":
            text(ax, "查看记录", cx2 + cw2 - 24, y + 62, 11.5, True, C["primary"], ha="right")
        else:
            text(ax, "到期后开放", cx2 + cw2 - 24, y + 62, 11, False, C["sub"], ha="right")
    tabbar(ax, cx2, cy2 + ch2 - 56, cw2, 1)
    text(ax, "（b）我的随访计划（只读 · 按钮高度 ≥44px）", cx2 + cw2 / 2, 70 + 720 + 16, 13, True, C["text"], ha="center")
    save(fig, os.path.join(OUT, "sys_fig7_3_patient_home_plan.png"))

# ============ 图7-4 量表一屏一题 + AI 咨询 ============
def fig_patient_scale_ai():
    W, H = 880, 830
    fig, ax = canvas(W, H, "#EEF2F8")
    title(ax, W, "患者端 H5“填写随访问卷（一屏一题）”与“居家咨询（AI 问答）”双屏原型", y=30, size=20, ssize=11.5)
    # ---- 屏 A：量表 ----
    cx, cy, cw, ch = phone(ax, 40, 70)
    box(ax, cx, cy, cw, 54, C["primary"], C["primary"], 0)
    text(ax, "填写随访问卷", cx + 18, cy + 27, 18, True, C["white"])
    text(ax, "×", cx + cw - 28, cy + 27, 18, True, C["white"], ha="center")
    # 进度条
    text(ax, "第 3 / 10 题", cx + 18, cy + 74, 12, True, C["text"])
    text(ax, "30%", cx + cw - 18, cy + 74, 12, False, C["sub"], ha="right")
    box(ax, cx + 12, cy + 88, cw - 24, 8, "#E3E8F0", "#E3E8F0", 4)
    box(ax, cx + 12, cy + 88, (cw - 24) * 0.3, 8, C["primary"], C["primary"], 4)
    disclaimer(ax, cx + 12, cy + 106, cw - 24, 28)
    # 题干
    text(ax, "近 7 天，您更换造口袋的频率是？", cx + 20, cy + 160, 17, True, C["text"], w=cw - 40, wrap=True)
    text(ax, "请选择最接近的一项", cx + 20, cy + 196, 12, False, C["sub"])
    opts = [("0", "每天不超过 1 次"), ("1", "每天 1—2 次"), ("2", "每天 3—4 次"), ("3", "每天 5 次及以上")]
    for i, (s, t) in enumerate(opts):
        y = cy + 216 + i * 62
        sel = i == 1
        box(ax, cx + 12, y, cw - 24, 52, "#E6EFFE" if sel else C["white"], C["primary"] if sel else "#D6DDE8", 12, 2 if sel else 1)
        box(ax, cx + 24, y + 12, 28, 28, C["primary"] if sel else "#F0F3F8", C["primary"] if sel else "#D6DDE8", 14)
        text(ax, s, cx + 38, y + 26, 13, True, C["white"] if sel else C["sub"], ha="center")
        text(ax, t, cx + 64, y + 26, 15, True if sel else False, C["text"])
    # 底部按钮
    btn(ax, cx + 12, cy + ch - 118, 104, 48, "上一题", C["white"], C["primary"], 14, 10, False)
    btn(ax, cx + 124, cy + ch - 118, cw - 136, 48, "下一题", size=15)
    btn(ax, cx + 12, cy + ch - 62, cw - 24, 44, "暂存草稿并退出（保留 7 天）", C["white"], C["sub"], 12.5, 10, False)
    text(ax, "（a）随访问卷：一屏一题 · 进度条 · 0—3 分大选项 · 草稿暂存", cx + cw / 2, 70 + 720 + 16, 13, True, C["text"], ha="center")
    # ---- 屏 B：AI 咨询 ----
    cx2, cy2, cw2, ch2 = phone(ax, 470, 70)
    box(ax, cx2, cy2, cw2, 54, C["primary"], C["primary"], 0)
    text(ax, "居家咨询", cx2 + 18, cy2 + 27, 18, True, C["white"])
    text(ax, "AI 助手 · 院内知识库", cx2 + 18, cy2 + 44, 10.5, False, "#D9E8FF")
    disclaimer(ax, cx2 + 12, cy2 + 64, cw2 - 24, 28)
    # 对话
    def bubble(x, y, w, h, s, mine=False, fc=None, ec=None, size=13):
        fc = fc or ("#DFF3E6" if mine else C["white"])
        ec = ec or ("#B5E0C4" if mine else "#D6DDE8")
        box(ax, x, y, w, h, fc, ec, 12, 1)
        text(ax, s, x + 12, y + 12, size, False, C["text"], va="top", w=w - 24, wrap=True)
    bubble(cx2 + 14, cy2 + 106, 236, 44, "造口周围皮肤有点发红，怎么护理？", True, size=13)
    bubble(cx2 + 62, cy2 + 160, cw2 - 76, 92,
           "根据院内《造口周围皮肤护理要点》：先温水清洁并拭干，检查底盘是否渗漏，可使用造口粉保护周围皮肤。若 2 天内未缓解，请联系主管医护。", size=12.5)
    # 急症拦截提示
    box(ax, cx2 + 14, cy2 + 262, cw2 - 28, 86, "#FFF0F0", "#E58A8A", 10, 1.2)
    text(ax, "⚠ 命中急症词：剧烈腹痛 / 大出血", cx2 + 26, cy2 + 282, 12.5, True, C["red"])
    text(ax, "已中止 AI 作答。请立即线下就医或拨打 120，不要等待线上答复。", cx2 + 26, cy2 + 306, 11.5, False, "#9B3030", w=cw2 - 52, wrap=True)
    # 操作入口
    for i, (s, k) in enumerate([("语音输入", "chat"), ("上传图片", "home"), ("申请人工服务", "user")]):
        x = cx2 + 14 + i * ((cw2 - 28) / 3)
        ww = (cw2 - 28) / 3 - 8
        box(ax, x, cy2 + 360, ww, 56, C["white"], "#D6DDE8", 10, 1)
        icon(ax, x + ww / 2, cy2 + 378, k, C["primary"], 6)
        text(ax, s, x + ww / 2, cy2 + 402, 11, True, C["text"], ha="center")
    # 常用问题
    text(ax, "您可能还想问", cx2 + 18, cy2 + 444, 12, True, C["sub"])
    for i, s in enumerate(["造口袋多久更换一次？", "出院后饮食要注意什么？"]):
        y = cy2 + 460 + i * 46
        box(ax, cx2 + 14, y, cw2 - 28, 38, "#F4F7FB", "#E3E8F0", 10, 1)
        text(ax, s, cx2 + 26, y + 19, 12.5, False, C["text"])
    btn(ax, cx2 + 14, cy2 + ch2 - 62, cw2 - 28, 44, "申请人工服务（转接科室工单）", size=13.5, r=10)
    text(ax, "（b）居家咨询：AI 作答 · 急症词拦截 · 语音 / 图片入口 · 申请人工", cx2 + cw2 / 2, 70 + 720 + 16, 13, True, C["text"], ha="center")
    save(fig, os.path.join(OUT, "sys_fig7_4_patient_scale_ai.png"))

fig_login(); print("ok login")
fig_workbench(); print("ok workbench")
fig_patient_home(); print("ok patient home")
fig_patient_scale_ai(); print("ok scale ai")
