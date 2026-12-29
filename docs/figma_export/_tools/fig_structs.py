# -*- coding: utf-8 -*-
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from drawlib import *
OUT = os.path.join(os.path.dirname(__file__), "..")

# ============ 图3-1 功能层次结构图 ============
def fig_func_tree():
    D = [
        ("基础与权限", C["L1"], [("账号与权限 ADM", ["用户管理", "角色管理", "菜单与权限", "数据字典", "操作日志审计"]),
                              ("机构与人员 ORG", ["医院管理", "科室管理", "医护人员管理"])]),
        ("患者建档与医疗信息", C["L3"], [("绑定管理 BIND", ["绑定码生成", "扫码绑定", "绑定码有效期校验", "解绑与改绑"]),
                                    ("医疗信息与评估 MED", ["访前评估", "手术信息录入", "出院宣教"])]),
        ("随访量表与计划", C["L4"], [("随访量表 SCALE", ["量表管理", "量表题目与评分"]),
                                ("随访计划 PLAN", ["计划生成", "计划调整", "到期提醒"])]),
        ("随访执行与宣教", C["L3"], [("随访执行 FOLLOW", ["待访列表", "随访记录", "逾期补录"]),
                                ("健康宣教 EDU", ["宣教知识管理", "知识推送"])]),
        ("智能问答与人工咨询", C["L5"], [("智能问答 AI", ["知识库管理", "提示词管理", "自助应答", "问答记录"]),
                                    ("人工咨询 HUMAN", ["人工咨询转接"])]),
        ("活动、满意度与报告", C["L2"], [("公益活动 ACT", ["活动发布与报名"]),
                                ("满意度调查 SURVEY", ["满意度问卷"]),
                                ("康复报告 REPORT", ["康复报告（含全科随访统计）"])]),
    ]
    W, PAD, gap = 1560, 40, 14
    dw = (W - 2 * PAD - gap * 5) / 6
    # 高度预算
    def col_h(d):
        h = 46 + 18
        for m in d[2]:
            h += 40 + 10 + len(m[1]) * 36 + 8
        return h
    H = 110 + 50 + 20 + max(col_h(d) for d in D) + 40
    fig, ax = canvas(W, H)
    title(ax, W, "患者术后随访管理系统功能层次结构图",
          "6 个功能域 · 13 个功能模块 · 33 个功能点    （管理端 / 医护端 PC Web  ·  患者端 H5）", y=30)
    rw = 300
    label_box(ax, (W - rw) / 2, 104, rw, 50, "患者术后随访管理系统", 16, True, C["title"], C["title"], C["white"], 10)
    domY = 200
    line(ax, W / 2, 154, W / 2, 176)
    xs = [PAD + i * (dw + gap) + dw / 2 for i in range(6)]
    line(ax, xs[0], 176, xs[-1], 176)
    for i, (name, color, mods) in enumerate(D):
        x = PAD + i * (dw + gap)
        line(ax, xs[i], 176, xs[i], domY)
        label_box(ax, x, domY, dw, 46, name, 14, True, color, color, C["title"], 8)
        y = domY + 46 + 18
        line(ax, xs[i], domY + 46, xs[i], y)
        for mi, (mn, leaves) in enumerate(mods):
            line(ax, xs[i], y - 10 if mi else y - 18, xs[i], y)
            label_box(ax, x + 4, y, dw - 8, 40, mn, 12, True, C["white"], C["border"], C["title"], 8)
            y += 40 + 10
            line(ax, xs[i], y - 10, xs[i], y + len(leaves) * 36 - 6)
            for lf in leaves:
                # 小横线
                line(ax, xs[i], y + 15, x + 14, y + 15)
                label_box(ax, x + 14, y, dw - 28, 30, lf, 11, False, "#FAFBFF", C["border"], C["text"], 6)
                y += 36
            y += 8
    save(fig, os.path.join(OUT, "sys_fig3_1_func_tree.png"))

# ============ 图6-1 E-R 图 ============
def fig_er():
    W, H = 1560, 960
    fig, ax = canvas(W, H)
    title(ax, W, "患者术后随访管理系统核心概念模型（E-R 图）",
          "14 个核心实体 · 矩形 = 实体 · 菱形 = 联系 · 连线端标注 1 / N / M（概念级模型，属性见物理表结构）", y=30)
    E = dict(
        dept=(130, 280), staff=(130, 500),
        bindcode=(400, 560), patient=(700, 460), surgery=(700, 200),
        template=(1000, 180), scale=(1270, 180), plan=(1000, 400), record=(1270, 400),
        ticket=(1100, 700), aiqa=(1380, 730),
        activity=(390, 720), report=(1270, 560), survey=(350, 160),
    )
    names = dict(dept="科室", staff="医护人员", bindcode="绑定码", patient="患者",
                 surgery="手术记录", template="随访模板", scale="量表", plan="随访计划", record="随访记录",
                 ticket="人工咨询工单", aiqa="AI 问答记录", activity="公益活动", report="康复报告",
                 survey="匿名满意度答卷")
    ew, eh = 160, 56
    for k, (cx, cy) in E.items():
        label_box(ax, cx - ew / 2, cy - eh / 2, ew, eh, names[k], 12, True,
                  C["sys"], C["sysB"], C["text"], r=4, lw=1.4, z=3)
    # 关系
    R = [("归属", "dept", "staff", "1", "N"),
         ("试点科室", "dept", "patient", "1", "N"), ("生成", "staff", "bindcode", "1", "N"),
         ("绑定", "bindcode", "patient", "N", "1"), ("主管", "staff", "patient", "1", "N"),
         ("形成", "patient", "surgery", "1", "N"), ("映射", "template", "scale", "M", "N"),
         ("生成", "patient", "plan", "1", "N"), ("引用", "template", "plan", "1", "N"),
         ("采用", "scale", "plan", "1", "N"),
         ("产出", "plan", "record", "1", "1"), ("汇总", "plan", "report", "N", "1"),
         ("发起", "patient", "ticket", "1", "N"), ("记录", "patient", "aiqa", "1", "N"),
         ("转接", "aiqa", "ticket", "1", "1"),
         ("报名", "patient", "activity", "M", "N"), ("统计", "dept", "survey", "1", "N")]
    # 患者周边多条连线汇聚，端点数字沿各自连线错开距离，直接压在线与端点之间
    patient_d = {
        ("dept", "patient", "B"): 22,
        ("staff", "patient", "B"): 24,
        ("bindcode", "patient", "B"): 12,
        ("patient", "activity", "A"): 18,
        ("patient", "plan", "A"): 12,
        ("patient", "ticket", "A"): 12,
        ("patient", "aiqa", "A"): 18,
        ("patient", "surgery", "A"): 14,
    }
    for lab, a, b, ca, cb in R:
        A, B = E[a], E[b]
        line(ax, A[0], A[1], B[0], B[1])
        mx, my = (A[0] + B[0]) / 2, (A[1] + B[1]) / 2
        dw = 72 if len(lab) >= 4 else 56
        dh = 36
        diamond(ax, mx, my, dw, dh, lab, 10)
        dx, dy = B[0] - A[0], B[1] - A[1]
        L = (dx ** 2 + dy ** 2) ** 0.5
        ux, uy = dx / L, dy / L
        # 沿连线方向，实体矩形边界和菱形边界到中心的距离
        tA = min(ew / 2 / abs(ux) if abs(ux) > 1e-9 else 1e9,
                 eh / 2 / abs(uy) if abs(uy) > 1e-9 else 1e9)
        tB = min(ew / 2 / abs(ux) if abs(ux) > 1e-9 else 1e9,
                 eh / 2 / abs(uy) if abs(uy) > 1e-9 else 1e9)
        rD = 1 / (abs(ux) / (dw / 2) + abs(uy) / (dh / 2))
        segA = max(6, L / 2 - tA - rD)
        segB = max(6, L / 2 - tB - rD)
        dA = patient_d.get((a, b, "A"), min(14, segA / 2))
        dB = patient_d.get((a, b, "B"), min(14, segB / 2))
        ax_, ay_ = A[0] + ux * (tA + dA), A[1] + uy * (tA + dA)
        bx_, by_ = B[0] - ux * (tB + dB), B[1] - uy * (tB + dB)
        def card(x, y, c):
            ax.add_patch(Ellipse((x, y), 18, 16, fc=hexc(C["bg"]), ec="none", zorder=5))
            text(ax, c, x, y, 10, True, C["rel"], ha="center", zorder=6)
        card(ax_, ay_, ca)
        card(bx_, by_, cb)
    # 图例
    lx, ly = W - 350, H - 44
    box(ax, lx, ly, 320, 30, C["white"], C["border"], 6)
    box(ax, lx + 10, ly + 7, 34, 16, C["sys"], C["sysB"], 3)
    text(ax, "实体", lx + 50, ly + 15, 10)
    diamond(ax, lx + 102, ly + 15, 30, 20, "")
    text(ax, "联系", lx + 126, ly + 15, 10)
    text(ax, "1 : N  一对多    M : N  多对多", lx + 162, ly + 15, 10, False, C["sub"])
    save(fig, os.path.join(OUT, "sys_fig6_1_er.png"))

# ============ SRS 图2-1 跨职能泳道业务流程图 ============
def fig_swimlane():
    W, HW, LH = 1560, 140, 128
    lanes = ["患者", "医护人员", "系统", "科室负责人"]
    lc = [C["L1"], C["L3"], C["L4"], C["L5"]]
    hc = ["#3366A0", "#338066", "#BF8026", "#993373"]
    cols = 9
    top = 150
    H = top + LH * 4 + 20 + 70 + 30
    fig, ax = canvas(W, H)
    title(ax, W, "患者术后随访业务流程图",
          "四泳道：患者 · 医护人员 · 系统 · 科室负责人    ｜    九个业务环节：绑定 → 评估 → 手术信息 → 出院宣教 → 生成计划 → 周期随访 → 居家咨询 → 公益活动 → 满意度与报告",
          y=30, ssize=11.5)
    innerW = W - 80 - HW
    colW = (innerW - 20) / cols
    colX = lambda c: 40 + HW + 10 + c * colW + colW / 2
    for i in range(4):
        y = top + i * LH
        box(ax, 40, y, W - 80, LH - 8, lc[i], lc[i], 0)
        box(ax, 40, y, HW, LH - 8, hc[i], hc[i], 0)
        text(ax, lanes[i], 40 + HW / 2, y + (LH - 8) / 2, 15, True, C["white"], ha="center")
    laneY = lambda i: top + i * LH + (LH - 8) / 2
    N = {}
    def add(id, c, l, s, kind="task", w=None):
        w = w or colW - 16
        h = 64 if kind == "dia" else (40 if kind == "term" else 58)
        x, y = colX(c) - w / 2, laneY(l) - h / 2
        if kind == "dia":
            diamond(ax, colX(c), laneY(l), w, h, s, 10, C["uc"], C["ucB"], C["text"])
        elif kind == "term":
            box(ax, x, y, w, h, C["primary"] if l == 0 else C["red"], None, 14)
            text(ax, s, colX(c), laneY(l), 11, True, C["white"], ha="center")
        elif kind == "sys":
            box(ax, x, y, w, h, C["sys"], C["sysB"], 8, 1.2, z=3)
            text(ax, s, colX(c), laneY(l), 11, True, C["text"], ha="center")
        elif kind == "task":
            if s:
                box(ax, x, y, w, h, C["white"], "#B8C6DB", 8, 1.2, z=3)
                text(ax, s, colX(c), laneY(l), 11, False, C["text"], ha="center")
        N[id] = dict(x=colX(c), y=laneY(l), w=w, h=h)
    add("start", 0, 0, "患者出院前", "term", 110)
    add("gen", 1, 1, "生成 6 位绑定码\n并出示二维码")
    add("bind", 1, 0, "微信扫码\n输入绑定码 + 手机号")
    add("assess", 2, 1, "访前评估\n（造口 / 排泄 / 心理 / 自理）")
    add("surg", 3, 1, "录入手术医疗信息\n（术式 / 造口类型）")
    add("edu", 4, 1, "实施出院宣教\n推送宣教知识")
    add("plan", 5, 2, "以出院日为 D0\n生成 5 次随访计划", "sys")
    add("follow", 6, 0, "到期填写随访问卷\n（一屏一题）")
    add("judge", 7, 2, "量表阈值\n判定", "dia")
    add("consult", 7, 0, "居家咨询\nAI 问答 / 申请人工")
    add("answer", 7, 1, "人工答复\n工单认领 / 转派")
    add("act", 8, 3, "")
    add("survey", 8, 0, "填写满意度问卷\n查看康复报告")
    add("stat", 8, 3, "", w=colW - 16)
    # 重新放置 act/stat 让它们上下错开
    for k in ("act", "stat"):
        pass
    # act 与 stat 分开放置：act 在第 8 列上，stat 在第 7 列下（避免同列叠放）
    N["act"]["y"] = top + 3 * LH + 26; N["act"]["h"] = 52
    N["stat"]["x"] = colX(7); N["stat"]["y"] = top + 3 * LH + 92; N["stat"]["h"] = 52
    # 重绘 act/stat
    for k in ("act", "stat"):
        n = N[k]
        box(ax, n["x"] - n["w"] / 2, n["y"] - n["h"] / 2, n["w"], n["h"], C["white"], "#B8C6DB", 8, 1.2, z=3)
    text(ax, "发布公益活动\n管理名额", N["act"]["x"], N["act"]["y"], 10.5, False, C["text"], ha="center", zorder=4)
    text(ax, "查看全科统计\n与日志审计", N["stat"]["x"], N["stat"]["y"], 10.5, False, C["text"], ha="center", zorder=4)
    # 连线
    A = lambda a, b, **kw: arrow(ax, a[0], a[1], b[0], b[1], **kw)
    # start -> bind
    A((N["start"]["x"] + 55, N["start"]["y"]), (N["bind"]["x"] - N["bind"]["w"] / 2, N["bind"]["y"]))
    # bind -> gen (up)
    A((N["bind"]["x"], N["bind"]["y"] - N["bind"]["h"] / 2), (N["gen"]["x"], N["gen"]["y"] + N["gen"]["h"] / 2))
    # gen -> assess -> surg -> edu
    for a, b in (("gen", "assess"), ("assess", "surg"), ("surg", "edu")):
        A((N[a]["x"] + N[a]["w"] / 2, N[a]["y"]), (N[b]["x"] - N[b]["w"] / 2, N[b]["y"]))
    # edu -> plan (down)
    A((N["edu"]["x"], N["edu"]["y"] + N["edu"]["h"] / 2), (N["plan"]["x"], N["plan"]["y"] - N["plan"]["h"] / 2))
    # plan -> follow (up)
    A((N["plan"]["x"], N["plan"]["y"] - N["plan"]["h"] / 2), (N["follow"]["x"], N["follow"]["y"] + N["follow"]["h"] / 2))
    # follow -> judge (down-right)
    A((N["follow"]["x"] + N["follow"]["w"] / 2, N["follow"]["y"]), (N["judge"]["x"] - N["judge"]["w"] / 2, N["judge"]["y"]))
    # judge -> consult (异常, up)
    A((N["judge"]["x"], N["judge"]["y"] - N["judge"]["h"] / 2), (N["consult"]["x"], N["consult"]["y"] + N["consult"]["h"] / 2), color=C["red"])
    text(ax, "异常", N["judge"]["x"] + 10, N["judge"]["y"] - 48, 10, True, C["red"])
    # judge 正常 -> survey (right-up)
    polyline(ax, [(N["judge"]["x"] + N["judge"]["w"] / 2, N["judge"]["y"]), (N["survey"]["x"], N["judge"]["y"]), (N["survey"]["x"], N["survey"]["y"] + N["survey"]["h"] / 2)])
    arrow(ax, N["survey"]["x"], N["survey"]["y"] + 30, N["survey"]["x"], N["survey"]["y"] + N["survey"]["h"] / 2)
    text(ax, "正常", N["judge"]["x"] + 50, N["judge"]["y"] - 10, 10, True, C["green"])
    # consult -> answer (down)
    A((N["consult"]["x"], N["consult"]["y"] + N["consult"]["h"] / 2), (N["answer"]["x"], N["answer"]["y"] - N["answer"]["h"] / 2))
    # answer -> survey (right, up)
    polyline(ax, [(N["answer"]["x"] + N["answer"]["w"] / 2, N["answer"]["y"]), (N["survey"]["x"] - 20, N["answer"]["y"]), (N["survey"]["x"] - 20, N["survey"]["y"] - N["survey"]["h"] / 2 - 12)])
    arrow(ax, N["survey"]["x"] - 20, N["survey"]["y"] - N["survey"]["h"] / 2 - 14, N["survey"]["x"] - 20, N["survey"]["y"] - N["survey"]["h"] / 2)
    # act -> survey (dashed)
    polyline(ax, [(N["act"]["x"], N["act"]["y"] - N["act"]["h"] / 2), (N["act"]["x"], laneY(2) + 40)], dash=True)
    # stat dashed from survey (down)
    polyline(ax, [(N["survey"]["x"], N["survey"]["y"] - N["survey"]["h"] / 2), (N["survey"]["x"], N["stat"]["y"] + N["stat"]["h"] / 2)], dash=True)
    arrow(ax, N["survey"]["x"], N["stat"]["y"] + N["stat"]["h"] / 2 + 2, N["stat"]["x"], N["stat"]["y"] + N["stat"]["h"] / 2, dash=True)
    # 图例
    ly = top + LH * 4 + 14
    box(ax, 40, ly, W - 80, 64, C["white"], C["border"], 8)
    text(ax, "图例", 54, ly + 32, 12, True, C["title"])
    items = [(C["white"], "#B8C6DB", "人工任务"), (C["sys"], C["sysB"], "系统自动任务"), (C["uc"], C["ucB"], "判定"),
             (C["primary"], C["primary"], "开始"), (C["red"], C["red"], "结束"), (None, None, "虚线：管理 / 汇总关系")]
    x = 110
    for fc, ec, s in items:
        if fc:
            box(ax, x, ly + 20, 36, 24, fc, ec, 6)
        else:
            line(ax, x, ly + 32, x + 36, ly + 32, dash=True)
        text(ax, s, x + 44, ly + 32, 10.5)
        x += 215
    save(fig, os.path.join(OUT, "srs_fig2_1_swimlane.png"))

# ============ SRS 用例图 ============
def usecase(fname, title_s, sub, actors, ucs, links, extra=None, W=1560, H=760):
    fig, ax = canvas(W, H)
    title(ax, W, title_s, sub, y=30, size=22, ssize=11.5)
    bx, by, bw, bh = 200, 100, W - 400, H - 170
    box(ax, bx, by, bw, bh, C["sys"], C["sysB"], 10, 1.2)
    text(ax, "患者术后随访管理系统", bx + bw / 2, by + 22, 13, True, C["sysB"], ha="center")
    pos = {}
    for a in actors:
        pos[a["name"]] = actor(ax, a["x"], a["y"], a["name"])
    for u in ucs:
        ellipse(ax, u["x"], u["y"], u.get("w", 180), u.get("h", 46), u["label"], 11, C["uc"], C["ext"] if u.get("ext") else C["ucB"],
                bold=False, dash=bool(u.get("ext")), lw=1.6 if u.get("ext") else 1.2)
    for an, i in links:
        p = pos[an]; u = ucs[i]
        line(ax, p[0], p[1], u["x"] - u.get("w", 180) / 2 if u["x"] > p[0] else u["x"] + u.get("w", 180) / 2, u["y"])
    if extra:
        extra(ax)
    save(fig, os.path.join(OUT, fname))

def fig_usecases():
    # 患者用例图
    ucs = [dict(label="扫码绑定", x=420, y=160), dict(label="查看随访计划", x=420, y=230), dict(label="填写随访问卷", x=420, y=300),
           dict(label="查看宣教知识", x=420, y=370), dict(label="居家咨询（AI 问答）", x=420, y=440),
           dict(label="申请人工服务", x=740, y=440, ext=True), dict(label="报名公益活动", x=420, y=510),
           dict(label="填写满意度问卷", x=420, y=580), dict(label="查看康复报告", x=420, y=650)]
    links = [("患者", i) for i in (0, 1, 2, 3, 4, 6, 7, 8)]
    def extra(ax):
        # UML：扩展用例（申请人工服务）指向被扩展的基础用例（居家咨询）
        arrow(ax, 740 - 95, 440, 420 + 95, 440, color=C["ext"], dash=True, head=8)
        text(ax, "«extend»", 580, 420, 10, True, C["ext"], ha="center")
    usecase("srs_fig3_1_usecase_patient.png", "患者用例图",
            "参与者：患者（仅访问本人数据） · «extend»：申请人工服务 → 居家咨询（主动申请或 AI 命中急症词时扩展）",
            [dict(name="患者", x=100, y=330)], ucs, links, extra)
    # 医护人员：单列排布，避免关联线交叉
    ucs = [dict(label="生成 / 出示绑定码", x=450, y=158), dict(label="访前评估", x=450, y=214),
           dict(label="录入手术医疗信息", x=450, y=270), dict(label="实施出院宣教", x=450, y=326),
           dict(label="生成 / 调整随访计划", x=450, y=382), dict(label="执行随访并填写记录", x=450, y=438),
           dict(label="逾期补录", x=450, y=494), dict(label="答复人工咨询", x=450, y=550),
           dict(label="推送满意度问卷", x=450, y=606), dict(label="生成康复报告", x=450, y=662)]
    links = [("医护人员", i) for i in range(10)]
    usecase("srs_fig3_2_usecase_staff.png", "医护人员用例图",
            "参与者：医护人员（造口治疗师 / 责任护士 / 医生） · 仅访问其主管患者数据",
            [dict(name="医护人员", x=100, y=330)], ucs, links)
    # 科室负责人（含信息科）：单参与者，单列排布
    ucs = [dict(label="用户与权限管理", x=450, y=158), dict(label="基础数据维护", x=450, y=214),
           dict(label="量表管理", x=450, y=270), dict(label="审核发布宣教知识", x=450, y=326),
           dict(label="维护 AI 知识库", x=450, y=382), dict(label="发布公益活动", x=450, y=438),
           dict(label="查看全科随访统计", x=450, y=494), dict(label="查看操作日志审计", x=450, y=550),
           dict(label="系统备份与恢复", x=450, y=606)]
    links = [("科室负责人（含信息科）", i) for i in range(9)]
    usecase("srs_fig3_3_usecase_admin.png", "科室负责人（含信息科）用例图",
            "参与者：科室负责人（本科室全部数据；含信息科账号与运维职责）",
            [dict(name="科室负责人（含信息科）", x=100, y=360)], ucs, links)

fig_func_tree(); print("ok tree")
fig_er(); print("ok er")
fig_swimlane(); print("ok swimlane")
fig_usecases(); print("ok usecases")
