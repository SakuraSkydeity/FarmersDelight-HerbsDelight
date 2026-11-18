#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
玄枢农草乐事的两个状态图标（16×16），第 10 批按参考图重画。

* `herbs_heal`（合欢·欣悦柔心）：三颗心 —— 大的在左，两颗小的在右上、右下。
* `herbs_damage`（合欢·断肠蚀骨）：一颗裂成两半的心 + 四粒碎屑。
* `herbs_spawn`（合欢·归魂返生）不在这里生成，见 `tools/ref_textures.py`。

**画法**（照参考图）：
1. 剪影最外一圈 = 深紫描边；
2. 紧贴描边内侧的**下边 / 右边** = 暗紫（立体投影面）；
3. 紧贴描边内侧的**上边** = 浅粉（受光边）；
4. 其余 = 主色洋红；
5. 左瓣左上再点 2~3 格最亮的高光。

用法：
    python tools/herb_effects.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "mob_effect")

# ------------------------------------------------------------------ 色板（取自参考图）
OUTLINE = (104, 26, 96)
SHADOW = (170, 58, 158)
FILL = (222, 116, 210)
LIGHT = (246, 196, 242)
HI = (252, 228, 250)
CRACK = (74, 14, 68)

# ------------------------------------------------------------------ 剪影
BIG_HEART = [
    "..###..##.",
    ".####.###.",
    "##########",
    "##########",
    ".########.",
    "..######..",
    "...####...",
    "....##....",
]

SMALL_HEART = [
    ".##.##",
    "######",
    "######",
    ".####.",
    "..##..",
]

# 裂心 12×9：正中留出锯齿缝（缝是透明的，不是白色）
BROKEN_HEART = [
    "..###..###..",
    ".####..####.",
    "############",
    "############",
    ".##########.",
    "..########..",
    "...######...",
    "....####....",
    ".....##.....",
]

# 裂缝（相对心的左上角）：一格一格错开，读起来是撕开的锯齿
BROKEN_CRACK = [(5, 2), (5, 3), (6, 4), (6, 5), (5, 6), (5, 7)]


def place(mask, ox, oy):
    return {(ox + c, oy + r)
            for r, row in enumerate(mask)
            for c, ch in enumerate(row) if ch == "#"}


def paint(img, cells, highlight=()):
    px = img.load()
    for (x, y) in cells:
        up = (x, y - 1) in cells
        down = (x, y + 1) in cells
        left = (x - 1, y) in cells
        right = (x + 1, y) in cells
        if not (up and down and left and right):
            px[x, y] = OUTLINE + (255,)       # 最外一圈：描边
        elif not down or not right:
            px[x, y] = SHADOW + (255,)        # 内侧下 / 右：投影面
        elif not up:
            px[x, y] = LIGHT + (255,)         # 内侧上：受光边
        else:
            px[x, y] = FILL + (255,)

    for (x, y) in highlight:
        if (x, y) in cells and px[x, y][:3] == FILL:
            px[x, y] = HI + (255,)


def build_heal():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    big = place(BIG_HEART, 0, 2)          # 左：x0..9  y2..9
    small1 = place(SMALL_HEART, 10, 1)    # 右上：x10..15 y1..5
    small2 = place(SMALL_HEART, 10, 10)   # 右下：x10..15 y10..14

    paint(img, big, highlight=[(1, 3), (2, 3), (1, 4)])
    paint(img, small1, highlight=[(11, 2)])
    paint(img, small2, highlight=[(11, 11)])

    img.save(os.path.join(OUT, "herbs_heal.png"))
    print("wrote herbs_heal.png")


def build_damage():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    ox, oy = 2, 2
    cells = place(BROKEN_HEART, ox, oy)
    paint(img, cells, highlight=[(3, 4), (4, 4), (3, 5)])

    # 裂缝：整格挖空（真正裂开），左右各压一档暗色当断口 —— 既不是白色，也读得出两瓣
    px = img.load()
    for (dx, dy) in BROKEN_CRACK:
        x, y = ox + dx, oy + dy
        if (x, y) not in cells:
            continue
        for (nx, ny) in ((x - 1, y), (x + 1, y)):
            if (nx, ny) in cells and px[nx, ny][:3] != OUTLINE:
                px[nx, ny] = SHADOW + (255,)
        px[x, y] = (0, 0, 0, 0)

    # 碎屑：四粒 1 px，错落在心的四周（与参考图一致）
    for (x, y) in [(0, 1), (14, 2), (0, 12), (14, 11)]:
        px[x, y] = SHADOW + (255,)

    img.save(os.path.join(OUT, "herbs_damage.png"))
    print("wrote herbs_damage.png")


def main():
    os.makedirs(OUT, exist_ok=True)
    build_heal()
    build_damage()


if __name__ == "__main__":
    main()
