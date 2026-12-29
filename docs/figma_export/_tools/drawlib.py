# -*- coding: utf-8 -*-
"""通用绘图工具：中文字体、颜色、矩形/文字/箭头/连线。画布使用像素坐标系（y 向下）。"""
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, Polygon, Ellipse, Rectangle, FancyArrowPatch
from matplotlib.font_manager import FontProperties
import matplotlib.patheffects as pe

FONT = r"C:\Windows\Fonts\NotoSansSC-VF.ttf"
FONT_B = r"C:\Windows\Fonts\msyhbd.ttc"
fp = FontProperties(fname=FONT)
fpb = FontProperties(fname=FONT_B)

def hexc(h, a=1.0):
    h = h.lstrip('#')
    return (int(h[0:2], 16) / 255, int(h[2:4], 16) / 255, int(h[4:6], 16) / 255, a)

# 调色板（与 Figma 版保持一致）
C = dict(
    bg="#F7F9FC", title="#1C2942", text="#33343D", sub="#737D94", border="#C7D0DC",
    line="#808CA6", rel="#8C3373",
    L1="#DBF0FA", L2="#E0EBFC", L3="#E6F7E6", L4="#FFF5DB", L5="#F7E6EF",
    white="#FFFFFF", primary="#2167C7", red="#DB4040", redBg="#FFF0F0",
    orange="#E68C1F", orangeBg="#FFF6E0", green="#278C66", greenBg="#E6F7EE",
    purple="#734DB3", purpleBg="#F2EBFF", sys="#E6EFFE", sysB="#4D73B3",
    uc="#FFF8E6", ucB="#BF9433", actor="#334D73", ext="#9966CC",
)

def canvas(w, h, bg=C["bg"]):
    fig = plt.figure(figsize=(w / 100, h / 100), dpi=100)
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, w); ax.set_ylim(h, 0)
    ax.axis("off")
    ax.add_patch(Rectangle((0, 0), w, h, fc=hexc(bg), ec="none"))
    return fig, ax

def text(ax, s, x, y, size=12, bold=False, color=None, ha="left", va="center", w=None, lh=1.35, wrap=False, family=None, zorder=5):
    """在像素坐标画文字；返回 Text。wrap=True 且给定 w 时自动换行。"""
    color = color or C["text"]
    if wrap and w:
        s = wrap_text(s, w, size, bold)
    t = ax.text(x, y, s, fontproperties=(fpb if bold else (family or fp)), fontsize=size * 72 / 100,
                color=hexc(color), ha=ha, va=va, linespacing=lh, zorder=zorder)
    return t

def measure(s, size, bold=False):
    """估算文字宽度（像素）。"""
    w = 0
    for ch in s:
        w += size * (1.0 if ord(ch) > 0x2E80 else 0.55)
    return w

def wrap_text(s, maxw, size, bold=False):
    out = []
    for line in s.split("\n"):
        cur = ""
        for ch in line:
            if measure(cur + ch, size, bold) > maxw and cur:
                out.append(cur); cur = ch
            else:
                cur += ch
        out.append(cur)
    return "\n".join(out)

def box(ax, x, y, w, h, fc, ec=None, r=6, lw=1.0, alpha=1.0, z=1):
    p = FancyBboxPatch((x, y), w, h, boxstyle=f"round,pad=0,rounding_size={r}",
                       fc=hexc(fc, alpha), ec=hexc(ec or fc), lw=lw, zorder=z)
    ax.add_patch(p); return p

def label_box(ax, x, y, w, h, s, size=12, bold=True, fc=None, ec=None, color=None, r=6, lw=1.0, z=2, wrap=True):
    if fc is not None:
        box(ax, x, y, w, h, fc, ec, r, lw, z=z)
    text(ax, s, x + w / 2, y + h / 2, size, bold, color or C["text"], ha="center", va="center", w=(w - 16 if wrap else None), wrap=wrap, zorder=z + 1)

def line(ax, x1, y1, x2, y2, color=None, lw=1.2, dash=False, z=1):
    ax.plot([x1, x2], [y1, y2], color=hexc(color or C["line"]), lw=lw,
            ls=(0, (5, 4)) if dash else "-", zorder=z, solid_capstyle="round")

def arrow(ax, x1, y1, x2, y2, color=None, lw=1.3, dash=False, z=3, head=9):
    a = FancyArrowPatch((x1, y1), (x2, y2), arrowstyle=f"-|>,head_length={head/3},head_width={head/4.5}",
                        mutation_scale=1, color=hexc(color or C["line"]), lw=lw,
                        linestyle=(0, (5, 4)) if dash else "-", zorder=z, shrinkA=0, shrinkB=0)
    ax.add_patch(a)

def polyline(ax, pts, color=None, lw=1.2, dash=False, z=1):
    xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
    ax.plot(xs, ys, color=hexc(color or C["line"]), lw=lw, ls=(0, (5, 4)) if dash else "-", zorder=z, solid_capstyle="round", solid_joinstyle="round")

def diamond(ax, cx, cy, w, h, s, size=11, fc="#FBE6EF", ec=None, color=None, z=4):
    p = Polygon([(cx - w / 2, cy), (cx, cy - h / 2), (cx + w / 2, cy), (cx, cy + h / 2)],
                closed=True, fc=hexc(fc), ec=hexc(ec or C["rel"]), lw=1.1, zorder=z)
    ax.add_patch(p)
    text(ax, s, cx, cy, size, True, color or C["rel"], ha="center", va="center", zorder=z + 1)

def ellipse(ax, cx, cy, w, h, s, size=11, fc=None, ec=None, color=None, bold=True, dash=False, z=3, lw=1.1):
    e = Ellipse((cx, cy), w, h, fc=hexc(fc or C["sys"]), ec=hexc(ec or C["sysB"]), lw=lw, zorder=z,
                ls=(0, (5, 4)) if dash else "-")
    ax.add_patch(e)
    text(ax, s, cx, cy, size, bold, color or C["text"], ha="center", va="center", w=w - 14, wrap=True, zorder=z + 1)

def actor(ax, cx, cy, name, color=None, size=12, z=5):
    """火柴人：cy 为头顶。返回躯干中心 (cx, cy+34)。"""
    color = color or C["actor"]
    ax.add_patch(Ellipse((cx, cy + 8), 16, 16, fc=hexc(color), ec="none", zorder=z))
    line(ax, cx, cy + 16, cx, cy + 46, color, 1.6, z=z)
    line(ax, cx - 16, cy + 26, cx + 16, cy + 26, color, 1.6, z=z)
    line(ax, cx, cy + 46, cx - 14, cy + 68, color, 1.6, z=z)
    line(ax, cx, cy + 46, cx + 14, cy + 68, color, 1.6, z=z)
    text(ax, name, cx, cy + 84, size, True, C["text"], ha="center")
    return (cx, cy + 34)

def pill(ax, x, y, w, h, s, fc, color, size=10.5, z=6):
    box(ax, x, y, w, h, fc, fc, h / 2, z=z)
    text(ax, s, x + w / 2, y + h / 2, size, True, color, ha="center", zorder=z + 1)

def title(ax, w, s, sub=None, y=52, size=26, ssize=13):
    text(ax, s, w / 2, y, size, True, C["title"], ha="center")
    if sub:
        text(ax, sub, w / 2, y + 38, ssize, False, C["sub"], ha="center")

def save(fig, path):
    fig.savefig(path, dpi=200, facecolor=fig.get_facecolor())
    plt.close(fig)
