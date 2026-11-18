#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
0% 生长图清理（用户口径：「天山雪莲和何首乌的 0% 生长方块有奇怪的白色和黑绿色部分，帮我抠干净」）。

两张图的问题不一样：

* **何首乌 0%**：植株后面压着一大团灰绿「罩子」（明度 0.2~0.55、几乎不发绿的橄榄灰），
  看着像盖了层塑料膜；真正的嫩叶是中间那簇鲜绿。
  处理：0~10 行只保留**鲜绿**像素（判据 `g - (r+b)/2 ≥ 46`），灰绿罩子全部抠掉；
  11 行以下是土块与根须，原样保留。

* **天山雪莲 0%**：顶上有一团灰白「雪帽」，中间还夹两块接近纯白的杂点（247,243,233 / 251,247,236）。
  处理：0~5 行整段清空（那几行只有雪帽）；6 行往下凡是「低饱和 + 够亮」
  （`max-min ≤ 36 且亮度 ≥ 0.45`）的灰白像素一并抠掉；绿叶与褐色土块保留。

两张图都只动 alpha（把该抠的像素置 0），其余像素的色值一个字节都不改 ——
不重新上色，避免跟素材包原图走散。

用法：
    python tools/clean_crop_stage0.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCK = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "block")


def luminance(r, g, b):
    return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0


def clean_heshouwu(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    cleared = 0
    for y in range(0, 11):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            vivid = g - (r + b) / 2.0
            if vivid < 46.0:
                px[x, y] = (0, 0, 0, 0)
                cleared += 1
    im.save(path)
    return cleared


def clean_snow_lotus(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    cleared = 0
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if y <= 5:
                px[x, y] = (0, 0, 0, 0)
                cleared += 1
                continue
            sat = max(r, g, b) - min(r, g, b)
            if sat <= 36 and luminance(r, g, b) >= 0.45:
                px[x, y] = (0, 0, 0, 0)
                cleared += 1
    im.save(path)
    return cleared


def drop_specks(path):
    """抠完之后再扫一遍：只剩 1 像素的孤立点也一并去掉（多半是罩子的残渣）。"""
    im = Image.open(path).convert("RGBA")
    px = im.load()
    seen = set()
    removed = 0
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 or (x, y) in seen:
                continue
            stack = [(x, y)]
            seen.add((x, y))
            cells = []
            while stack:
                cx, cy = stack.pop()
                cells.append((cx, cy))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = cx + dx, cy + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in seen and px[nx, ny][3] > 0:
                        seen.add((nx, ny))
                        stack.append((nx, ny))
            if len(cells) == 1:
                px[cells[0]] = (0, 0, 0, 0)
                removed += 1
    im.save(path)
    return removed


STEM = (34, 64, 16, 255)


def connect_stems(path):
    """把清完罩子后悬空的叶簇用 1 像素深绿茎接到下面的土块上。

    抠掉灰绿罩子以后，嫩叶会看起来「浮」在半空（罩子原来是它们和土的视觉连接）。
    这里按连通块找悬空的那几簇，从每簇最下面一格往下补一条 1 px 的茎，
    碰到已有像素就停 —— 不改任何原有像素，只补缺口。
    """
    im = Image.open(path).convert("RGBA")
    px = im.load()
    seen = set()
    comps = []
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 or (x, y) in seen:
                continue
            stack = [(x, y)]
            seen.add((x, y))
            cells = []
            while stack:
                cx, cy = stack.pop()
                cells.append((cx, cy))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = cx + dx, cy + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in seen and px[nx, ny][3] > 0:
                        seen.add((nx, ny))
                        stack.append((nx, ny))
            comps.append(cells)

    if not comps:
        return 0
    comps.sort(key=len, reverse=True)
    stemmed = 0
    for cells in comps[1:]:
        if len(cells) < 3:
            continue
        low = max(cells, key=lambda c: c[1])
        if low[1] >= 11:
            continue
        x = low[0]
        for y in range(low[1] + 1, 13):
            if px[x, y][3] > 0:
                break
            px[x, y] = STEM
            stemmed += 1
    im.save(path)
    return stemmed


# ------------------------------------------------------------------ 肉苁蓉三阶段
def clean_roucongrong(path):
    """肉苁蓉 0/50/100%：抠掉包裹植株的灰绿「罩子」，只留绿叶与金黄/褐色的肉质茎。

    判据（在这三张图上验过）：
      * **绿叶**：`g - (r+b)/2 ≥ 32`（罩子的同值只有 15~25）；
      * **肉质茎 / 花**：金黄色 —— `r - g ≥ 20` 且 `r - b ≥ 60`
        （罩子是灰橄榄：`r-g` 只有 5~10、`r-b` 也就 40~50，两个判据都不满足）；
      * 其余（灰、白、灰橄榄）一律清掉，最后扫掉孤立小点。
    """
    im = Image.open(path).convert("RGBA")
    px = im.load()
    removed = 0
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            leaf = g - (r + b) / 2.0 >= 32
            gold = (r - g) >= 20 and (r - b) >= 60
            stalk = r > g > b and gold
            if not (leaf or stalk):
                px[x, y] = (0, 0, 0, 0)
                removed += 1
    im.save(path)
    return removed


# 归成 4 档绿 + 3 档金，去掉 AI 图那种发灰的中间色
GREENS = [(31, 61, 14), (47, 100, 22), (78, 138, 38), (111, 174, 60)]
GOLDS = [(138, 98, 6), (192, 140, 16), (240, 195, 56)]


def tidy_palette(path):
    """把剩下的像素按明度归到干净的四档绿 / 三档金，去掉发灰的杂色。"""
    im = Image.open(path).convert("RGBA")
    px = im.load()
    changed = 0
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            goldish = (r - g) >= 20 and (r - b) >= 60
            palette = GOLDS if goldish else GREENS
            idx = 0 if lum < 0.20 else (1 if lum < 0.36 else (2 if lum < 0.55 else 3))
            idx = min(idx, len(palette) - 1)
            new = palette[idx] + (255,)
            if new != (r, g, b, 255):
                changed += 1
            px[x, y] = new
    im.save(path)
    return changed


def main():
    hp = os.path.join(BLOCK, "heshouwu_stage0.png")
    sp = os.path.join(BLOCK, "snow_lotus_stage0.png")
    print("heshouwu_stage0: 抠掉 %d 像素" % clean_heshouwu(hp))
    print("snow_lotus_stage0: 抠掉 %d 像素" % clean_snow_lotus(sp))
    print("孤立点：何首乌 %d / 雪莲 %d" % (drop_specks(hp), drop_specks(sp)))
    print("补茎（何首乌）：%d 像素" % connect_stems(hp))

    for name in ("roucongrong_stage0.png", "roucongrong_stage1.png", "roucongrong_stage2.png"):
        rp = os.path.join(BLOCK, name)
        print("%s: 抠掉 %d 像素" % (name, clean_roucongrong(rp)))
        print("  孤立点 %d" % drop_specks(rp))
        print("  归一化 %d 像素" % tidy_palette(rp))


if __name__ == "__main__":
    main()
