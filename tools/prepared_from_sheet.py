#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
19 味炮制品（11 片 + 8 粉）的贴图重做 —— 第 57 批：清掉白边 / 白色杂点。

参考图还是第 54 批那张（`clipboard-2026-11-26T15-28-59-289Z-102cb261.jpg`，3 行 × 6 + 第 4 行前 2，
其中一张绿叶是多画的、没用上）。老流程的毛病是：白底是 JPEG，边缘半像素没被泛洪吃掉，
缩到 16 之后就成了「一圈白边 + 零星白点」。

这次的流程：
  1. **紧一点的泛洪**：背景判据收到 min ≥ 232 且彩度 ≤ 18，先把真正发白的边吃掉；
  2. **预乘 alpha 再缩**：透明像素的颜色不参与平均，边缘不会混进白；
  3. **清边**：贴着透明的像素里，凡是「亮 + 淡」（min ≥ 225 且彩度 ≤ 26）的一律挖掉，
     重复两遍 —— 奶白药片自己的高光在里侧，不会被误伤；
  4. **清杂点**：去掉 1 像素的孤立块；
  5. 14 色中位切分量化，alpha 二值化，居中放进 16×16。

格子 → 文件名按参考图的顺序写死（MAPPING）：前 3 行 18 格 + 第 4 行头一格，
第 2 行第 3 格（cell14）是那张多画的绿叶 —— 它给天山雪莲干用（见 tools/snow_lotus_dried.py），
这里跳过。

用法：python tools/prepared_from_sheet.py
"""
import os
import sys
from collections import deque

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT = os.path.join(ROOT, "src/main/resources/assets/skydeityherbs/textures/item")
SHEET = os.path.join(os.path.expanduser("~"), ".workbuddy", "clipboard-images",
                     "clipboard-2026-11-26T15-28-59-289Z-102cb261.jpg")

PAD = 8


def is_bg(p):
    return min(p) >= 232 and max(p) - min(p) <= 18


def cells(sheet):
    """把参考图上的图形按连通域切出来（白底 + 图表留白都算背景）。"""
    w, h = sheet.size
    px = sheet.load()
    seen = [[False] * w for _ in range(h)]
    boxes = []
    for y in range(h):
        for x in range(w):
            if seen[y][x] or is_bg(px[x, y]):
                continue
            q = deque([(x, y)])
            seen[y][x] = True
            xs, ys, n = [x], [y], 0
            while q:
                cx, cy = q.popleft()
                n += 1
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < w and 0 <= ny < h and not seen[ny][nx] and not is_bg(px[nx, ny]):
                            seen[ny][nx] = True
                            q.append((nx, ny))
                            xs.append(nx)
                            ys.append(ny)
            if n > 1500:
                boxes.append((min(xs), min(ys), max(xs), max(ys), n))
    boxes.sort(key=lambda b: (round(b[1] / 120), b[0]))
    return boxes


def cut(sheet, box):
    x0, y0, x1, y1, _ = box
    pad = PAD
    crop = sheet.crop((max(0, x0 - pad), max(0, y0 - pad),
                       min(sheet.width, x1 + pad), min(sheet.height, y1 + pad))).convert("RGB")
    w, h = crop.size
    marked = crop.copy()
    for seed in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        ImageDraw.floodfill(marked, seed, (255, 0, 255), thresh=40)
    mask = Image.new("L", (w, h), 255)
    mp = mask.load()
    mk = marked.load()
    for y in range(h):
        for x in range(w):
            if mk[x, y] == (255, 0, 255):
                mp[x, y] = 0
    return crop, mask


def shrink(icon, mask, size=14):
    w, h = icon.size
    src, mk = icon.load(), mask.load()
    pre = Image.new("RGB", (w, h), (0, 0, 0))
    pp = pre.load()
    for y in range(h):
        for x in range(w):
            r, g, b = src[x, y]
            a = mk[x, y] / 255.0
            pp[x, y] = (round(r * a), round(g * a), round(b * a))
    small = pre.resize((size, size), Image.BOX)
    smask = mask.resize((size, size), Image.BOX)
    sp, sk = small.load(), smask.load()
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    op = out.load()
    for y in range(size):
        for x in range(size):
            a = sk[x, y]
            if a < 128:
                continue
            af = a / 255.0
            r, g, b = sp[x, y]
            op[x, y] = (min(255, round(r / af)), min(255, round(g / af)), min(255, round(b / af)), 255)
    canvas = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    canvas.alpha_composite(out, ((16 - size) // 2, (16 - size) // 2))
    return canvas


def light(p):
    return min(p[:3]) >= 225 and max(p[:3]) - min(p[:3]) <= 26


def clean(im):
    """贴着透明的亮淡像素挖掉（两遍）→ 删 1 像素孤立块。"""
    px = im.load()
    for _ in range(2):
        kill = []
        for y in range(16):
            for x in range(16):
                c = px[x, y]
                if c[3] == 0 or not light(c):
                    continue
                nb = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
                if any(not (0 <= nx < 16 and 0 <= ny < 16) or px[nx, ny][3] == 0 for nx, ny in nb):
                    kill.append((x, y))
        for x, y in kill:
            px[x, y] = (0, 0, 0, 0)
    # 孤立块：整个连通块只有 1 像素
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0:
                continue
            q = deque([(x, y)])
            seen = {(x, y)}
            while q:
                cx, cy = q.popleft()
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in seen and px[nx, ny][3]:
                            seen.add((nx, ny))
                            q.append((nx, ny))
            if len(seen) == 1:
                px[x, y] = (0, 0, 0, 0)
    return im


def quantize(im, colors=14):
    alpha = im.getchannel("A")
    rgb = im.convert("RGB").quantize(colors=colors, method=Image.MEDIANCUT,
                                     dither=Image.Dither.NONE).convert("RGB")
    rgb.putalpha(alpha)
    return rgb


# cell 序号 → 贴图文件名；None = 不用那一格
MAPPING = [
    "renshen_slice",        # 00 人参（褐根 + 绿芽）
    "astragalus_slice",     # 01 黄芪（米白薄片）
    "baizhu_slice",         # 02 白术（米黄条）
    "danggui_slice",        # 03 当归（棕褐片）
    "heshouwu_slice",       # 04 何首乌（深褐块）
    "wutou_fuzi_slice",     # 05 乌头附子（黑褐根 + 绿芽）
    "roucongrong_slice",    # 06 肉苁蓉（浅褐片）
    "fuling_slice",         # 07 茯苓（奶白块）
    "qilinjie_powder",      # 08 麒麟竭（暗红树脂粒）
    "jixueteng_slice",      # 09 鸡血藤（红褐条）
    "lingzhi_slice",        # 10 灵芝（红褐菌盖）
    "honeysuckle_powder",   # 11 金银花（白花 + 绿叶）
    "zisu_powder",          # 12 紫苏（绿叶）
    "yinyanghuo_powder",    # 13 淫羊藿（紫叶）
    None,                   # 14 多画的那张绿叶 → 雪莲干用
    "goji_powder",          # 15 枸杞（红果 + 叶）
    "tusizi_powder",        # 16 菟丝子（金黄籽）
    "cranberry_powder",     # 17 蔓越莓（红果 + 叶）
    "musk_powder",          # 18 麝香（米褐团）
    "ambergris_slice",      # 19 龙涎香（灰白蜡块）
]


def main():
    sheet = Image.open(SHEET).convert("RGB")
    boxes = cells(sheet)
    print("剪出", len(boxes), "格")

    previews = []
    for box in boxes:
        icon, mask = cut(sheet, box)
        previews.append(shrink(icon, mask))

    if len(previews) < len(MAPPING):
        sys.exit("参考图只切出 %d 格，少于 MAPPING 的 %d" % (len(previews), len(MAPPING)))

    for i, name in enumerate(MAPPING):
        if name is None:
            print("格%02d -> 跳过（多画的绿叶）" % i)
            continue
        img = quantize(previews[i])
        clean(img)
        img = quantize(img)
        img.save(os.path.join(OUT, name + ".png"))
        print("格%02d -> %s" % (i, name))


if __name__ == "__main__":
    main()
