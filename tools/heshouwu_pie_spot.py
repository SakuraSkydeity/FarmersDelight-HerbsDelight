#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
何首乌派切片：清掉右下角那粒浅灰白杂点（第 68 批）。

毛病：`item/heshouwu_pie_slice.png` 第 11 行右端 (12, 11) 有一粒 `#D4C0B1`
（浅灰粉白，min≥177、彩度≤40），卡在酥皮橙色轮廓边上，16 像素下就是
「底边上多了块浅白的碎屑」。`pie_edge_clean.py` 的 `min ≥ 200` 档够不到它。

做法（可重跑，清完自动不再命中）：
  找「min ≥ 160、彩度 ≤ 40、贴着轮廓、且 8 邻里以暖棕色为主」的像素，
  取 8 邻里非亮、不透明像素的平均色，再压 6% 亮度换上去。

用法：python tools/heshouwu_pie_spot.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/item")
PATH = os.path.join(TEX, "heshouwu_pie_slice.png")


def is_bright(c):
    return c[3] > 0 and min(c[:3]) >= 200 and (max(c[:3]) - min(c[:3])) <= 48


def is_stray(c):
    """浅灰白：够亮、彩度低，又不在 pie_edge_clean 的 min≥200 档里。"""
    return c[3] > 0 and min(c[:3]) >= 160 and (max(c[:3]) - min(c[:3])) <= 40


def touches_outline(px, x, y):
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nx, ny = x + dx, y + dy
        if not (0 <= nx < 16 and 0 <= ny < 16) or px[nx, ny][3] == 0:
            return True
    return False


def neighbour_color(px, x, y):
    """8 邻里非浅白、不透明像素的平均色；没有就返回 None。"""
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
            if c[3] == 0 or is_stray(c) or is_bright(c):
                continue
            total[0] += c[0]
            total[1] += c[1]
            total[2] += c[2]
            n += 1
    return tuple(v // n for v in total) if n else None


def clean():
    im = Image.open(PATH).convert("RGBA")
    px = im.load()
    changed = 0
    for y in range(16):
        for x in range(16):
            c = px[x, y]
            if not is_stray(c) or not touches_outline(px, x, y):
                continue
            near = neighbour_color(px, x, y)
            if near is None:
                continue
            px[x, y] = tuple(max(0, int(v * 0.94)) for v in near) + (255,)
            changed += 1
    if changed:
        im.save(PATH)
    print(f"heshouwu_pie_slice: 改了 {changed} 个像素")


if __name__ == "__main__":
    clean()
