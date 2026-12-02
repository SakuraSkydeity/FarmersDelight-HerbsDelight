#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
食物贴图：6 种曲奇 + 2 种卷饼（第 5 批建；第 7 批「只改内容」；第 19 批曲奇重新配色）。

曲奇（第 19 批口径）：
  * **形状**仍以 `fox_star_flower_cookie.png` 为底 —— 饼身轮廓、烤边位置一个像素不动；
  * **配色按合成物来**：饼面 / 烤边 / 饼里颗粒各给一套色阶（避免发灰的土黄，
    菟丝子走饱和琥珀、龙涎香走冷象牙）；
  * **左上角那簇小叶子按药材换造型**：块根片 / 线圈 / 五瓣花 / 双果 / 泪滴 / 晶簇。

卷饼：以 `renshen_veggie_wrap.png` 为底，只换左端露出的馅（面包五档不动）。

用法：
    python tools/herb_foods.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

COOKIE_BASE = "fox_star_flower_cookie.png"
WRAP_BASE = "renshen_veggie_wrap.png"

# 底图分组（精确匹配，底图改版也不会涂花）
COOKIE_FACE = {
    (252, 236, 242), (250, 222, 232), (250, 206, 220),
    (242, 186, 204), (246, 196, 210), (250, 250, 244),
}
COOKIE_CRUST = {(224, 172, 116), (196, 132, 80), (150, 92, 52)}
COOKIE_CHIPS = {(214, 104, 132), (196, 76, 112)}
COOKIE_DECO = {(58, 110, 52), (86, 140, 72), (128, 178, 96), (168, 206, 132)}

# 派切片的 12 种颜色按「角色」一一对应地换色（不重排、不抖动）——
# 原图的颗粒、亮边、阴影位置全部保留，只换色相。
PIE_CRUST_SRC = [(118, 85, 31), (169, 118, 91), (251, 202, 125), (210, 157, 74), (231, 179, 98)]
PIE_CREAM_SRC = [(252, 245, 223), (242, 227, 196), (209, 188, 162)]

# 每种派：fill_src 4 档（果馅）/ crust 5 档 / cream 3 档 / fill 4 档（目标色）
PIES = {
    "fox_star_flower_pie_slice": {
        "fill_src": [(220, 69, 125), (163, 7, 0), (104, 31, 33), (236, 157, 186)],
        "fill": [(232, 96, 146), (150, 8, 26), (96, 10, 26), (248, 172, 206)],
        "crust": [(124, 88, 34), (176, 124, 96), (255, 208, 132), (216, 162, 78), (238, 188, 104)],
        "cream": [(255, 244, 248), (250, 222, 232), (226, 198, 206)],
    },
    "renshen_lingzhi_pie_slice": {
        "fill_src": [(185, 106, 46), (138, 58, 22), (78, 33, 16), (223, 163, 92)],
        "fill": [(206, 132, 66), (118, 50, 20), (74, 28, 10), (232, 172, 104)],
        "crust": [(112, 80, 28), (162, 112, 86), (246, 196, 120), (204, 150, 70), (228, 178, 96)],
        "cream": [(255, 246, 222), (246, 224, 184), (222, 200, 160)],
    },
    "yinyanghuo_pie_slice": {
        "fill_src": [(155, 208, 122), (94, 148, 64), (53, 82, 28), (198, 232, 172)],
        "fill": [(166, 214, 132), (78, 132, 52), (44, 78, 28), (206, 238, 180)],
        "crust": [(120, 88, 32), (172, 122, 94), (252, 206, 128), (212, 160, 76), (234, 184, 100)],
        "cream": [(242, 250, 228), (220, 238, 202), (196, 214, 176)],
    },
    "danggui_sweet_berry_pie_slice": {
        "fill_src": [(199, 56, 47), (163, 32, 43), (92, 17, 25), (232, 121, 90)],
        "fill": [(212, 70, 60), (128, 20, 34), (78, 10, 22), (240, 136, 110)],
        "crust": [(110, 78, 28), (160, 110, 84), (244, 194, 118), (202, 148, 68), (226, 176, 94)],
        "cream": [(255, 238, 232), (248, 212, 204), (224, 188, 180)],
    },
}

WRAP_BREAD = {
    (138, 101, 30), (177, 145, 107), (221, 188, 124), (243, 216, 166), (100, 74, 23),
}


def load(name):
    im = Image.open(os.path.join(TEX, name)).convert("RGBA")
    return im, im.load()


def luminance(rgb):
    return (0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]) / 255.0


def repaint(px, cells, palette):
    """把一组像素按「原色明度排名」重排到给定色阶（色阶也按明度排一遍，暗对暗）。"""
    if not cells or not palette:
        return
    palette = sorted(palette, key=luminance)
    colors = sorted({c[2] for c in cells}, key=luminance)
    rank = {c: i for i, c in enumerate(colors)}
    span = max(1, len(colors) - 1)
    for (x, y, rgb) in cells:
        idx = int(round(rank[rgb] / span * (len(palette) - 1)))
        px[x, y] = palette[idx] + (255,)


# 左上角装饰：4×4，字符 l/m/d/a = 亮/中/暗/点缀，'.' = 空
DECOS = {
    # 何首乌：一块圆形块根切片
    "heshouwu": [
        ".dd.",
        "dlmd",
        "dmmd",
        ".dd.",
    ],
    # 菟丝子：几根缠卷的细丝
    "tusizi": [
        "dd.d",
        "..d.",
        "d.dd",
        ".d..",
    ],
    # 天山雪莲：四瓣小花
    "snow_lotus": [
        ".d.d",
        "dmld",
        ".md.",
        "d.d.",
    ],
    # 枸杞：上下两颗小果
    "goji": [
        ".dd.",
        "dmld",
        ".dd.",
        "dmld",
    ],
    # 麒麟竭：一滴尖头树脂
    "qilinjie": [
        ".d..",
        ".md.",
        "dmld",
        ".dd.",
    ],
    # 龙涎香：一小块斜放的蜡晶
    "ambergris": [
        "..d.",
        ".dmd",
        "dmld",
        ".dd.",
    ],
}

# 每件的四套颜色：(饼面 3 档, 烤边 3 档, 颗粒 2 档, 装饰 l/m/d/a)
COOKIES = {
    "heshouwu": (
        [(242, 226, 214), (216, 190, 172), (186, 156, 136)],
        [(150, 96, 64), (114, 70, 44), (78, 46, 28)],
        [(92, 48, 28), (132, 74, 44)],
        [(236, 206, 180), (186, 134, 96), (96, 54, 32), (150, 96, 60)],
    ),
    "tusizi": (
        [(255, 232, 190), (246, 204, 132), (222, 170, 96)],
        [(206, 132, 48), (166, 98, 30), (118, 64, 18)],
        [(250, 196, 60), (224, 158, 36)],
        [(255, 238, 170), (240, 186, 70), (158, 96, 18), (255, 224, 120)],
    ),
    "snow_lotus": (
        [(252, 244, 255), (238, 226, 252), (216, 200, 242)],
        [(196, 170, 216), (162, 134, 188), (116, 92, 142)],
        [(226, 156, 236), (188, 110, 206)],
        [(255, 246, 255), (226, 178, 244), (136, 88, 168), (252, 222, 150)],
    ),
    "goji": (
        [(255, 226, 208), (246, 196, 172), (220, 160, 136)],
        [(198, 104, 62), (156, 74, 42), (108, 46, 26)],
        [(228, 52, 42), (176, 28, 32)],
        [(255, 150, 120), (214, 52, 44), (112, 20, 24), (120, 180, 80)],
    ),
    "qilinjie": (
        [(250, 220, 218), (234, 186, 184), (206, 150, 150)],
        [(152, 54, 54), (114, 34, 36), (74, 18, 22)],
        [(120, 16, 24), (168, 32, 34)],
        [(236, 120, 110), (150, 26, 30), (74, 12, 18), (210, 70, 60)],
    ),
    "ambergris": (
        [(253, 251, 244), (238, 234, 220), (212, 206, 190)],
        [(202, 186, 152), (168, 150, 118), (122, 106, 80)],
        [(250, 240, 196), (226, 210, 160)],
        [(255, 255, 250), (238, 230, 206), (150, 138, 110), (255, 246, 200)],
    ),
}

DECO_ORIGIN = (1, 1)  # 4×4 装饰的左上角


def make_cookie(name):
    face, crust, chips, deco = COOKIES[name]
    im = Image.open(os.path.join(TEX, COOKIE_BASE)).convert("RGBA")
    px = im.load()

    face_cells, crust_cells, chip_cells, old_deco = [], [], [], []
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            rgb = (r, g, b)
            if rgb in COOKIE_FACE:
                face_cells.append((x, y, rgb))
            elif rgb in COOKIE_CRUST:
                crust_cells.append((x, y, rgb))
            elif rgb in COOKIE_CHIPS:
                chip_cells.append((x, y, rgb))
            elif rgb in COOKIE_DECO:
                old_deco.append((x, y))

    repaint(px, face_cells, face)
    repaint(px, crust_cells, crust)
    repaint(px, chip_cells, chips)

    # 清掉原来那簇绿叶，换成这一味药材的造型
    for (x, y) in old_deco:
        px[x, y] = (0, 0, 0, 0)

    palette = {"l": deco[0], "m": deco[1], "d": deco[2], "a": deco[3]}
    ox, oy = DECO_ORIGIN
    shaped = set()
    for row, line in enumerate(DECOS[name]):
        for col, ch in enumerate(line):
            if ch == ".":
                continue
            x, y = ox + col, oy + row
            if 0 <= x < 16 and 0 <= y < 16:
                shaped.add((x, y))

    # 装饰统一压一圈深色轮廓 —— 浅色饼身（雪莲 / 龙涎香）上不然会糊进饼里
    outline = tuple(int(c * 0.55) for c in deco[2])
    for (x, y) in list(shaped):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in shaped:
                px[nx, ny] = outline + (255,)

    for row, line in enumerate(DECOS[name]):
        for col, ch in enumerate(line):
            if ch == ".":
                continue
            x, y = ox + col, oy + row
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = palette[ch] + (255,)

    im.save(os.path.join(TEX, name + "_cookie.png"))
    print("wrote", name + "_cookie.png")


PIE_BASE = os.path.join(ROOT, "tools", "_ref", "pie_base")


def _hash01(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def _blotch(x, y):
    """2×2 的块状噪声：出片状斑块，而不是一行一行的条纹。"""
    return _hash01(x // 2, y // 2, 31) * 0.65 + _hash01(x, y, 17) * 0.35


def make_pie(name):
    """派切片：16×16，保持原图轮廓与分层，只按角色换色 + 重新打散明暗。

    ★ 关键：不沿原图的「行」上色（那样会出现一道道光带），而是按**块状噪声**把
    同一层的几种色调重新分布成斑块，读起来像烤过的果馅 / 打发的奶油。
    底图固定从 `tools/_ref/pie_base/` 读，形状与原图逐像素一致。
    """
    spec = PIES[name]
    im = Image.open(os.path.join(PIE_BASE, name + ".png")).convert("RGBA")
    px = im.load()

    crust_map = dict(zip(PIE_CRUST_SRC, spec["crust"]))
    cream_map = dict(zip(PIE_CREAM_SRC, spec["cream"]))
    fill_map = dict(zip(spec["fill_src"], spec["fill"]))

    groups = {"crust": [], "cream": [], "fill": []}
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            rgb = (r, g, b)
            if rgb in crust_map:
                groups["crust"].append((x, y, rgb))
            elif rgb in cream_map:
                groups["cream"].append((x, y, rgb))
            else:
                groups["fill"].append((x, y, rgb))

    groups_all = set((x, y) for cells in
                     ([(x, y, c) for (x, y, c) in groups["crust"]],
                      [(x, y, c) for (x, y, c) in groups["cream"]],
                      [(x, y, c) for (x, y, c) in groups["fill"]])
                     for (x, y, _c) in cells)

    # 只把「贴着空气」的那一圈当作深色描边，其余内部按噪声铺斑块
    air_edge = set()
    for (x, y) in groups_all:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in groups_all:
                air_edge.add((x, y))
                break

    def put(cells, color):
        for (x, y) in cells:
            px[x, y] = color + (255,)

    # --- 酥皮：最外圈用最暗色，内部 4 档按噪声铺 ---
    crust_cells = [(x, y) for (x, y, _c) in groups["crust"]]
    rim = [c for c in crust_cells if c in air_edge]
    inner = [c for c in crust_cells if c not in air_edge]
    put(rim, crust_map[sorted(PIE_CRUST_SRC, key=luminance)[0]])
    rest = sorted(PIE_CRUST_SRC, key=luminance)[1:]
    counts = [sum(1 for (_x, _y, c) in groups["crust"] if c == k) for k in rest]
    inner.sort(key=lambda p: _blotch(*p))
    i = 0
    for k, cnt in zip(rest, counts):
        put(inner[i:i + cnt], crust_map[k])
        i += cnt
    if i < len(inner):
        put(inner[i:], crust_map[rest[-1]])

    # --- 奶油：三档按噪声 + 往下压暗 ---
    cream_cells = [(x, y) for (x, y, _c) in groups["cream"]]
    cream_cells.sort(key=lambda p: _blotch(*p) + 0.05 * p[1])
    counts = [sum(1 for (_x, _y, c) in groups["cream"] if c == k)
              for k in sorted(PIE_CREAM_SRC, key=luminance, reverse=True)]
    i = 0
    for k, cnt in zip(sorted(PIE_CREAM_SRC, key=luminance, reverse=True), counts):
        put(cream_cells[i:i + cnt], cream_map[k])
        i += cnt

    # --- 果馅：四档按噪声铺，亮/暗成片 ---
    fill_cells = [(x, y) for (x, y, _c) in groups["fill"]]
    fill_cells.sort(key=lambda p: _blotch(*p))
    order = sorted(spec["fill_src"], key=luminance, reverse=True)
    counts = [sum(1 for (_x, _y, c) in groups["fill"] if c == k) for k in order]
    i = 0
    for k, cnt in zip(order, counts):
        put(fill_cells[i:i + cnt], fill_map[k])
        i += cnt

    im.save(os.path.join(TEX, name + ".png"))
    print("wrote", name + ".png", im.size)


def recolor_wrap(src_name, dst_name, tones, hairs=()):
    """卷饼：只换左端露出的馅，面包五档原样保留。"""
    im, px = load(src_name)
    cells = []
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0 or (r, g, b) in WRAP_BREAD:
                continue
            cells.append((x, y, (r, g, b)))
    repaint(px, cells, tones)

    for (x, y) in hairs:
        if 0 <= x < 16 and 0 <= y < 16:
            r, g, b, a = px[x, y]
            if a > 0 and (r, g, b) in WRAP_BREAD:
                px[x, y] = tones[0] + (255,)

    im.save(os.path.join(TEX, dst_name))
    print("wrote", dst_name)


def main():
    for name in COOKIES:
        make_cookie(name)

    for pie in PIES:
        make_pie(pie)

    # 肉苁蓉：褐黄肉质茎 + 根须伸进面包
    recolor_wrap(
        WRAP_BASE, "roucongrong_wrap.png",
        tones=[(104, 62, 26), (150, 96, 44), (196, 138, 76), (226, 176, 112)],
        hairs=[(6, 9), (6, 10), (5, 12)],
    )

    # 灵芝：红棕菌片 + 金黄菌缘 + 一道菌褶
    recolor_wrap(
        WRAP_BASE, "lingzhi_wrap.png",
        tones=[(92, 32, 20), (142, 56, 34), (188, 92, 58), (228, 168, 74)],
        hairs=[(6, 9), (4, 12)],
    )


if __name__ == "__main__":
    main()
