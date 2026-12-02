#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
玄枢柜贴图整体调色：从「偏红偏暗的梅子紫」挪到玄枢锅的紫罗兰色系（第 68 批）。

毛病：柜子的木色（`herb_cabinet_front/side/top/plinth`）色相都在 310~323°（红紫、
梅子色），明度也压得比锅低一截；锅身（`xuanshu_pot_*`）是 268~300° 的紫罗兰，
亮部 0.88V。摆在一起柜子显得发红发闷。

做法（可重跑，跑第二遍不会再变）：
  只动紫红系的木色 —— 色相 -30°（310~323° → 280~293°，正好落进锅的紫罗兰带）、
  饱和 ×1.08、明度 ×1.2+0.08（往锅的亮部抬一档）；
  金铜件（色相 30~75°）一个不动，star 色例照旧。

用法：python tools/herb_cabinet_recolor.py
"""
import colorsys
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/block")

FILES = [
    "herb_cabinet_front.png",
    "herb_cabinet_side.png",
    "herb_cabinet_top.png",
    "herb_cabinet_plinth.png",
]

HUE_SHIFT = -30 / 360.0     # 红紫 → 紫罗兰
SAT_MUL = 1.08
VAL_MUL = 1.2
VAL_ADD = 0.08


def is_gold(h, s):
    """金铜件不动（黄~橙黄，且饱和度拿得出手）。"""
    return 30 / 360.0 <= h <= 75 / 360.0 and s >= 0.25


def recolor(c):
    r, g, b = c[0] / 255.0, c[1] / 255.0, c[2] / 255.0
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    if is_gold(h, s):
        return None
    h = (h + HUE_SHIFT) % 1.0
    s = min(1.0, s * SAT_MUL)
    v = min(1.0, v * VAL_MUL + VAL_ADD)
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    return (round(r * 255), round(g * 255), round(b * 255), c[3])


def main():
    for name in FILES:
        path = os.path.join(TEX, name)
        im = Image.open(path).convert("RGBA")
        px = im.load()
        changed = 0
        for y in range(im.height):
            for x in range(im.width):
                c = px[x, y]
                if c[3] == 0:
                    continue
                new = recolor(c)
                if new is not None:
                    px[x, y] = new
                    changed += 1
        im.save(path)
        print(f"{name}: 改了 {changed} 个像素")


if __name__ == "__main__":
    main()
