#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
枸杞 / 麒麟竭 / 菟丝子 / 蔓越莓 / 白术 / 紫苏 / 鸡血藤 / 乌头附子 / 茯苓 的种子贴图（16×16）。

第 20 批重画：不再用「四颗散粒」的通用剪影 —— 每种只画 **2~3 颗**，并且带一点自己的特征：

  * 枸杞：两颗细长的红籽 + 一小片干叶；
  * 麒麟竭：两块有棱角的暗红树脂粒（带亮边）；
  * 蔓越莓：三颗小圆籽，其中一颗带萼片小十字；
  * 菟丝子：仍是原来的琥珀散粒（保留）。

第 24 批修订：

  * 鸡血藤 / 麒麟竭：原来那两块「切角方块」太抽象，看不出是种子 → 改成 4 粒散开的
    暗红小豆（带种脐）与 2 粒油亮树脂籽 + 碎屑，剪影都按「椭圆 + 左上高光」画；
  * 乌头附子：直接套农夫乐事 `tomato_seeds` 的像素布局，只换调色板（4 阶紫褐）。

打光统一：左上高光、右下压暗（与其它种子一致）。

用法：
    python tools/herb_seeds.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

W = H = 16


def oval(px, cx, cy, rw, rh, light, mid, dark):
    """一颗椭圆籽：左上亮、右下暗。"""
    for y in range(H):
        for x in range(W):
            dx = (x + 0.5 - cx) / rw
            dy = (y + 0.5 - cy) / rh
            if dx * dx + dy * dy > 1.0:
                continue
            t = dx + dy
            if t < -0.55:
                px[x, y] = light + (255,)
            elif t < 0.55:
                px[x, y] = mid + (255,)
            else:
                px[x, y] = dark + (255,)


def leaf(px, x, y, color, hi):
    """一小片干叶：斜向的叶片 + 一格高光。"""
    for dx, dy in ((0, 1), (1, 1), (1, 0), (2, 0), (2, 1), (3, 1)):
        if 0 <= x + dx < W and 0 <= y + dy < H:
            px[x + dx, y + dy] = color + (255,)
    if 0 <= x + 1 < W and 0 <= y < H:
        px[x + 1, y] = hi + (255,)


def goji(px):
    # 两颗细长红籽，斜着错开
    oval(px, 6.0, 8.5, 2.3, 3.4, (250, 176, 140), (198, 66, 48), (124, 30, 26))
    oval(px, 10.5, 10.0, 2.1, 3.0, (250, 176, 140), (198, 66, 48), (124, 30, 26))
    # 一小片干叶当特征
    leaf(px, 10, 5, (96, 132, 56), (150, 182, 88))


def cranberry(px):
    # 三颗小圆籽
    for (cx, cy) in ((5.5, 6.0), (10.5, 5.0), (8.0, 10.5)):
        oval(px, cx, cy, 2.0, 2.0, (226, 130, 150), (168, 34, 58), (96, 16, 36))
    # 一颗带萼片小十字
    for (dx, dy) in ((0, -1), (-1, 0), (1, 0), (0, 1)):
        x, y = 8 + dx, 8 + dy
        if 0 <= x < W and 0 <= y < H:
            px[x, y] = (78, 30, 24, 255)


def baizhu(px):
    # 白术籽：五粒米黄瘦籽散开，带一点白色冠毛（原版像素风的「小籽 + 绒毛」）
    tone = {"h": (252, 244, 220), "l": (240, 224, 186),
            "m": (200, 172, 124), "d": (140, 112, 72)}
    seeds = (
        (4, 3, ("dl", "mh")),
        (9, 3, ("ld", "mh")),
        (6, 8, ("ld", "hm")),
        (11, 8, ("dl", "mh")),
        (8, 12, ("ld", "mh")),
    )
    for x0, y0, rows in seeds:
        for dy, line in enumerate(rows):
            for dx, ch in enumerate(line):
                if 0 <= x0 + dx < W and 0 <= y0 + dy < H:
                    px[x0 + dx, y0 + dy] = tone[ch] + (255,)
    # 冠毛：两撮白绒
    px[5, 2] = (250, 250, 250, 255)
    px[10, 11] = (250, 250, 250, 255)
    px[12, 6] = (250, 250, 250, 255)


def zisu(px):
    # 紫苏籽：六粒小小的紫籽斜向散开（原版种子那种「小点 + 一点高光」的画法）
    tone = {"h": (214, 172, 226), "l": (176, 132, 200),
            "m": (118, 72, 146), "d": (66, 34, 88)}
    seeds = (
        (3, 3, ("dm", "ld")),
        (8, 2, ("dm", "lh")),
        (6, 7, ("dm", "ml")),
        (11, 6, ("md", "ld")),
        (4, 11, ("dm", "ld")),
        (9, 11, ("md", "lm")),
    )
    for x0, y0, rows in seeds:
        for dy, line in enumerate(rows):
            for dx, ch in enumerate(line):
                if 0 <= x0 + dx < W and 0 <= y0 + dy < H:
                    px[x0 + dx, y0 + dy] = tone[ch] + (255,)


def bean(px, cx, cy, rw, rh, light, mid, dark):
    """一颗圆润的小籽：椭圆剪影切掉四角（4~5 px 的方块切角后就读得出是圆的），
    再按 左上→右下 的斜向明暗上色。"""
    cells = []
    for y in range(H):
        for x in range(W):
            dx = (x + 0.5 - cx) / rw
            dy = (y + 0.5 - cy) / rh
            if dx * dx + dy * dy <= 1.0:
                cells.append((x, y, dx, dy))
    xs = [c[0] for c in cells]
    ys = [c[1] for c in cells]
    corners = {(min(xs), min(ys)), (max(xs), min(ys)),
               (min(xs), max(ys)), (max(xs), max(ys))}
    for x, y, dx, dy in cells:
        if (x, y) in corners:
            continue
        t = dx + dy
        px[x, y] = (light if t < -0.45 else mid if t < 0.5 else dark) + (255,)


def jixueteng(px):
    # 四粒暗红小豆，斜向散开；剪影借用农夫乐事番茄籽那种「上窄下宽」的小籽轮廓
    # a=暗面  b=主色  c=中间调  d=高光  h=种脐（最亮的一点）
    tone = {"a": (104, 24, 30), "b": (158, 44, 42), "c": (200, 84, 76),
            "d": (236, 150, 120), "h": (250, 218, 198)}
    seeds = (
        (2, 3, ("dab", "abca", ".aa.")),
        (9, 2, ("dc.", "bab", "acb", ".aa")),
        (4, 8, ("bac", "dcba", "aaa")),
        (10, 9, ("c.", "ba", "da", "ab")),
    )
    for n, (x0, y0, rows) in enumerate(seeds):
        for dy, line in enumerate(rows):
            for dx, ch in enumerate(line):
                if ch == "d" and dy == 0 and n in (0, 2):   # 前两粒点个种脐
                    ch = "h"
                if ch in tone and 0 <= x0 + dx < W and 0 <= y0 + dy < H:
                    px[x0 + dx, y0 + dy] = tone[ch] + (255,)


def qilinjie(px):
    # 一大一小两颗油亮树脂籽，外加两点碎屑
    l, m, d = (244, 138, 124), (162, 28, 38), (84, 10, 20)
    bean(px, 6.0, 6.5, 3.0, 3.0, l, m, d)
    bean(px, 10.5, 11.0, 2.4, 2.4, l, m, d)
    px[5, 5] = (254, 202, 188, 255)     # 高光
    px[10, 10] = (252, 184, 170, 255)
    px[11, 3] = (168, 46, 50, 255)      # 碎屑
    px[3, 12] = (110, 18, 26, 255)


def wutou_fuzi(px):
    # 直接套农夫乐事 tomato_seeds 的像素布局，只换调色板：a=暗  b=主  c=中  d=高光
    pattern = (
        "........dc......",
        "...c....bab.....",
        "..ba....acb.....",
        "..da.....aa.....",
        "..ab........db..",
        "...a..dab...acb.",
        ".....abca....aa.",
        "......aa........",
        "..........bac...",
        "....dc...dcba...",
        "....bac..aaa....",
        "....acb.........",
        ".....aa.........",
    )
    tone = {
        "a": (44, 26, 48),      # 最暗：乌头籽的暗面
        "b": (112, 68, 124),    # 主色：紫褐
        "c": (76, 44, 88),      # 中间调
        "d": (160, 120, 180),   # 高光（乌头花的浅紫）
    }
    for row, line in enumerate(pattern):
        y = row + 2
        for x, ch in enumerate(line):
            if ch in tone:
                px[x, y] = tone[ch] + (255,)


def fuling(px):
    # 三块灰白苓块（菌种）
    for (cx, cy) in ((5.5, 8.0), (10.0, 6.5), (8.5, 11.0)):
        oval(px, cx, cy, 2.4, 2.2, (246, 240, 222), (214, 204, 178), (158, 146, 120))


def main():
    for name, painter in (("goji_seeds", goji),
                          ("qilinjie_seeds", qilinjie),
                          ("cranberry_seeds", cranberry),
                          ("baizhu_seeds", baizhu),
                          ("zisu_seeds", zisu),
                          ("jixueteng_seeds", jixueteng),
                          ("wutou_fuzi_seeds", wutou_fuzi),
                          ("fuling_seeds", fuling)):
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        painter(img.load())
        img.save(os.path.join(TEX, name + ".png"))
        print("wrote", name + ".png")

    # 菟丝子沿用旧剪影（四颗琥珀散粒），从备份底稿换色
    base = Image.open(os.path.join(TEX, "roucongrong_seeds.png")).convert("RGBA")
    bpx = base.load()
    tones = {v: i for i, v in enumerate([(222, 178, 120), (168, 118, 68), (104, 66, 36)])}
    palette = ((246, 216, 142), (204, 162, 62), (128, 94, 26))
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    for y in range(H):
        for x in range(W):
            if bpx[x, y][3] > 0:
                px[x, y] = palette[tones[bpx[x, y][:3]]] + (255,)
    img.save(os.path.join(TEX, "tusizi_seeds.png"))
    print("wrote tusizi_seeds.png")


if __name__ == "__main__":
    main()
