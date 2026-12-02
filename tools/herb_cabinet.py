#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
中药储物柜（herb_cabinet）的贴图（第 62 批，全部 16×16、整张不透明）。

配色：**紫檀木 + 鎏金**，跟玄枢晒网 / 研钵同一套金，柜体换成暗紫檀，摆在厨房设备里是一套。

产出：
    block/herb_cabinet_side.png     柜体侧板：竖向紫檀木纹 + 两道横向分格凹槽
    block/herb_cabinet_front.png    双开门：门缝在正中，两半各取 [0,0,8,16] / [8,0,16,16]
    block/herb_cabinet_top.png      顶板 / 顶檐：横向木纹 + 四边框
    block/herb_cabinet_gold.png     鎏金面（把手 / 铭牌 / 包角）
    block/herb_cabinet_plinth.png   底座：深一档的横纹木

用法：
    python tools/herb_cabinet.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "block")

# ---- 紫檀（亮 → 暗）。第 65 批整体提亮约 35：原来太暗，放下像一块黑木头 ----
W_HI = (178, 126, 158)
W_L = (152, 102, 134)
W_M = (122, 76, 106)
W_D = (96, 58, 88)
W_D2 = (70, 40, 66)
W_EDGE = (48, 24, 44)

# ---- 鎏金（与研钵 / 晒网同一套）----
G_HI = (255, 240, 170)
G_L = (238, 200, 104)
G_M = (206, 158, 64)
G_D = (160, 114, 42)
G_D2 = (112, 76, 30)


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 255))


def noise(x, y, seed):
    """0~99 的定点噪声：同一坐标永远同一个值，重跑脚本结果一致。"""
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return (n ^ (n >> 16)) % 100


def put(px, x, y, color):
    if 0 <= x < 16 and 0 <= y < 16:
        px[x, y] = color + (255,)


def side():
    """侧板：竖向木纹，左亮右暗；两道横向分格缝（上沿受光、下沿压深）。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 7)
            if x <= 1:
                base = W_L
            elif x >= 14:
                base = W_D
            else:
                base = W_M
            if n > 88:
                base = W_D if x > 6 else W_L
            elif n < 9:
                base = W_L if x < 10 else W_M
            put(px, x, y, base)
    # 竖向木纹：每隔 3 列压一道细线，但不要压满整列（像木头不是砖）
    for x in (4, 8, 11):
        for y in range(16):
            if noise(x, y, 13) > 22:
                c = px[x, y][:3]
                put(px, x, y, tuple(max(0, v - 8) for v in c))
    # 两道分格缝
    for x in range(16):
        put(px, x, 5, W_L if x < 12 else W_M)
        put(px, x, 6, W_D2)
        put(px, x, 10, W_L if x < 12 else W_M)
        put(px, x, 11, W_D2)
    # 左右边缘
    for y in range(16):
        put(px, 0, y, W_HI)
        put(px, 15, y, W_EDGE)
    return img


def front():
    """双开门：整张 16 宽 = 左门 0..7 + 右门 8..15，门缝在中间。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 31)
            base = W_M if n < 82 else W_L
            put(px, x, y, base)

    # 门缝：两列最深
    for y in range(16):
        put(px, 7, y, W_EDGE)
        put(px, 8, y, W_D2)

    # 每半扇的外框（外侧亮、内侧暗）
    for y in range(16):
        put(px, 0, y, W_HI)
        put(px, 1, y, W_L)
        put(px, 6, y, W_D)
        put(px, 9, y, W_D)
        put(px, 14, y, W_L)
        put(px, 15, y, W_D)
    for x in range(16):
        put(px, x, 0, W_HI)
        put(px, x, 1, W_L)
        put(px, x, 14, W_D)
        put(px, x, 15, W_EDGE)

    # 每半扇的凹槽内框（比门板深一档，做出「门芯是凹进去的」）
    for x in (2, 3, 4, 5, 10, 11, 12, 13):
        put(px, x, 2, W_D2)
        put(px, x, 13, W_D2)
    for y in range(2, 14):
        put(px, 2, y, W_D2)
        put(px, 5, y, W_D2)
        put(px, 10, y, W_D2)
        put(px, 13, y, W_D2)

    # 门芯的菱形浮雕（金线）：左半中心 x=3.5 / 右半 x=11.5，纵中心 y=7.5
    for cx in (3, 11):
        diamond = (
            (0, -3), (0, -2), (0, -1), (0, 0), (0, 1), (0, 2), (0, 3),
            (-1, -1), (-1, 0), (-1, 1), (1, -1), (1, 0), (1, 1),
        )
        for dx, dy in diamond:
            put(px, cx + dx, 7 + dy, G_M if (dx + dy) % 2 else G_L)
        # 菱形芯：压深一格，像錾进去的
        put(px, cx, 7, G_D2)

    # 门芯四角的铜钉
    for x, y in ((3, 3), (5, 3), (3, 12), (5, 12), (11, 3), (13, 3), (11, 12), (13, 12)):
        put(px, x, y, G_L if x % 2 else G_M)
    return img


def top():
    """顶板：横向木纹、四边框，左上受光。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 19)
            base = W_L if y < 8 else W_M
            if n > 86:
                base = W_M if y < 8 else W_D
            elif n < 8:
                base = W_HI if y < 8 else W_L
            put(px, x, y, base)
    # 横纹：每 3 行一道
    for y in (4, 9, 13):
        for x in range(1, 15):
            put(px, x, y, W_D2)
    # 四边框
    for x in range(16):
        put(px, x, 0, W_HI)
        put(px, x, 15, W_EDGE)
    for y in range(16):
        put(px, 0, y, W_HI)
        put(px, 15, y, W_D)
    return img


def gold():
    """鎏金面：横向拉丝 + 上下亮暗边，四角铆钉。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            base = G_L if y % 3 else G_M
            if noise(x, y, 41) > 90:
                base = G_D
            put(px, x, y, base)
    for x in range(16):
        put(px, x, 0, G_HI)
        put(px, x, 1, G_L)
        put(px, x, 15, G_D2)
        put(px, x, 14, G_D)
    for x, y in ((2, 3), (13, 3), (2, 12), (13, 12)):
        put(px, x, y, G_HI)
    return img


def plinth():
    """底座：比柜体深一档的横纹木，顶边留一道受光线。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 53)
            base = W_D if n < 80 else W_D2
            put(px, x, y, base)
    for x in range(16):
        put(px, x, 0, W_L)
        put(px, x, 15, W_EDGE)
    for y in (5, 10):
        for x in range(16):
            put(px, x, y, W_EDGE)
    for y in range(16):
        put(px, 0, y, W_M)
        put(px, 15, y, W_EDGE)
    return img


def main():
    os.makedirs(TEX, exist_ok=True)
    out = {
        "herb_cabinet_side.png": side(),
        "herb_cabinet_front.png": front(),
        "herb_cabinet_top.png": top(),
        "herb_cabinet_gold.png": gold(),
        "herb_cabinet_plinth.png": plinth(),
    }
    for name, img in out.items():
        path = os.path.join(TEX, name)
        img.save(path)
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
