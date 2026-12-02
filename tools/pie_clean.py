#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
派切片：清掉「发白的像素」（第 57 批）。

毛病：几张贴图里有一两块接近纯白的像素（`min ≥ 240`），16 像素下看着像饼上破了两个洞。
做法：
  1. 贴着透明的亮白像素直接挖掉（那是白底没抠干净的边）；
  2. 其余的按 6% 混进这派自己的主色（取图里最艳的那一档），再压 4% 亮度 ——
     奶油还是奶油，但不会白到跳出来；
  3. 不做量化，其余像素一个不动。

用法：python tools/pie_clean.py
"""
import os
from collections import Counter

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/item")

PIES = [
    "fox_star_flower_pie_slice",
    "renshen_lingzhi_pie_slice",
    "yinyanghuo_pie_slice",
    "danggui_sweet_berry_pie_slice",
    "heshouwu_pie_slice",
    "zisu_pie_slice",
    "snow_lotus_pie_slice",
]


def main_color(px):
    """这派的主色：取饱和度最高、出现最多的那一档（馅料色）。"""
    cnt = Counter()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a < 255:
                continue
            if max(r, g, b) - min(r, g, b) > 60:
                cnt[(r, g, b)] += 1
    return cnt.most_common(1)[0][0] if cnt else (200, 160, 120)


def clean(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    tint = main_color(px)
    changed = 0
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0 or min(r, g, b) < 238:
                continue
            nb = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if any(not (0 <= nx < 16 and 0 <= ny < 16) or px[nx, ny][3] == 0 for nx, ny in nb):
                px[x, y] = (0, 0, 0, 0)
                changed += 1
                continue
            px[x, y] = (max(0, int((r * 0.96 + tint[0] * 0.06))),
                        max(0, int((g * 0.96 + tint[1] * 0.06))),
                        max(0, int((b * 0.96 + tint[2] * 0.06))), 255)
            changed += 1
    im.save(path)
    return changed, tint


if __name__ == "__main__":
    for pie in PIES:
        n, tint = clean(os.path.join(TEX, pie + ".png"))
        print(f"{pie:32s} 处理 {n} 像素（主色 {tint}）")
