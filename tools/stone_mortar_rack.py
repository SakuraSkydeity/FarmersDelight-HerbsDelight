#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
石臼 / 玄枢晒网的贴图（全部 16×16）。

产出：
    block/stone_mortar_side.png      研钵外壁：古青铜地子（斑驳 + 左亮右暗的圆柱感）
    block/stone_mortar_carved.png    鎏金雕花：上半是斜格暗纹，第 7~8 行一排鎏金乳钉（沿口 / 圈足）
    block/stone_mortar_gold.png      素鎏金面（沿口顶面 / 金箍）
    block/stone_mortar_shade.png     钵膛内壁：上亮下暗的金色渐变
    block/stone_mortar_basin.png     钵底：鎏金研磨面（同心圈 + 磨痕）
    block/stone_mortar_parts.png     研杵（上段鎏金雕花杵头 → 中段深褐漆木柄 → 末端金钉）
    block/drying_rack_post.png       晒网柱子（鎏金铜柱，带铜箍；北南 / 东西各取一对明暗不同的列）
    block/drying_rack_carved.png     横枨（回纹带：三条互锁的方回纹，凹槽压深）
    block/drying_rack_plaque.png     角件 / 结心（方回纹角片，中间嵌深蓝）
    block/drying_rack_lattice.png     四面斜格镂空雕花板（走 cutout）
    block/drying_rack_rope.png       束腰绳箍（绞绳斜纹）
    block/drying_rack_frame.png      素鎏金（柱脚 / 角件侧面 / 垂头），中间一粒铆钉
    block/drying_rack_net.png        顶面网（深蓝绳斜格 + 鎏金结点，走 cutout）

用法：
    python tools/stone_mortar_rack.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")

# ---- 古青铜（第 59 批：研钵地子，斑驳的铜绿 + 深褐）----
BR_L = (118, 98, 66)
BR_M = (86, 70, 50)
BR_D = (60, 48, 38)
BR_D2 = (38, 32, 28)
BR_EDGE = (22, 18, 18)
PT = (66, 104, 84)      # 铜绿

# ---- 鎏金 ----
G_HI = (255, 238, 168)
G_L = (234, 196, 104)
G_M = (198, 152, 66)
G_D = (150, 106, 40)
G_D2 = (104, 70, 28)
G_EDGE = (64, 40, 16)

# ---- 木（杵）----
# ---- 研杵木柄（深褐漆木）----
W_HI = (176, 128, 82)
W_L = (134, 92, 58)
W_M = (100, 66, 42)
W_D = (70, 44, 30)
W_EDGE = (42, 26, 18)

# ---- 晒网：鎏金铜（亮 → 暗）----
G_HI = (255, 240, 170)
G_L = (238, 200, 104)
G_M = (206, 158, 64)
G_D = (160, 114, 42)
G_D2 = (112, 76, 30)
G_EDGE = (70, 44, 18)

# ---- 晒网嵌线：深蓝 ----
N_HI = (122, 152, 208)
N_M = (66, 92, 156)
N_D = (40, 58, 112)
N_EDGE = (22, 32, 66)


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def noise(x, y, seed=0):
    v = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    v = (v ^ (v >> 13)) * 1274126177 & 0xFFFFFFFF
    return (v ^ (v >> 16)) % 100


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(px, x, y, color):
    px[x, y] = color + (255,)


def mortar_side():
    """研钵外壁：古青铜地子 —— 斑驳的铜绿点 + 深浅铜色，左亮右暗做出圆柱感。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            t = x / 15.0
            if t < 0.22:
                base = lerp(BR_L, BR_M, t / 0.22)
            elif t < 0.62:
                base = BR_M
            else:
                base = lerp(BR_M, BR_D, (t - 0.62) / 0.38)
            n = noise(x, y, 4)
            if n > 93:
                base = PT                      # 铜绿
            elif n > 84:
                base = BR_D
            elif n < 7:
                base = BR_L
            put(px, x, y, base)
    # 两道极细的横向弦纹（青铜器常见的「弦纹」）
    for y in (3, 12):
        for x in range(2, 14):
            px[x, y] = BR_D + (255,)
            px[x, y - 1] = BR_L + (255,)
    for y in range(16):
        px[0, y] = BR_L + (255,)
        px[15, y] = BR_D2 + (255,)
    return img


def mortar_carved():
    """鎏金雕花面。

    * 第 0~5 行：斜格暗纹的鎏金带（外壁装饰带用，uv 取 [0,0,16,6]）；
    * 第 7~8 行：一排鎏金乳钉（沿口 / 圈足的窄面用，uv 取 [0,7,16,9]）；
    * 第 9~15 行：上亮下暗的素金（留作别的窄面）。
    """
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y <= 5:
                base = G_L if (x + y) % 4 < 2 else G_M
                if (x + y) % 6 == 0 or (x - y) % 6 == 3:
                    base = G_D2                    # 斜格刻线
                elif (x + y) % 6 == 1 or (x - y) % 6 == 4:
                    base = G_D                     # 刻线的受光侧
            elif y == 6:
                base = G_HI
            elif y <= 8:
                stud = (x % 6) < 4
                base = (G_HI if y == 7 else G_L) if stud else (G_M if y == 7 else G_D2)
            else:
                base = G_L if y <= 11 else G_D
            put(px, x, y, base)
    return img


def mortar_gold():
    """素鎏金面：上亮下暗 + 两道刻线 + 四粒铆钉。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y <= 3:
                base = G_HI
            elif y <= 7:
                base = G_L
            elif y <= 11:
                base = G_M
            else:
                base = G_D
            if (x + y) % 8 == 0:
                base = G_D2
            if (x, y) in ((3, 5), (12, 5), (3, 12), (12, 12)):
                base = G_HI
            put(px, x, y, base)
    return img


def mortar_basin():
    """钵底：鎏金研磨面 —— 同心圈越靠中心越暗，加几道弧形磨痕。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 7.6
            if d > 0.9:
                base = G_D
            elif d > 0.66:
                base = G_M
            elif d > 0.36:
                base = G_D
            else:
                base = G_D2
            if int(d * 7) % 2 == 1 and d < 0.9:
                base = G_L if d > 0.5 else G_M       # 同心亮圈
            if noise(x, y, 6) > 90 and d < 0.85:
                base = tuple(max(0, c - 18) for c in base)
            put(px, x, y, base)
    return img


def mortar_shade():
    """钵膛内壁：四条横带，最上面最亮、最下面最暗（uv 按深度取某一带）。"""
    img = new()
    px = img.load()
    for start, color in ((0, G_HI), (4, G_L), (8, G_M), (12, G_D2)):
        for y in range(start, start + 4):
            for x in range(16):
                put(px, x, y, color)
    return img


def mortar_parts():
    """研杵：整张不透明，竖着分三段（各块用 uv 自己取那一段）。

    第 0~4 行 = 鎏金雕花杵头；第 5~12 行 = 深褐漆木柄（左侧一道高光、两道金箍）；
    第 13~15 行 = 末端金钉。
    """
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y <= 4:
                base = G_L if x <= 6 else G_M
                if (x + y) % 4 == 0:
                    base = G_D2
                if x <= 1:
                    base = G_HI
            elif y <= 12:
                if x <= 1:
                    base = W_HI
                elif x >= 14:
                    base = W_D
                else:
                    base = W_L if noise(x, y, 7) < 45 else W_M
                if y in (6, 11):
                    base = G_M
                if y in (5, 12):
                    base = G_L
            else:
                base = G_HI if x <= 5 else G_L
            put(px, x, y, base)
    for x in range(16):
        px[x, 0] = G_HI + (255,)
        px[x, 15] = G_D + (255,)
    return img


def rack_post():
    """柱子：整张不透明。

    柱子只有 2×7，刻不下花纹，改成「铜箍柱」：柱身左亮右暗，中间两道箍（凹槽 + 受光边）。
    模型里北 / 南面取 [6,0,8,7]，东 / 西面取 [9,0,11,7]（暗一档）——
    四个面贴同一块纹理会一样亮，柱子看着像纸片。
    """
    img = new()
    px = img.load()
    gold_fill(px, 21)
    rows = (
        ((G_HI, G_L), (G_L, G_M)),      # 0 顶：受光
        ((G_L, G_M), (G_M, G_D)),       # 1
        ((G_HI, G_M), (G_M, G_D)),      # 2 柱身高光
        ((G_D2, G_D2), (G_EDGE, G_D2)),  # 3 箍槽
        ((G_HI, G_M), (G_L, G_D)),      # 4 箍的受光边
        ((G_L, G_M), (G_M, G_D)),       # 5
        ((G_M, G_D), (G_D, G_D2)),      # 6 根：收暗
    )
    for y, (lit, dim) in enumerate(rows):
        put(px, 6, y, lit[0])
        put(px, 7, y, lit[1])
        put(px, 9, y, dim[0])
        put(px, 10, y, dim[1])
    return img


def gold_fill(px, seed):
    """素铜底：主色占八成，零星提亮 / 压暗各一成 —— 噪点太重 16px 下会发脏。"""
    for y in range(16):
        for x in range(16):
            n = noise(x, y, seed)
            put(px, x, y, G_L if n > 86 else (G_D if n < 12 else G_M))


def rack_carved():
    """横枨上的回纹带：一排「回」字方环（周期 6：4 宽的方环 + 2 宽的凹槽）。

    方环做成凸起的浮雕：上棱受光、左棱次亮、右棱中间调、下棱背光，环心压到最深一档。

    模型的 uv 是「按面的尺寸居中取样」：3 像素高的枨面取第 6~8 行，正好是这条回纹带；
    2 像素高的枨顶面取第 7~8 行（回字的下半截），从上看也是一排雕花。
    周期 6、整张 16 宽，任意开窗（14 宽 / 10 宽）都接得上。
    """
    img = new()
    px = img.load()
    gold_fill(px, 13)
    band = ("LHHM22", "L22M22", "MddM22")
    for row, tile in enumerate(band):
        y = 6 + row
        for x in range(16):
            put(px, x, y, {"H": G_HI, "L": G_L, "M": G_M, "d": G_D, "2": G_D2}[tile[x % 6]])
    for x in range(16):
        put(px, x, 5, G_HI)     # 枨的上棱受光
        put(px, x, 9, G_D2)     # 回纹带下沿背光
    return img


def rack_plaque():
    """角件 / 结心：4×4 的方回纹片 —— 外圈鎏金、中间嵌深蓝。

    只用到 [0,0,4,4]（角件顶面、束腰结心的正面）和第 4 行（角件侧面那条亮边）。
    """
    img = new()
    px = img.load()
    gold_fill(px, 31)
    tile = (
        (G_HI, G_HI, G_L, G_L),
        (G_L, N_HI, N_M, G_M),
        (G_M, N_M, N_D, G_D),
        (G_D, G_D, G_D, G_D2),
    )
    for y in range(4):
        for x in range(4):
            put(px, x, y, tile[y][x])
    for x in range(4):
        put(px, x, 4, (G_L, G_HI, G_HI, G_L)[x])
    return img


def rack_lattice():
    """四面雕花板：斜十字镂空（冰裂纹格），线是鎏金铜、格子是洞（透明，走 cutout）。

    周期 4：一条线亮（左上来光）、一条线暗，交点压到最深 —— 看着像一根根铜条搭出来的。
    """
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            a = (x + y) % 4 == 0
            b = (x - y) % 4 == 0
            if a and b:
                put(px, x, y, G_D2)                 # 交点
            elif a:
                put(px, x, y, G_L if (x // 2) % 2 == 0 else G_M)
            elif b:
                put(px, x, y, G_M if (x // 2) % 2 == 0 else G_D)
    return img


def rack_rope():
    """束腰绳箍：绞绳斜纹（亮股 / 暗股交替，斜向左上）。

    绳箍面 2 像素高，取第 7~8 行；箍顶 1 像素，取第 7 行。
    """
    img = new()
    px = img.load()
    gold_fill(px, 41)
    for x in range(16):
        put(px, x, 7, G_HI if x % 4 < 2 else G_M)
        put(px, x, 8, G_L if x % 4 >= 2 else G_D2)
    return img


def rack_frame():
    """素鎏金：整张不透明。中间 [7,7,9,9] 是一粒铆钉（垂头正面用）。"""
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x <= 3:
                base = G_HI
            elif x >= 12:
                base = G_D
            else:
                base = G_L if noise(x, y, 11) > 22 else G_M
            put(px, x, y, base)
    for x in range(16):
        put(px, x, 0, G_HI)
        put(px, x, 15, G_D2)
    put(px, 7, 7, G_HI)
    put(px, 8, 7, G_D2)
    put(px, 7, 8, G_D2)
    put(px, 8, 8, G_M)
    return img


def rack_net():
    """顶面网：深蓝绳斜格，交点用鎏金结点绑住；格子是洞（透明，走 cutout）。

    网绳用深蓝而不是铜色 —— 和四面的鎏金雕花分开，也呼应参考图上的蓝绸结。
    """
    img = new()
    px = img.load()
    for y in range(16):
        for x in range(16):
            a = (x + y) % 4 == 0
            b = (x - y) % 4 == 0
            if a and b:
                put(px, x, y, G_M)
            elif a:
                put(px, x, y, N_HI if (x // 2) % 2 == 0 else N_M)
            elif b:
                put(px, x, y, N_M if (x // 2) % 2 == 0 else N_D)
    return img


def main():
    out = {
        "block/stone_mortar_side.png": mortar_side(),
        "block/stone_mortar_basin.png": mortar_basin(),
        "block/stone_mortar_carved.png": mortar_carved(),
        "block/stone_mortar_gold.png": mortar_gold(),
        "block/stone_mortar_shade.png": mortar_shade(),
        "block/stone_mortar_parts.png": mortar_parts(),
        "block/drying_rack_post.png": rack_post(),
        "block/drying_rack_frame.png": rack_frame(),
        "block/drying_rack_carved.png": rack_carved(),
        "block/drying_rack_net.png": rack_net(),
        "block/drying_rack_plaque.png": rack_plaque(),
        "block/drying_rack_lattice.png": rack_lattice(),
        "block/drying_rack_rope.png": rack_rope(),
    }
    for path, img in out.items():
        full = os.path.join(TEX, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        img.save(full)
        print("wrote", path)


if __name__ == "__main__":
    main()
