#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
石臼三张贴图修整：去褐线 / 重画臼膛 / 侧面改鎏金（第 69 批）。

毛病：
  - `stone_mortar_gold.png`（口沿顶 / 底面）铺满对角褐色条纹，看着像木纹；
  - `stone_mortar_basin.png`（臼膛底）是一圈一圈的靶环 + 深色霉点；
  - `stone_mortar_side.png`（侧面）是脏褐色 + 青斑，跟整体鎏金不搭。

做法（三张整张确定性重画，可重跑，只用鎏金五档色）：
  gold  = 上下深一档、中间亮金的干净渐变带；
  basin = 臼膛由外向内自然加深（碗底投影），只留细噪点；
  side  = 鎏金横带：边棱深金、板身亮金带竖向高光丝。
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/block")

GLOW = (0xFF, 0xF0, 0xAA)   # 最亮金
GOLD = (0xEE, 0xC8, 0x68)   # 亮金
MID = (0xCE, 0x9E, 0x40)    # 中金
DARK = (0xA0, 0x72, 0x2A)   # 深金
DEEP = (0x70, 0x4C, 0x1E)   # 底金

GOLD_P = os.path.join(TEX, "stone_mortar_gold.png")
BASIN_P = os.path.join(TEX, "stone_mortar_basin.png")
SIDE_P = os.path.join(TEX, "stone_mortar_side.png")


def jit(x, y, n):
    """确定性抖动种子（异或哈希，避免乘加哈希排出的对角纹）。"""
    return ((x * 73856093) ^ (y * 19349663) ^ (n * 83492791)) % 97


def new_img():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def redraw_gold():
    im = new_img()
    px = im.load()
    for y in range(16):
        for x in range(16):
            # 70 批口径：更鎏金、更干净 —— 只留一档暗棱 + 一档稀疏高光，不做碎点
            if y == 0 or y == 15:
                c = MID                                        # 最外 1px 暗棱
            elif y == 1 or y == 14:
                c = GOLD
            else:
                c = GLOW if jit(x, y, 3) % 9 == 0 else GOLD    # 亮金板身 + 稀疏高光
            px[x, y] = c + (255,)
    im.save(GOLD_P)


def redraw_basin():
    im = new_img()
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 2.2:
                c = DARK                                        # 碗底投影
            elif d < 3.6:
                c = DARK if jit(x, y, 4) % 5 == 0 else MID      # 过渡带只带少量深点
            elif d < 5.2:
                c = MID if jit(x, y, 5) % 6 == 0 else GOLD
            else:
                c = GOLD if jit(x, y, 6) % 6 else MID
            px[x, y] = c + (255,)
    im.save(BASIN_P)


def redraw_side():
    im = new_img()
    px = im.load()
    for y in range(16):
        for x in range(16):
            if y == 0 or y == 15:
                c = DARK                                        # 上下棱
            elif y == 1 or y == 14:
                c = MID
            elif y == 2 or y == 13:
                c = MID if jit(x, y, 7) % 4 else GOLD
            else:
                r = jit(x, y, 8)
                # 板身亮金 + 竖向高光丝（鎏金的流光）
                if x % 4 == 0 and r % 3 != 2:
                    c = GLOW if r % 7 == 0 else GOLD
                else:
                    c = GOLD if r % 5 else MID
            px[x, y] = c + (255,)
    im.save(SIDE_P)


# ---- 70 批口径：主体鎏金、点缀粉紫 ------------------------------------------------
# carved 的上半雕花带（斜格暗纹 / 回纹）与 parts 的杵头雕花笔画改粉紫；
# carved 下沿的圈足深金带、parts 的中段深褐漆木柄是**主体**，保持原样。可重跑。

ACCENT = os.path.join(TEX, "stone_mortar_carved.png")
ACCENT2 = os.path.join(TEX, "stone_mortar_parts.png")

# 各自「雕花点缀区」的行范围（之下是圈足 / 木柄，不动）
ACCENT_ROWS = {
    ACCENT: range(0, 12),    # carved：0~11 行是斜格暗纹 + 乳钉；12~15 是圈足深金带
    ACCENT2: range(0, 6),    # parts：0~5 行是杵头雕花；6 行以下是深褐漆木柄 + 金钉
}


def gold_body(c):
    """亮金板身：FFF0AA / EEC868 一档（CE9E40 中金棱不算）。"""
    r, g, b = c[0], c[1], c[2]
    return r >= 0xE8 and (r - b) >= 60


def to_accent(c):
    """深棕笔画 → 粉紫：色相 293°、饱和 0.42、明度不动。"""
    import colorsys
    r, g, b, a = c
    if a == 0:
        return None
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    if gold_body(c) or v > 0.78:
        return None
    r2, g2, b2 = colorsys.hsv_to_rgb(293 / 360.0, 0.42, v)
    return (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)


def recolor_accents():
    for path, rows in ACCENT_ROWS.items():
        im = Image.open(path).convert("RGBA")
        px = im.load()
        changed = 0
        for y in rows:
            for x in range(16):
                new = to_accent(px[x, y])
                if new is not None:
                    px[x, y] = new
                    changed += 1
        im.save(path)
        print(f"{os.path.basename(path)}: 点缀改粉紫 {changed} 个像素（行 {rows.start}~{rows.stop - 1}）")


if __name__ == "__main__":
    redraw_gold()
    redraw_basin()
    redraw_side()
    recolor_accents()
    print("stone_mortar gold / basin / side 重画完成，carved / parts 点缀已改粉紫")
