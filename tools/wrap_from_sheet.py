"""
把参考图里的 16 张图（12 张卷饼 + 4 个状态图标）截出来、压到 16×16，直接覆盖游戏贴图。

第 47 批：用户给的整张参考图（1536×1024，白底，4 列 × 4 行）
→ 逐格抠白底 → 等比缩到 14 px 以内 → 居中放进 16×16（四周各留 ≥1 px）。
前 3 行 = 12 种卷饼（`textures/item`），最后一行 = 4 个状态图标（`textures/mob_effect`）。

做法要点：
  * 白底用「贴边泛洪」而不是全局阈值 —— 卷饼本身有近白的奶油高光，全局阈值会挖洞；
  * 缩放用 area 平均（`Image.BOX`）并且**先乘 alpha**，否则透明区的白色会被平均进边缘、描一圈白边；
  * 缩放后 alpha 二值化（≥0.5 记满），保持 MC 物品那种硬边像素观感。

用法：python tools/wrap_from_sheet.py [--dry]
"""

import os
import sys
from collections import deque

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
OUT_DIR = os.path.join(PROJECT, "src/main/resources/assets/skydeityherbs/textures/item")
EFFECT_DIR = os.path.join(PROJECT, "src/main/resources/assets/skydeityherbs/textures/mob_effect")

SHEET = os.path.join(HERE, "_ref", "wrap_sheet2.jpg")

# 参考图的 4 列 × 4 行
COLS = [(86, 394), (438, 722), (792, 1087), (1150, 1439)]
ROWS = [(18, 246), (258, 486), (503, 733)]
ROW_EFFECTS = (756, 993)
MARGIN = 5

# 行优先 1~12 → 游戏里的卷饼
TARGETS = [
    "honeysuckle_wrap",          # 01 奶白皮 + 白花
    "goji_wrap",                 # 02 绿皮 + 红果
    "renshen_veggie_wrap",       # 03 奶白皮 + 褐块
    "zisu_wrap",                 # 04 紫皮紫果
    "lingzhi_wrap",              # 05 橘红皮 + 红果
    "baizhu_wrap",               # 06 米白皮
    "roucongrong_wrap",          # 07 棕皮 + 金黄球
    "heshouwu_astragalus_wrap",  # 08 金皮 + 白花
    "fox_star_flower_wrap",      # 09 粉皮粉花
    "snow_lotus_wrap",           # 10 淡紫皮 + 紫果
    "ginseng_goji_wrap",         # 11 奶白皮 + 红果
    "yinyanghuo_wrap",           # 12 绿皮 + 黄花
]

# 最后一行 1~4 → 状态图标
EFFECT_TARGETS = [
    "herbs_heal",       # 13 三颗心
    "herbs_damage",     # 14 裂心
    "herbs_spawn",      # 15 紫色漩涡
    "herbs_belonging",  # 16 紫色星芒
]

BG_MIN = 244      # 三通道都不低于它
BG_CHROMA = 10    # 且彩度差不超过它


def is_bg(px):
    r, g, b = px
    return min(r, g, b) >= BG_MIN and max(r, g, b) - min(r, g, b) <= BG_CHROMA


def cut(cell):
    """cell: RGB 图 → RGBA，白底（从四边连通）抠成透明，再裁到内容外框。"""
    w, h = cell.size
    src = cell.load()
    alpha = [[255] * w for _ in range(h)]

    queue = deque()
    for x in range(w):
        for y in (0, h - 1):
            if is_bg(src[x, y]) and alpha[y][x]:
                alpha[y][x] = 0
                queue.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            if is_bg(src[x, y]) and alpha[y][x]:
                alpha[y][x] = 0
                queue.append((x, y))

    while queue:
        x, y = queue.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h and alpha[ny][nx] and is_bg(src[nx, ny]):
                alpha[ny][nx] = 0
                queue.append((nx, ny))

    drop_specks(alpha, w, h)

    out = cell.convert("RGBA")
    out.putalpha(Image.frombytes("L", (w, h), bytes(v for row in alpha for v in row)))
    return out.crop(out.getbbox())


def drop_specks(alpha, w, h, min_area=60):
    """压掉 JPEG 振铃留下的小碎点（星屑级的大块保留）。"""
    seen = [[False] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            if not alpha[y][x] or seen[y][x]:
                continue
            blob, stack = [], [(x, y)]
            seen[y][x] = True
            while stack:
                cx, cy = stack.pop()
                blob.append((cx, cy))
                for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                    if 0 <= nx < w and 0 <= ny < h and alpha[ny][nx] and not seen[ny][nx]:
                        seen[ny][nx] = True
                        stack.append((nx, ny))
            if len(blob) < min_area:
                for cx, cy in blob:
                    alpha[cy][cx] = 0


def to_icon(rgba, box=14):
    """等比缩进 box×box，居中放到 16×16，alpha 二值化。"""
    w, h = rgba.size
    scale = box / max(w, h)
    nw, nh = max(1, round(w * scale)), max(1, round(h * scale))

    r, g, b, a = rgba.split()
    flat = Image.merge("RGB", (r, g, b))
    # 先把 RGB 乘上 alpha（led 到黑 = 预乘），避免透明区的白被平均进来
    premul = Image.composite(flat, Image.new("RGB", flat.size, (0, 0, 0)), a)
    small = premul.resize((nw, nh), Image.BOX)
    mask = a.resize((nw, nh), Image.BOX).point(lambda v: 255 if v >= 128 else 0)

    # 反预乘：颜色除以覆盖率
    cov = a.resize((nw, nh), Image.BOX)
    out_rgb = Image.new("RGB", (nw, nh))
    sp, cp, op = small.load(), cov.load(), out_rgb.load()
    for y in range(nh):
        for x in range(nw):
            c = cp[x, y] / 255.0
            if c <= 0.02:
                op[x, y] = (0, 0, 0)
            else:
                pr, pg, pb = sp[x, y]
                op[x, y] = (min(255, round(pr / c)), min(255, round(pg / c)), min(255, round(pb / c)))

    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    icon.paste(out_rgb, ((16 - nw) // 2, (16 - nh) // 2), mask)
    return icon


def emit(sheet, row_y, x0, x1, out_dir, name, dry):
    cell = sheet.crop((x0 - MARGIN, row_y[0] - MARGIN, x1 + MARGIN, row_y[1] + MARGIN))
    cut_art = cut(cell)
    icon = to_icon(cut_art)
    if not dry:
        icon.save(os.path.join(out_dir, name + ".png"))
    print(f"{name:<28} content={cut_art.size}")
    return icon


def main():
    dry = "--dry" in sys.argv
    sheet = Image.open(SHEET).convert("RGB")
    done = 0

    for row, row_y in enumerate(ROWS):
        for col, (x0, x1) in enumerate(COLS):
            emit(sheet, row_y, x0, x1, OUT_DIR, TARGETS[row * 4 + col], dry)
            done += 1

    for col, (x0, x1) in enumerate(COLS):
        emit(sheet, ROW_EFFECTS, x0, x1, EFFECT_DIR, EFFECT_TARGETS[col], dry)
        done += 1

    print("dry run" if dry else f"written {done} files")


if __name__ == "__main__":
    main()
