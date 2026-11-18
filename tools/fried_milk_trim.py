#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
炸牛奶贴图去白边（32×32）。

素材是从白底上抠出来的 RGBA，边缘留了一圈「半透明白」——在深色格里会看见发灰的白框。
做法：把所有 **半透明像素** 的 RGB 换成最近的不透明邻居的平均色（alpha 原样保留），
找不到不透明邻居的直接清成透明。这样边缘依然是柔和的，但不再发白。

用法：
    python tools/fried_milk_trim.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item", "fried_milk.png")


def main():
    img = Image.open(TEX).convert("RGBA")
    src = img.copy()
    px = img.load()
    sp = src.load()
    w, h = img.size

    for y in range(h):
        for x in range(w):
            r, g, b, a = sp[x, y]
            if a == 0 or a == 255:
                continue
            acc = [0, 0, 0]
            n = 0
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and sp[nx, ny][3] > 200:
                        acc[0] += sp[nx, ny][0]
                        acc[1] += sp[nx, ny][1]
                        acc[2] += sp[nx, ny][2]
                        n += 1
            if n == 0:
                px[x, y] = (0, 0, 0, 0)
            else:
                px[x, y] = (acc[0] // n, acc[1] // n, acc[2] // n, a)

    img.save(TEX)
    print("trimmed", os.path.relpath(TEX, ROOT))


if __name__ == "__main__":
    main()
