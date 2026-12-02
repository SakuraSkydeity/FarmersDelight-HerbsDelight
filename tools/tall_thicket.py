#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
高树丛（两格高）的贴图：`tall_thicket_top` / `tall_thicket_bottom`（方块），
以及**物品栏图标** `item/tall_thicket`（第 52 批：更密、翠绿，单独一张，不动方块那张）。

做法：先在 **16×32 的整株画布**上把植物画完，再从中间切开 ——
上半 16 行 = `_top`，下半 16 行 = `_bottom`。这样两块的接缝天然对齐，
不用手工对 x 坐标（按两块分别画，接缝处茎很容易错位）。

叶片是「从底部往上、越往上弯得越多」的曲线，顶端收成 1 像素尖；
再沿叶片挂几簇侧叶与红果。

用法：
    python tools/tall_thicket.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "block")
ITEM_OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

DARK = (52, 100, 40)
MID = (86, 146, 50)
LIGHT = (118, 176, 66)
HI = (152, 198, 88)

# 翠绿（偏蓝绿，不再发黄）——只给物品图标用，方块那张仍是上面那套草绿
EM_DARK = (8, 82, 52)
EM_MID = (16, 148, 92)
EM_LIGHT = (34, 198, 120)
EM_HI = (118, 236, 164)
BERRY = (168, 48, 42)
BERRY_HI = (214, 96, 80)

W, H = 16, 32
BASE_Y = H - 1


def blade(px, x0, top_y, bend, color):
    """一根从底部长到 top_y 的叶片，越往上弯得越多。"""
    span = BASE_Y - top_y
    for i in range(span + 1):
        t = i / span
        x = int(round(x0 + bend * t * t))
        y = BASE_Y - i
        if not (0 <= x < W):
            continue
        px[x, y] = (HI if i >= span - 1 else color) + (255,)
        # 上缘那道更暗的边：让叶片有厚度
        if 0 <= x - 1 < W and i % 7 == 3:
            px[x - 1, y] = DARK + (255,)


def leaf(px, x, y, right, color):
    """一簇三像素的侧叶，末端提亮。"""
    xs = [x, x + 1, x + 2] if right else [x - 2, x - 1, x]
    for i, lx in enumerate(xs):
        if 0 <= lx < W and 0 <= y < H:
            tip = i == (2 if right else 0)
            px[lx, y] = (HI if tip else color) + (255,)


def berry(px, x, y):
    if 0 <= x + 1 < W and 0 <= y + 1 < H:
        px[x, y] = BERRY_HI + (255,)
        px[x + 1, y] = BERRY + (255,)
        px[x, y + 1] = BERRY + (255,)
        px[x + 1, y + 1] = BERRY + (255,)


def item_icon():
    """物品栏图标：一整丛挤满画面的翠绿叶片（比方块贴图密，不带果子）。

    做法是「先铺满三层底色 → 再按列削出高低轮廓 → 最后补深缝和高光」，
    16×16 下没有大片空白，一眼就是「密」。
    """
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()

    # 每一列的顶端高度（越大越高），中间两簇最高，两侧收到脚边
    tops = [10, 6, 4, 2, 1, 3, 2, 4, 3, 1, 3, 5, 7, 11]

    for i, x in enumerate(range(1, 15)):
        top = tops[i]
        for y in range(top, 16):
            # 纵向分层：靠上亮、靠下暗，再加一点横向交错，避免一整片死绿
            t = (y - top) / max(1.0, 15 - top)
            if t < 0.28:
                base = EM_HI
            elif t < 0.58:
                base = EM_LIGHT
            elif t < 0.85:
                base = EM_MID
            else:
                base = EM_DARK
            if (x * 5 + y * 3) % 11 == 0:
                base = EM_LIGHT if t > 0.5 else EM_MID
            px[x, y] = base + (255,)
        # 每列顶端提亮一格，叶片有尖端
        px[x, top] = EM_HI + (255,)

    # 深的叶缝（竖着拉几道，越往下越深）
    for x in (2, 5, 8, 11, 14):
        for y in range(max(tops[x - 1], 9), 16):
            px[x, y] = EM_DARK + (255,)

    # 两根挑高的独叶（一路连到叶丛，不要悬空的像素）
    for x in (4, 9):
        for y in range(0, tops[x - 1] + 1):
            px[x, y] = (EM_HI if y == 0 else EM_LIGHT) + (255,)

    # 底部压一道深色，像根扎在土里
    for x in range(1, 15):
        px[x, 15] = (6, 68, 44, 255)
    return img


def main():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()

    # 叶片：底 x、顶端 y、弯折量
    blades = [
        (2, 15, -2, MID),
        (4, 6, -1, LIGHT),
        (7, 1, 0, MID),
        (9, 5, 1, LIGHT),
        (12, 12, 2, MID),
        (5, 21, -1, MID),
        (11, 19, 1, LIGHT),
        (14, 8, 1, DARK),
    ]
    for (x0, top_y, bend, color) in blades:
        blade(px, x0, top_y, bend, color)

    # 侧叶（错落挂在中上部）
    for (x, y, right, c) in [
        (4, 13, True, MID), (4, 22, False, LIGHT),
        (7, 9, False, LIGHT), (7, 18, True, MID), (7, 26, False, MID),
        (9, 12, True, LIGHT), (9, 23, False, MID),
        (12, 17, False, MID), (12, 25, True, LIGHT),
        (2, 27, True, MID), (14, 22, False, DARK),
    ]:
        leaf(px, x, y, right, c)

    # 红果（挂在叶片旁边，不悬空）
    berry(px, 5, 10)
    berry(px, 10, 20)
    berry(px, 8, 24)

    # 根部收一下色（不用近黑的深绿：十字模型四片叠起来会把最暗的一档压成黑块）
    for x in range(W):
        if px[x, BASE_Y][3] > 0:
            px[x, BASE_Y] = MID + (255,)

    img.crop((0, 0, W, 16)).save(os.path.join(OUT, "tall_thicket_top.png"))
    img.crop((0, 16, W, 32)).save(os.path.join(OUT, "tall_thicket_bottom.png"))
    item_icon().save(os.path.join(ITEM_OUT, "tall_thicket.png"))
    print("wrote tall_thicket_top / tall_thicket_bottom / tall_thicket_item")


if __name__ == "__main__":
    main()
