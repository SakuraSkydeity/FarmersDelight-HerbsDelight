#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
物品贴图 alpha 硬化（第 58 批）。

问题：白术及其后的十几张药材图是带软边的 32×32 素材（alpha 有 1~254 的过渡值，
多的有五百多个像素），放进物品栏就是一层灰蒙蒙的虚边 —— 和其他硬边图标摆在一起很怪。

做法：
  1. alpha ≤ 127 → 0，≥ 128 → 255（MC 物品要的是硬边）；
  2. 变实的那些像素，RGB 取周围已经是实心像素的平均色，避免原图半透明白边把颜色冲淡；
  3. 顺手删掉 1 像素的孤立点。

只动 `textures/item`（方块贴图有半透明是正常的，比如玻璃、网）。

用法：python tools/alpha_fix.py [--dry]
"""
import os
import sys
from collections import deque

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src/main/resources/assets/skydeityherbs/textures/item")


def fix(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    w, h = im.size
    src = [[px[x, y] for x in range(w)] for y in range(h)]
    changed = 0
    for y in range(h):
        for x in range(w):
            r, g, b, a = src[y][x]
            if a == 0 or a == 255:
                continue
            changed += 1
            if a < 128:
                px[x, y] = (0, 0, 0, 0)
                continue
            # 取周围实心像素的平均色
            acc = [0, 0, 0, 0]
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and src[ny][nx][3] == 255:
                        acc[0] += src[ny][nx][0]
                        acc[1] += src[ny][nx][1]
                        acc[2] += src[ny][nx][2]
                        acc[3] += 1
            if acc[3]:
                px[x, y] = (acc[0] // acc[3], acc[1] // acc[3], acc[2] // acc[3], 255)
            else:
                px[x, y] = (r, g, b, 255)

    # 孤立点
    for y in range(h):
        for x in range(w):
            if px[x, y][3] == 0:
                continue
            q = deque([(x, y)])
            seen = {(x, y)}
            while q:
                cx, cy = q.popleft()
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < w and 0 <= ny < h and (nx, ny) not in seen and px[nx, ny][3]:
                            seen.add((nx, ny))
                            q.append((nx, ny))
            if len(seen) == 1:
                px[x, y] = (0, 0, 0, 0)
    return im, changed


if __name__ == "__main__":
    dry = "--dry" in sys.argv
    for f in sorted(os.listdir(TEX)):
        if not f.endswith(".png"):
            continue
        path = os.path.join(TEX, f)
        im, n = fix(path)
        if n:
            if not dry:
                im.save(path)
            print(f"{f:40s} 硬化 {n} 像素")
