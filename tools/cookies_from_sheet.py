#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把参考图里的 12 张曲奇截出来、压到 16×16（硬边、零半透明）。

第 56 批：用户给的新参考图（`_ref/cookie_sheet4.jpg`，1536×1024，上 3 行 × 4 列共 12 块曲奇，
底是棋盘格 = 透明；下面那张雕花方块是晒网模型的参考，这里不用）。

这次的曲奇已经自带主题色糖霜，不用再换色，所以只做「抠图 + 缩放 + 硬化」：

  1. **抠图**：从四边泛洪，把「又亮又淡」的棋盘格（纯白 / 浅灰两色）冲掉；
     曲奇自己的白色花瓣不与四边连通，不会被挖洞。
  2. **归色**：不透明像素先中位切分量化到 16 色（不加抖动），整张图变成「色号图」。
  3. **缩放**：不取平均（平均会糊出一圈过渡色），而是对每个目标像素统计
     落在它里面的源像素**按面积加权投票**，票数最多的色号胜出 —— 边缘照样是硬的。
  4. **硬化**：曲奇的覆盖率 ≥ 50% 记不透明、否则透明，所以成品里半透明像素是 0。
  5. 居中放进 16×16（宽 14 px，四周至少留 1 px）。

用法：python tools/cookies_from_sheet.py
"""
import os
import sys
from collections import deque

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT = os.path.join(ROOT, "src/main/resources/assets/skydeityherbs/textures/item")
SHEET = os.path.join(HERE, "_ref", "cookie_sheet4.jpg")

# 12 格曲奇的外框（原图坐标，含留边）：行优先
BOXES = [
    (327, 24, 489, 164), (567, 26, 727, 168), (806, 25, 965, 168), (1046, 29, 1207, 169),
    (327, 196, 488, 336), (567, 195, 728, 336), (808, 195, 967, 335), (1046, 197, 1206, 335),
    (327, 361, 488, 501), (571, 362, 727, 502), (807, 361, 968, 501), (1047, 362, 1207, 504),
]

# 行优先 1~12 → 游戏里的曲奇（按颜色 / 药性对号）
TARGETS = [
    "honeysuckle_cookie",        # 1  绿糖霜 + 白花           → 金银花（白花配绿叶）
    "goji_cookie",               # 2  素饼 + 红果             → 枸杞（红果）
    "zisu_cookie",               # 3  紫糖霜 + 紫果           → 紫苏（紫）
    "fox_star_flower_cookie",    # 4  粉糖霜 + 粉花           → 狐星花（粉花）
    "tusizi_cookie",             # 5  金黄糖霜 + 黄花         → 菟丝子（金黄）
    "snow_lotus_cookie",         # 6  薄荷糖霜 + 白雏菊       → 天山雪莲（薄荷白花）
    "heshouwu_cookie",           # 7  褐糖霜 + 白浆果         → 何首乌（褐）
    "ambergris_cookie",          # 8  淡金糖霜 + 红果         → 龙涎香（蜜金）
    "qilinjie_cookie",            # 9  粉红糖霜 + 红果         → 麒麟竭（红树脂）
    "cranberry_cookie",          # 10 紫糖霜 + 蓝紫浆果       → 蔓越莓（蓝紫浆果）
    "renshen_cookie",            # 11 素饼 + 白果 + 红果      → 人参（象牙白）
    "yinyanghuo_cookie",         # 12 绿糖霜 + 黄花           → 淫羊藿（绿叶黄花）
]

TARGET_W = 14          # 成品最大宽度（四周至少留 1 px）
COLORS = 16            # 量化色数
PAD = 6                # 每格外框再放一点，保证四边都是棋盘格


def is_bg(p):
    """棋盘格：又亮又淡（纯白 / 浅灰两色，JPEG 会有 ±4 的噪）。"""
    return min(p) >= 214 and max(p) - min(p) <= 16


def cut_alpha(cell):
    """从四边泛洪抠掉棋盘格，返回每个源像素是否属于曲奇。"""
    w, h = cell.size
    px = cell.load()
    solid = [[True] * w for _ in range(h)]
    queue = deque()
    for x in range(w):
        for y in (0, h - 1):
            if is_bg(px[x, y]) and solid[y][x]:
                solid[y][x] = False
                queue.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            if is_bg(px[x, y]) and solid[y][x]:
                solid[y][x] = False
                queue.append((x, y))
    while queue:
        x, y = queue.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h and solid[ny][nx] and is_bg(px[nx, ny]):
                solid[ny][nx] = False
                queue.append((nx, ny))
    return solid


def quantize(cell, solid, colors=COLORS):
    """只拿曲奇自己的像素做中位切分，整格换成「色号图」。

    返回 (色号图, 调色板)：色号图的值 = 色号 + 1，0 表示透明（棋盘格）。
    """
    w, h = cell.size
    px = cell.load()
    art = Image.new("RGB", (w, h), (0, 0, 0))
    ap = art.load()
    for y in range(h):
        for x in range(w):
            if solid[y][x]:
                ap[x, y] = px[x, y]
    pal_img = art.quantize(colors=colors, method=Image.MEDIANCUT, dither=Image.Dither.NONE)
    pal = pal_img.load()
    raw = pal_img.getpalette()[:colors * 3]
    palette = [tuple(raw[i * 3:i * 3 + 3]) for i in range(colors)]
    labels = Image.new("L", (w, h), 0)
    lp = labels.load()
    for y in range(h):
        for x in range(w):
            if solid[y][x]:
                lp[x, y] = pal[x, y] + 1
    return labels, palette


def shrink(labels, palette, size):
    """按面积加权投票缩放：每个目标像素取「盖住面积最大的那个色号」，不取平均。"""
    w, h = size
    sw, sh = labels.size
    sx, sy = sw / w, sh / h
    lp = labels.load()
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    op = out.load()
    for y in range(h):
        for x in range(w):
            votes = {}
            cover = 0.0
            ya, yb = y * sy, (y + 1) * sy
            xa, xb = x * sx, (x + 1) * sx
            for j in range(int(ya), min(sh, int(yb) + 1)):
                ha = min(yb, j + 1) - max(ya, j)
                if ha <= 0:
                    continue
                for i in range(int(xa), min(sw, int(xb) + 1)):
                    wa = min(xb, i + 1) - max(xa, i)
                    lab = lp[i, j]
                    if wa <= 0 or lab == 0:
                        continue
                    a = ha * wa
                    cover += a
                    votes[lab] = votes.get(lab, 0.0) + a
            if cover / (sx * sy) < 0.5 or not votes:
                continue
            best = max(votes.items(), key=lambda kv: kv[1])[0]
            op[x, y] = palette[best - 1] + (255,)
    return out


def icon(cell):
    solid = cut_alpha(cell)
    labels, palette = quantize(cell, solid)

    xs = [x for row in solid for x, ok in enumerate(row) if ok]
    ys = [y for y, row in enumerate(solid) for ok in row if ok]
    bw, bh = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
    scale = TARGET_W / max(bw, bh)
    tw, th = max(1, round(bw * scale)), max(1, round(bh * scale))
    small = shrink(labels, palette, (tw, th))
    canvas = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    canvas.paste(small, ((16 - tw) // 2, (16 - th) // 2), small.split()[3])
    return canvas


def main():
    preview = "--preview" in sys.argv
    sheet = Image.open(SHEET).convert("RGB")
    sheet_out = Image.new("RGBA", (6 * 16 * 8, 2 * 16 * 8), (198, 198, 198, 255))
    for i, (x0, y0, x1, y1) in enumerate(BOXES):
        cell = sheet.crop((x0 - PAD, y0 - PAD, x1 + PAD, y1 + PAD))
        img = icon(cell)
        name = TARGETS[i]
        img.save(os.path.join(OUT, name + ".png"))
        alphas = {img.getpixel((x, y))[3] for y in range(16) for x in range(16)}
        print("wrote", name, "alpha:", sorted(alphas))
        if preview:
            sheet_out.alpha_composite(img.resize((128, 128), Image.NEAREST),
                                      ((i % 6) * 128, (i // 6) * 128))
    if preview:
        path = os.path.join(os.environ.get("TEMP", "."), "cookies_preview.png")
        sheet_out.convert("RGB").save(path)
        print("preview", path)


if __name__ == "__main__":
    main()
