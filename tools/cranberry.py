#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
蔓越莓（{@code cranberry}）的 32×32 物品贴图。

画法与项目里其它果实一致：深色描边 + 左上一块亮面 + 右下压暗；
蔓越莓本体比枸杞更圆、更暗（深洋红偏紫），顶上带一小撮萼片，左上一小枝叶子做点缀。

用法：
    python tools/cranberry.py
"""
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

OUTLINE = (58, 10, 24)
DEEP = (104, 16, 40)
BODY = (158, 26, 54)
LIT = (198, 44, 68)
HI = (236, 96, 108)

STEM = (92, 54, 30)
STEM_HI = (136, 92, 52)
LEAF_OUT = (26, 62, 24)
LEAF_DARK = (62, 118, 44)
LEAF_MID = (96, 158, 58)
LEAF_LIT = (128, 182, 74)

# 三颗浆果：(圆心 x, y, 半径)
BERRIES = [(10.5, 20.0, 7.0), (22.0, 17.5, 6.2), (19.5, 26.5, 5.4)]

W = H = 32


def berry(px, cx, cy, r):
    for y in range(H):
        for x in range(W):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d > r:
                continue
            if d > r - 1.0:
                px[x, y] = OUTLINE + (255,)
                continue
            # 光从左上来：左上提亮、右下压暗
            t = (dx + dy) / (r * 2.0)
            if t < -0.30 and math.hypot(dx + r * 0.34, dy + r * 0.34) < r * 0.42:
                px[x, y] = HI + (255,)
            elif t < -0.05:
                px[x, y] = LIT + (255,)
            elif t < 0.34:
                px[x, y] = BODY + (255,)
            else:
                px[x, y] = DEEP + (255,)


def calyx(px, cx, cy):
    """浆果顶上那撮小萼片：一个深色小十字 + 中心一点亮。"""
    x0, y0 = int(cx), int(cy)
    for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
        if 0 <= x0 + dx < W and 0 <= y0 + dy < H:
            px[x0 + dx, y0 + dy] = OUTLINE + (255,)
    px[x0, y0] = STEM_HI + (255,)


def leaf(px, x0, y0, x1, y1, half_w):
    """一片斜放的叶子：沿轴取椭圆，边缘描边、中间一道浅色叶脉。"""
    ax, ay = x1 - x0, y1 - y0
    length = math.hypot(ax, ay)
    ux, uy = ax / length, ay / length
    for y in range(H):
        for x in range(W):
            dx, dy = x + 0.5 - x0, y + 0.5 - y0
            u = (dx * ux + dy * uy) / length
            v = -dx * uy + dy * ux
            if not 0.0 <= u <= 1.0:
                continue
            hw = half_w * math.sin(math.pi * (0.18 + 0.74 * u)) + 0.6
            if abs(v) > hw:
                continue
            if abs(v) > hw - 1.1:
                px[x, y] = LEAF_OUT + (255,)
            elif abs(v) < 1.0:
                px[x, y] = LEAF_LIT + (255,)
            elif v < 0:
                px[x, y] = LEAF_MID + (255,)
            else:
                px[x, y] = LEAF_DARK + (255,)


def main():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()

    # 枝条（先画，会被浆果压住一部分）
    for (x, y) in [(13, 12), (13, 11), (14, 10), (14, 9), (15, 8), (15, 7),
                   (16, 6), (17, 6), (18, 5), (19, 5), (20, 5)]:
        px[x, y] = STEM + (255,)
    px[14, 10] = STEM_HI + (255,)
    px[15, 8] = STEM_HI + (255,)

    leaf(px, 13, 8, 4, 2, 3.0)
    leaf(px, 16, 7, 26, 2, 3.0)
    leaf(px, 15, 9, 9, 12, 2.4)

    for (cx, cy, r) in BERRIES:
        berry(px, cx, cy, r)

    calyx(px, 22, 11)
    calyx(px, 19.5, 21.5)

    img.save(os.path.join(OUT, "cranberry.png"))
    print("wrote cranberry.png")


if __name__ == "__main__":
    main()
