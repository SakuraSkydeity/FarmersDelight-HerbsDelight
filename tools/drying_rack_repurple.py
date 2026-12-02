#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
晒网蓝 → 粉紫、金铜 → 紫粉（69 / 70 批）。

69：网面 `drying_rack_net.png` 与角牌 `drying_rack_plaque.png` 的蓝改成粉紫（色相锁 293°）。
70：**整套金铜部件全部换成玄枢锅的紫粉** —— 凡是「金主导」的像素（r ≥ b + 8）都按明度映到
锅的紫罗兰色阶：亮金 → 近白粉（FFECF8 一档）、中金 → B986CA / DFADE0 一带、深金 → 3C2852 一带；
明度不动、饱和度收进锅的 0.20~0.52。已转成紫的像素（r > b）不会被第二道再碰，可重跑。
"""
import colorsys
import glob
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/block")

BLUE_FILES = ["drying_rack_net.png", "drying_rack_plaque.png"]

HUE = 293 / 360.0
SAT_MIN, SAT_MAX = 0.32, 0.50
GOLD_SAT_MIN, GOLD_SAT_MAX = 0.20, 0.52


def repurple(c):
    """蓝 → 粉紫（69）：色相锁 293°，饱和收进 0.32~0.50，明度不动。"""
    r, g, b, a = c
    if a == 0 or b <= r + 8:
        return None
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    s = min(SAT_MAX, max(SAT_MIN, s))
    r2, g2, b2 = colorsys.hsv_to_rgb(HUE, s, v)
    return (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)


def gold_to_violet(c):
    """金铜 → 紫粉（70）：金主导（r ≥ b + 8）的像素映进锅的紫罗兰色阶。"""
    r, g, b, a = c
    if a == 0 or b > r + 8 or r < 60:
        return None
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    if not (0.05 <= h <= 0.17):          # 只动金 / 橙棕族（hue 18~61°）
        return None
    s = min(GOLD_SAT_MAX, max(GOLD_SAT_MIN, 0.55 - 0.28 * v))
    r2, g2, b2 = colorsys.hsv_to_rgb(HUE, s, v)
    return (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)


def run(fn, files, label):
    for name in files:
        path = os.path.join(TEX, name)
        im = Image.open(path).convert("RGBA")
        px = im.load()
        changed = 0
        for y in range(im.height):
            for x in range(im.width):
                new = fn(px[x, y])
                if new is not None:
                    px[x, y] = new
                    changed += 1
        im.save(path)
        print(f"{label} {name}: 改了 {changed} 个像素")


def main():
    run(repurple, BLUE_FILES, "蓝→粉紫")
    all_rack = sorted(os.path.basename(p)
                      for p in glob.glob(os.path.join(TEX, "drying_rack_*.png")))
    run(gold_to_violet, all_rack, "金铜→紫粉")


if __name__ == "__main__":
    main()
