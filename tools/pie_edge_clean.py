#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
派切片：把「贴着轮廓的亮白像素」压回暖色（第 67 批）。

毛病：四块派的底边有一两格接近纯白 / 很浅的米白（`pie_clean.py` 只挖 `min ≥ 238` 的，
215~237 这一档留了下来），16 像素下一眼就是「酥皮上破了个白点」。

做法（只动贴边的亮像素，成片的奶油一个不动）：
  1. 找 `min ≥ 200` 且彩度 ≤ 48 的像素；
  2. 只看**四邻有透明或出界**的那些（贴着轮廓）；
  3. 取它 8 邻里「非亮、不透明」像素的平均色，直接换上去（再压 6% 亮度），
     奶油高光依旧是亮米色，但不会白到跳出来。

用法：python tools/pie_edge_clean.py
"""
import os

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


def is_bright(c):
    return c[3] > 0 and min(c[:3]) >= 200 and (max(c[:3]) - min(c[:3])) <= 48


def neighbour_color(px, x, y):
    """8 邻里非亮、不透明像素的平均色；没有就返回 None。"""
    total = [0, 0, 0]
    n = 0
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            if dx == 0 and dy == 0:
                continue
            nx, ny = x + dx, y + dy
            if not (0 <= nx < 16 and 0 <= ny < 16):
                continue
            c = px[nx, ny]
            if c[3] == 0 or is_bright(c):
                continue
            total[0] += c[0]
            total[1] += c[1]
            total[2] += c[2]
            n += 1
    return tuple(v // n for v in total) if n else None


def touches_outline(px, x, y):
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nx, ny = x + dx, y + dy
        if not (0 <= nx < 16 and 0 <= ny < 16) or px[nx, ny][3] == 0:
            return True
    return False


def warm(c):
    """把过白压成暖米白：红几乎不动、绿略降、蓝降最多。"""
    r, g, b = c[:3]
    return (min(255, int(r * 0.96)), int(g * 0.94), int(b * 0.86), 255)


def clean(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    changed = 0
    # ① 贴着轮廓的亮像素 → 邻域色（底边那一格白点）
    for y in range(16):
        for x in range(16):
            c = px[x, y]
            if not is_bright(c) or not touches_outline(px, x, y):
                continue
            near = neighbour_color(px, x, y)
            if near is None:
                continue
            px[x, y] = tuple(max(0, int(v * 0.94)) for v in near) + (255,)
            changed += 1
    # ② 剩下还「太白」的（min≥232 且几乎无彩）→ 暖米白；奶油仍是亮的，但不刺眼
    for y in range(16):
        for x in range(16):
            c = px[x, y]
            if c[3] == 0:
                continue
            if min(c[:3]) >= 232 and (max(c[:3]) - min(c[:3])) <= 24:
                px[x, y] = warm(c)
                changed += 1
    if changed:
        im.save(path)
    return changed


def main():
    for name in PIES:
        n = clean(os.path.join(TEX, name + ".png"))
        print(f"{name}: 改了 {n} 个像素")


if __name__ == "__main__":
    main()
