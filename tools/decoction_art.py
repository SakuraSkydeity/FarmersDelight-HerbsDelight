#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
玄枢药砂锅 / 中药杯的贴图（16×16）。

第 27 批重画：**照玄枢厨锅那套「星辰紫粉」的笔法** ——

  * 只用一族颜色：白粉高光 → 浅粉紫 → 中紫 → 深紫 → 近黑紫，靠**抖动**铺出体积，
    而不是一条一条的色带；
  * 每个面顶上压一道**亮边 + 一道暗缝**（厨锅的 side / top 都是这个结构）；
  * 面上撒**星屑**（1 px 纯白粉），锅身还画了一颗四芒星，锅底是一枚星芒；
  * 左右两列压暗一点，四个侧面看起来才像圆柱。

产出：
    block/decoction_pot_side.png     锅身（uv 分 盖侧 / 口沿 / 锅身 三段）
    block/decoction_pot_top.png      锅口内部（深紫 + 亮内圈 + 星点）
    block/decoction_pot_lid.png      锅盖顶面（同心环 + 盖钮投影 + 星屑）
    block/decoction_pot_parts.png    提耳 / 盖钮（整张不透明）
    block/decoction_pot_bottom.png   锅底（星芒）
    item/decoction_pot.png           物品图标
    item/herbal_cup.png              中药杯

用法：
    python tools/decoction_art.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")

# ---- 调色板（直接取自玄枢厨锅贴图，保证同一色系）----
HI2 = (255, 246, 255)
HI = (255, 236, 248)
LIGHT2 = (236, 196, 240)
LIGHT = (203, 151, 212)
MID2 = (185, 134, 202)
MID = (157, 111, 183)
DARK2 = (122, 85, 151)
DARK = (96, 66, 124)
EDGE = (60, 40, 82)

SOUP = (60, 40, 82)
SOUP_HI = (149, 105, 177)
STEAM = (214, 220, 236)
PORC = (240, 236, 244)
PORC_HI = (252, 250, 254)
BAND = (203, 151, 212)


def noise(x, y, seed=0):
    """确定性抖动：同一格永远同一个值（可复跑）。"""
    v = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    v = (v ^ (v >> 13)) * 1274126177 & 0xFFFFFFFF
    return (v ^ (v >> 16)) % 100


def shade(base, amount):
    r, g, b = base
    return (max(0, min(255, r + amount)), max(0, min(255, g + amount)), max(0, min(255, b + amount)))


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def dither(x, y, seed, tones, weights=None):
    """按噪声在几档颜色里挑一个 —— 色带就变成了颗粒。"""
    n = noise(x, y, seed)
    if weights is None:
        return tones[n % len(tones)]
    acc = 0
    for tone, weight in zip(tones, weights):
        acc += weight
        if n < acc:
            return tone
    return tones[-1]


def body_tones(x, y):
    """锅身的体积：上亮下暗，左右收一点。"""
    if y <= 9:
        base = [MID2, MID, LIGHT]
    elif y <= 11:
        base = [MID, MID2, DARK2]
    else:
        base = [DARK2, MID, DARK]
    if x <= 2 or x >= 13:
        base = [shade(base[0], -16), shade(base[1], -16), shade(base[2], -16)]
    return base


def side():
    img = new()
    px = img.load()

    def row(y, color):
        for x in range(16):
            px[x, y] = color + (255,)

    # ---- 锅盖侧（uv 行 0..2）：亮顶 + 渐深 ----
    row(0, HI)
    px[5, 0] = HI2 + (255,)
    px[11, 0] = HI2 + (255,)
    row(1, LIGHT2)
    row(2, MID2)
    row(3, DARK2)
    row(4, EDGE)

    # ---- 口沿（uv 行 5..7）：一道亮唇 + 一道暗缝 ----
    for x in range(16):
        px[x, 5] = (HI if x % 4 else HI2) + (255,)
        px[x, 6] = EDGE + (255,)

    # ---- 锅身（uv 行 7..16）----
    for x in range(16):
        px[x, 7] = HI + (255,)
    for y in range(8, 15):
        for x in range(16):
            tones = body_tones(x, y)
            px[x, y] = dither(x, y, 3, tones, [50, 30, 20]) + (255,)
    # 釉带：一行粉、一行暗，像厨锅锅沿下面那道分界
    for x in range(16):
        px[x, 13] = (LIGHT if noise(x, 13, 6) < 70 else LIGHT2) + (255,)
        px[x, 14] = DARK2 + (255,)
        px[x, 15] = DARK + (255,)

    # ---- 星屑 ----
    for (x, y) in ((3, 9), (12, 8), (7, 11), (10, 12), (4, 4), (13, 5), (15, 3), (2, 13), (9, 8)):
        if px[x, y][3]:
            px[x, y] = HI2 + (255,)
    # 一颗四芒星（锅身上的主装饰）
    for (x, y) in ((8, 10), (7, 10), (9, 10), (8, 9), (8, 11)):
        px[x, y] = HI2 + (255,)
    px[8, 10] = (255, 255, 255, 255)
    return img


def top():
    """锅口内部：深紫药汤 + 亮内圈 + 几点浮光。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            if d > 7.6:
                px[x, y] = EDGE + (255,)
            elif d > 6.8:
                px[x, y] = (HI if (x + y) % 3 else HI2) + (255,)
            elif d > 5.9:
                px[x, y] = DARK + (255,)
            else:
                px[x, y] = SOUP + (255,)
    # 汤面的浮光与星点
    for (x, y) in ((5, 5), (6, 5), (5, 6), (10, 9), (9, 10), (11, 6)):
        px[x, y] = SOUP_HI + (255,)
    px[5, 5] = HI + (255,)
    return img


def lid():
    """锅盖顶面：同心环 + 中间的盖钮投影，四角仍是陶色（不然 12×12 盖面会露黑角）。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            if d > 7.0:
                base = LIGHT
            elif d > 6.2:
                base = HI if (x + y) % 4 else HI2
            elif d > 4.6:
                base = dither(x, y, 11, [MID, MID2, DARK2], [40, 35, 25])
            elif d > 3.4:
                base = LIGHT2
            elif d > 2.2:
                base = dither(x, y, 12, [DARK2, MID, DARK], [40, 30, 30])
            else:
                base = EDGE          # 盖钮投影
            px[x, y] = base + (255,)
    # 星屑
    for (x, y) in ((4, 11), (11, 4), (7, 13), (13, 12), (2, 7)):
        px[x, y] = HI2 + (255,)
    # 中心一点亮（盖钮下的反光）
    px[7, 7] = MID + (255,)
    return img


def parts():
    """提耳 / 盖钮：整张不透明（solid 层下透明像素会画成黑块）。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y < 2:
                base = HI
            elif y < 5:
                base = LIGHT2
            elif y < 9:
                base = dither(x, y, 21, [MID, MID2, LIGHT], [40, 35, 25])
            elif y < 12:
                base = dither(x, y, 22, [DARK2, MID, DARK], [40, 35, 25])
            else:
                base = DARK
            px[x, y] = base + (255,)
    # 一道亮缝 + 一道暗缝 + 星屑
    for x in range(16):
        px[x, 2] = HI2 + (255,)
        px[x, 9] = EDGE + (255,)
    for (x, y) in ((3, 6), (12, 6), (7, 7)):
        px[x, y] = HI2 + (255,)
    return img


def bottom():
    """锅底：浅底盘 + 中间一枚深紫星芒（照厨锅的 bottom）。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = LIGHT + (255,)
    # 中间一枚四芒星（菱形 + 四条尖）
    for y in range(16):
        for x in range(16):
            man = abs(x - 7.5) + abs(y - 7.5)
            cheb = max(abs(x - 7.5), abs(y - 7.5))
            if man < 2.2:
                px[x, y] = HI + (255,)
            elif man < 4.4:
                px[x, y] = dither(x, y, 31, [DARK2, DARK, MID], [50, 30, 20]) + (255,)
            elif cheb < 1.2 and (man < 7.4):
                px[x, y] = DARK2 + (255,)
    px[7, 7] = HI2 + (255,)
    return img


def _outline(px):
    """按每行已填充范围补一圈描边。"""
    for y in range(16):
        xs = [x for x in range(16) if px[x, y][3] > 0]
        if not xs:
            continue
        for x in (min(xs), max(xs)):
            px[x, y] = EDGE + (255,)


def item_pot():
    """物品图标：正视小砂锅 —— 盖钮 / 帽盖 / 盖缝 / 外挑口沿 / 鼓腹 / 两耳 / 圈足。"""
    img = new()
    px = img.load()

    def fill(y, x0, x1, color):
        for x in range(x0, x1 + 1):
            px[x, y] = color + (255,)

    # 盖钮
    fill(2, 7, 8, HI2)
    fill(3, 6, 9, LIGHT2)
    # 锅盖
    fill(4, 5, 10, HI)
    fill(5, 4, 11, LIGHT2)
    fill(6, 4, 11, MID2)
    # 盖缝
    fill(7, 2, 13, EDGE)
    # 口沿 + 鼓腹
    fill(8, 2, 13, HI)
    fill(9, 2, 13, LIGHT2)
    for x in range(2, 14):
        px[x, 10] = dither(x, 10, 41, [MID2, MID, LIGHT], [45, 35, 20]) + (255,)
        px[x, 11] = dither(x, 11, 42, [MID, MID2, DARK2], [40, 35, 25]) + (255,)
    fill(12, 3, 12, MID2)
    fill(13, 4, 11, MID)
    fill(14, 5, 10, DARK2)
    # 高光 / 星屑 / 暗侧
    for y in (9, 10):
        px[4, y] = HI2 + (255,)
    for (x, y) in ((6, 10), (9, 11), (11, 9)):
        px[x, y] = HI + (255,)
    for y in (11, 12, 13):
        px[11, y] = DARK + (255,)
        px[12, y] = DARK + (255,)
    # 两耳
    for y in (9, 10):
        px[0, y] = EDGE + (255,)
        px[1, y] = HI if y == 9 else LIGHT2
        px[15, y] = EDGE + (255,)
        px[14, y] = HI if y == 9 else LIGHT2
    _outline(px)
    # 盖缝压回去
    fill(7, 2, 13, EDGE)
    return img


def item_cup():
    """中药杯：更高一点、更立体的俯视小杯（第 42 批重画）。

    结构（自上而下，内容占 y3..15，共 13 行）：
      * y3      —— 远侧杯口弧线（比口沿窄一圈，透视）；
      * y4      —— 口沿外圈 + 药汤（比描边浅一档，汤面有反光）；
      * y5      —— 近侧口沿的「厚度」（一条亮唇）；
      * y6..10  —— 杯身（10 宽）：左高光、右两级压暗，做出圆柱感；
      * y11     —— 粉釉带（上缘一线高光）；
      * y12..13 —— 收腰；
      * y14..15 —— 椭圆弧线收口；
      * 右侧小把手，顶上两缕热气。
    """
    img = new()
    px = img.load()

    def fill(y, x0, x1, color):
        for x in range(x0, x1 + 1):
            px[x, y] = color + (255,)

    # 热气
    px[7, 1] = STEAM + (255,)
    px[8, 2] = STEAM + (255,)

    # 远侧杯口（透视：比口沿窄一圈）
    fill(3, 6, 9, shade(EDGE, 16))

    # 口沿外圈 + 药汤（汤比描边浅一档才看得见）
    fill(4, 3, 12, EDGE)
    fill(4, 4, 11, DARK)
    px[4, 4] = shade(PORC, -90) + (255,)   # 口沿内壁阴影（左右两角）
    px[11, 4] = shade(PORC, -90) + (255,)
    px[5, 4] = LIGHT2 + (255,)             # 汤面反光
    px[6, 4] = SOUP_HI + (255,)
    px[10, 4] = shade(DARK, 22) + (255,)

    # 近侧口沿的厚度（一条亮唇，立体感的关键）
    fill(5, 3, 12, PORC)
    px[3, 5] = PORC_HI + (255,)
    px[4, 5] = PORC_HI + (255,)
    px[11, 5] = shade(PORC, -24) + (255,)
    px[12, 5] = shade(PORC, -36) + (255,)

    # 杯身 10 宽 × 5 行：左高光 / 右两级压暗
    for y in range(6, 11):
        fill(y, 3, 12, PORC)
        px[3, y] = PORC_HI + (255,)
        px[11, y] = shade(PORC, -16) + (255,)
        px[12, y] = shade(PORC, -30) + (255,)
    px[5, 7] = LIGHT2 + (255,)             # 釉面反光
    px[9, 9] = LIGHT2 + (255,)

    # 粉釉带（上缘一线高光）
    fill(11, 3, 12, BAND)
    px[3, 11] = LIGHT2 + (255,)
    px[4, 11] = LIGHT2 + (255,)
    px[12, 11] = shade(BAND, -36) + (255,)

    # 收腰（10 → 8 → 6）
    fill(12, 4, 11, PORC)
    px[4, 12] = PORC_HI + (255,)
    px[10, 12] = shade(PORC, -16) + (255,)
    px[11, 12] = shade(PORC, -30) + (255,)
    fill(13, 5, 10, PORC)
    px[5, 13] = PORC_HI + (255,)
    px[9, 13] = shade(PORC, -18) + (255,)
    px[10, 13] = shade(PORC, -32) + (255,)

    # 底部椭圆弧线收口
    fill(14, 5, 10, shade(PORC, -34))
    px[6, 14] = shade(PORC, -22) + (255,)
    fill(15, 6, 9, EDGE)

    # 右侧小把手
    px[13, 7] = EDGE + (255,)
    px[14, 7] = shade(PORC, -20) + (255,)
    px[13, 8] = shade(PORC, -20) + (255,)
    px[14, 8] = shade(PORC, -20) + (255,)
    px[13, 9] = EDGE + (255,)
    return img


def main():
    out = {
        "block/decoction_pot_side.png": side(),
        "block/decoction_pot_top.png": top(),
        "block/decoction_pot_lid.png": lid(),
        "block/decoction_pot_parts.png": parts(),
        "block/decoction_pot_bottom.png": bottom(),
        "item/decoction_pot.png": item_pot(),
        "item/herbal_cup.png": item_cup(),
    }
    for path, img in out.items():
        full = os.path.join(TEX, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        img.save(full)
        print("wrote", path)


if __name__ == "__main__":
    main()
