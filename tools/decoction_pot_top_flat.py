#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
砂锅顶面去圆（第 69 批）。

毛病：锅盖 `decoction_pot_lid.png` 画了一整圈白色圆环纹章（圆心正对盖钮），
16 像素下的「圆」又大又抢眼；`decoction_pot_top.png`（口沿顶面）也带一圈碎白点。

做法（整张确定性重画，可重跑）：
  盖面 = 淡紫底 + 内嵌 2px 的白色方线框 + 中央一块更亮的方面板 + 盖钮座（深色 4×4 方座）；
  口沿顶面 = 深紫底 + 零星 60427C 噪点。全程只有方与渐变，不再有任何圆形。
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/block")

LID = os.path.join(TEX, "decoction_pot_lid.png")
TOP = os.path.join(TEX, "decoction_pot_top.png")

# 玄枢锅现用色
BASE = (0xCB, 0x97, 0xD4)      # 盖面底
PLATE = (0xEC, 0xC4, 0xF0)     # 中央亮面板
LINE = (0xFF, 0xEC, 0xF8)      # 白色方线框
SEAT_DK = (0x3C, 0x28, 0x52)   # 钮座深芯
SEAT_MID = (0x60, 0x42, 0x7C)  # 钮座外圈
FIELD = (0x3C, 0x28, 0x52)     # 口沿底
NIB = (0x60, 0x42, 0x7C)       # 口沿噪点


def redraw_lid():
    im = Image.new("RGBA", (16, 16), BASE + (255,))
    px = im.load()
    # 内嵌 2px 的白色方线框（2..13）
    for i in range(2, 14):
        for a, b in ((i, 2), (i, 13), (2, i), (13, i)):
            px[a, b] = LINE + (255,)
    # 中央亮面板（4..11）
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = PLATE + (255,)
    # 盖钮座：外圈 60427C 的 4×4、深芯 3C2852 的 2×2（模型盖钮压在上面）
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = SEAT_MID + (255,)
    for y in range(7, 9):
        for x in range(7, 9):
            px[x, y] = SEAT_DK + (255,)
    im.save(LID)


def redraw_top():
    im = Image.new("RGBA", (16, 16), FIELD + (255,))
    px = im.load()
    # 稀疏噪点（确定性，散而不成圈）
    for y in range(16):
        for x in range(16):
            if (x * 31 + y * 17) % 13 == 0:
                px[x, y] = NIB + (255,)
    im.save(TOP)


if __name__ == "__main__":
    redraw_lid()
    redraw_top()
    print("decoction_pot_lid / decoction_pot_top 重画完成（无圆）")
