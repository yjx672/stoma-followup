# -*- coding: utf-8 -*-
"""布局检查：拦截 drawlib.save()，在保存前测量所有 Text 的真实渲染尺寸，
标记：超出指定宽度(w) / 超出画布 / 与其它 Text 重叠。"""
import sys, os, importlib, itertools
sys.path.insert(0, os.path.dirname(__file__))
import drawlib

TEXTS = []
_orig_text = drawlib.text
_orig_save = drawlib.save
REPORT = {}

def _text(ax, s, x, y, size=12, bold=False, color=None, ha="left", va="center", w=None, lh=1.35, wrap=False, family=None, zorder=5):
    t = _orig_text(ax, s, x, y, size, bold, color, ha, va, w, lh, wrap, family, zorder)
    TEXTS.append((t, w, s))
    return t

def _save(fig, path):
    fig.canvas.draw()
    r = fig.canvas.get_renderer()
    ax = fig.axes[0]
    inv = ax.transData.inverted()
    boxes = []
    issues = []
    for t, w, s in TEXTS:
        bb = t.get_window_extent(renderer=r)
        (x0, y0), (x1, y1) = inv.transform([[bb.x0, bb.y0], [bb.x1, bb.y1]])
        bx0, bx1, by0, by1 = min(x0, x1), max(x0, x1), min(y0, y1), max(y0, y1)
        if w and (bx1 - bx0) > w + 6:
            issues.append(("OVERFLOW", s[:34].replace("\n", "|"), int(bx1 - bx0), int(w)))
        if bx0 < -3 or by0 < -3 or bx1 > ax.get_xlim()[1] + 3 or by1 > ax.get_ylim()[0] + 3:
            issues.append(("OUTSIDE", s[:34].replace("\n", "|"), int(bx0), int(by0)))
        boxes.append((bx0, by0, bx1, by1, s))
    for (a, b) in itertools.combinations(boxes, 2):
        ox = min(a[2], b[2]) - max(a[0], b[0]); oy = min(a[3], b[3]) - max(a[1], b[1])
        if ox > 4 and oy > 4:
            issues.append(("OVERLAP", a[4][:18].replace("\n", "|"), b[4][:18].replace("\n", "|"), int(ox), int(oy)))
    REPORT[os.path.basename(path)] = issues
    TEXTS.clear()
    return _orig_save(fig, path)

drawlib.text = _text
drawlib.save = _save

for mod in ("fig_arch", "fig_structs", "fig_ui"):
    importlib.import_module(mod)

for f, iss in REPORT.items():
    print(f"\n== {f}: {len(iss)} issue(s)")
    for i in iss[:25]:
        print("  ", i)
