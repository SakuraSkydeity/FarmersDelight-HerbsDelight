#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
高树丛重画： herbal 高草根茎感（第 72 批）。

毛病：现在的茎是 2~3 像素的粗条十字交叉（像栅栏），上半还挂红果，
没有「草药」的味道。

做法（确定性重画，可重跑；16×32 整株画完再切两半，接缝自然对齐）：
  5 根 1px 细茎从底部升起、带轻微摆动，茎节两侧交替抽细叶，
  最高的三根顶上结草籽穗（浅黄绿），根部一圈短草叶簇；
  色板换成哑光药草绿（深绿茎 / 灰绿叶 / 米黄种穗），物品图标画 3 茎迷你版。
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures")

STEM_DK = (26, 54, 30, 255)
STEM = (48, 88, 44, 255)
STEM_LT = (82, 124, 62, 255)
LEAF = (100, 142, 74, 255)
LEAF_LT = (138, 172, 104, 255)
PALE = (178, 202, 142, 255)
SEED = (212, 200, 134, 255)
SEED_DK = (184, 172, 110, 255)


def new(h):
    return Image.new("RGBA", (16, h), (0, 0, 0, 0))


def put(px, x, y, c):
    if 0 <= x < 16 and 0 <= y < 32:
        px[x, y] = c


def stem_x(base, lean, y):
    """茎的横向位置：随高度缓慢偏移（摆动 ≤ 2px）。"""
    return base + (lean * (31 - y)) // 14


def draw_stem(px, base, top, lean, seed_head):
    for y in range(31, top - 1, -1):
        x = stem_x(base, lean, y)
        if y > 27:
            put(px, x, y, STEM_DK)          # 根部压暗
        elif y < top + 3:
            put(px, x, y, STEM_LT)          # 茎梢提亮
        else:
            put(px, x, y, STEM)
    # 叶片：茎节两侧交替抽 2px 细叶
    side = 1 if base % 2 == 0 else -1
    for y in (22, 16, 11, 8):
        if y <= top + 1:
            continue
        x = stem_x(base, lean, y)
        put(px, x + side, y, LEAF)
        put(px, x + 2 * side, y - 1, LEAF_LT)
        side = -side
    if seed_head:
        x = stem_x(base, lean, top)
        put(px, x, top, SEED)
        put(px, x, top + 1, SEED_DK)
        put(px, x + 1, top + 1, PALE)


def draw_full():
    """16×32 整株。"""
    im = new(32)
    px = im.load()
    stems = [
        (3, 3, 1, True),    # base, top, lean, 结籽
        (6, 0, 0, True),
        (9, 2, -1, True),
        (12, 6, 1, False),
        (7, 13, 1, False),  # 矮的前景茎
    ]
    for base, top, lean, seed in stems:
        draw_stem(px, base, top, lean, seed)
    # 根部草叶簇
    for x, h in ((2, 3), (4, 2), (10, 3), (13, 2), (5, 2), (11, 2)):
        for i in range(h):
            put(px, x, 31 - i, LEAF if i % 2 else STEM_LT)
    return im


def draw_item():
    """16×16 物品图标：3 茎迷你版。"""
    im = new(16)
    px = im.load()

    def puti(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = c

    for base, top, lean, seed in ((4, 2, 1, True), (8, 1, 0, True), (11, 5, -1, True)):
        for y in range(15, top - 1, -1):
            x = base + (lean * (15 - y)) // 10
            puti(x, y, STEM if y > top + 2 else STEM_LT)
        side = 1
        for y in (10, 7):
            if y <= top + 1:
                continue
            x = base + (lean * (15 - y)) // 10
            puti(x + side, y, LEAF)
            puti(x + 2 * side, y - 1, LEAF_LT)
            side = -side
        x = base + (lean * (15 - top)) // 10
        puti(x, top, SEED)
        puti(x, top + 1, SEED_DK)
    for x, h in ((3, 2), (5, 3), (13, 2), (6, 2)):
        for i in range(h):
            puti(x, 15 - i, LEAF if i % 2 else STEM_LT)
    return im


def main():
    full = draw_full()
    # 下半（方块内 y16..31）与上半（y0..15）
    full.crop((0, 16, 16, 32)).save(os.path.join(TEX, "block/tall_thicket_bottom.png"))
    full.crop((0, 0, 16, 16)).save(os.path.join(TEX, "block/tall_thicket_top.png"))
    draw_item().save(os.path.join(TEX, "item/tall_thicket.png"))
    print("tall_thicket bottom / top / item 重画完成")


if __name__ == "__main__":
    main()
