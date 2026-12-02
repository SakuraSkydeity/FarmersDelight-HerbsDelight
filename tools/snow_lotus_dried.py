"""天山雪莲干（晒干）贴图 —— 从炮制品参考图里那张「没用到的叶片」改色而来。

参考图 19 味炮制品一共占了 20 格，其中绿色叶片画了两张一模一样的，
紫苏用掉一张，另一张空着。这里把那张空叶片抠出来，改成白 / 蓝白，
保留原来的明暗层次（光源方向不变），当作天山雪莲晒干后的样子。

流程与第 54 批那批炮制品一致：
白底贴边泛洪抠图 → 预乘 alpha → area 缩到 14 px → 反预乘 → alpha 二值化 → 居中 16×16。

用法：python tools/snow_lotus_dried.py
输出：src/main/resources/assets/skydeityherbs/textures/item/snow_lotus_dried.png
"""

from __future__ import annotations

import os
import sys
import colorsys
from collections import deque

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEET = os.path.join(os.path.expanduser("~"), ".workbuddy", "clipboard-images",
                     "clipboard-2026-11-26T15-28-59-289Z-102cb261.jpg")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs",
                   "textures", "item", "snow_lotus_dried.png")

# 冰白 / 蓝白：按「原图的明度」分档给色，明度高 = 白，明度低 = 蓝灰。
# 只换色相 / 饱和度、不动明度排序，所以高光位置、叶脉暗线、轮廓全跟原来一致。
# 每项：(明度位置 0~1, 色相, 饱和度, 明度)
TONES = [
    (0.00, 0.585, 0.40, 0.42),   # 轮廓：偏蓝的灰，压住形
    (0.22, 0.585, 0.30, 0.66),   # 暗部
    (0.45, 0.575, 0.18, 0.84),   # 中间调：淡蓝白
    (0.70, 0.570, 0.10, 0.93),   # 受光面
    (1.00, 0.560, 0.02, 1.00),   # 高光：近纯白
]


def load_sheet() -> Image.Image:
    if not os.path.exists(SHEET):
        sys.exit("参考图不在：" + SHEET)
    return Image.open(SHEET).convert("RGB")


def cell_grid(sheet: Image.Image) -> tuple[list[tuple[int, int]], list[tuple[int, int]]]:
    """按「空白行 / 空白列」把参考图切成网格，返回每个格子的 (x0,x1) 与 (y0,y1)。"""
    mask = sheet.convert("L").point(lambda v: 0 if v >= 240 else 255)
    cols = mask.resize((sheet.width, 1), Image.BOX)
    rows = mask.resize((1, sheet.height), Image.BOX)

    def runs(band, length):
        vals = [band.getpixel((i, 0) if band.width > 1 else (0, i)) for i in range(length)]
        out, start = [], None
        for i, v in enumerate(vals):
            filled = v > 6
            if filled and start is None:
                start = i
            elif not filled and start is not None:
                if i - start > 24:
                    out.append((start, i))
                start = None
        if start is not None:
            out.append((start, length))
        return out

    return runs(cols, sheet.width), runs(rows, sheet.height)


def cut_icon(sheet: Image.Image, x0: int, y0: int, x1: int, y1: int) -> Image.Image:
    """抠出一格：白底从四边泛洪，剩下的按原尺寸裁出。"""
    pad = 6
    box = (max(0, x0 - pad), max(0, y0 - pad), min(sheet.width, x1 + pad), min(sheet.height, y1 + pad))
    crop = sheet.crop(box).convert("RGB")
    w, h = crop.size

    marked = crop.copy()
    for seed in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]:
        ImageDraw.floodfill(marked, seed, (255, 0, 255), thresh=32)

    mask = Image.new("L", (w, h), 255)
    px, mk = marked.load(), mask.load()
    for y in range(h):
        for x in range(w):
            if px[x, y] == (255, 0, 255):
                mk[x, y] = 0
    return crop, mask


def shrink(icon: Image.Image, mask: Image.Image, size: int = 14) -> Image.Image:
    """预乘 → BOX 缩到 size → 反预乘 → alpha 二值化 → 居中放进 16×16。"""
    w, h = icon.size
    src, mk = icon.load(), mask.load()
    pre = Image.new("RGB", (w, h), (0, 0, 0))
    d = pre.load()
    for y in range(h):
        for x in range(w):
            r, g, b = src[x, y]
            a = mk[x, y] / 255.0
            d[x, y] = (round(r * a), round(g * a), round(b * a))

    small = pre.resize((size, size), Image.BOX)
    smask = mask.resize((size, size), Image.BOX)
    sp, sk = small.load(), smask.load()

    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    op = out.load()
    for y in range(size):
        for x in range(size):
            a = sk[x, y]
            if a < 128:
                continue
            af = a / 255.0
            r, g, b = sp[x, y]
            op[x, y] = (min(255, round(r / af)), min(255, round(g / af)), min(255, round(b / af)), 255)

    canvas = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    canvas.alpha_composite(out, ((16 - size) // 2, (16 - size) // 2))
    return canvas


def drop_specks(im: Image.Image, min_area: int = 3) -> Image.Image:
    """删掉孤立碎点（JPEG 振铃 / 缩放毛刺）。"""
    w, h = im.size
    px = im.load()
    seen = [[False] * h for _ in range(w)]
    for y in range(h):
        for x in range(w):
            if seen[x][y] or px[x, y][3] == 0:
                continue
            q = deque([(x, y)])
            seen[x][y] = True
            pts = []
            while q:
                cx, cy = q.popleft()
                pts.append((cx, cy))
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < w and 0 <= ny < h and not seen[nx][ny] and px[nx, ny][3] > 0:
                            seen[nx][ny] = True
                            q.append((nx, ny))
            if len(pts) < min_area:
                for cx, cy in pts:
                    px[cx, cy] = (0, 0, 0, 0)
    return im


def recolor(im: Image.Image) -> Image.Image:
    """把绿叶换成冰白：只按原图明度重新上色，明暗排序（= 光源方向）不动。

    明度用 max(R,G,B) 来算 —— 叶片是绿色，用 luma 会把黄绿压得偏暗，
    绿色通道的峰值才对应画师实际铺的「亮部」。
    """
    px = im.load()
    w, h = im.size
    vals = [max(px[x, y][:3]) / 255.0 for y in range(h) for x in range(w) if px[x, y][3]]
    lo, hi = min(vals), max(vals)
    span = max(1e-6, hi - lo)

    def tone(t: float) -> tuple[int, int, int]:
        t = max(0.0, min(1.0, t))
        for i in range(len(TONES) - 1):
            t0, h0, s0, v0 = TONES[i]
            t1, h1, s1, v1 = TONES[i + 1]
            if t <= t1:
                k = (t - t0) / max(1e-6, t1 - t0)
                hue, sat, val = h0 + (h1 - h0) * k, s0 + (s1 - s0) * k, v0 + (v1 - v0) * k
                r, g, b = colorsys.hsv_to_rgb(hue, sat, val)
                return round(r * 255), round(g * 255), round(b * 255)
        r, g, b = colorsys.hsv_to_rgb(TONES[-1][1], TONES[-1][2], TONES[-1][3])
        return round(r * 255), round(g * 255), round(b * 255)

    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    op = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            t = (max(r, g, b) / 255.0 - lo) / span
            op[x, y] = tone(t) + (255,)
    return out


def main() -> None:
    sheet = load_sheet()
    xs, ys = cell_grid(sheet)
    print("列:", xs)
    print("行:", ys)

    # 参考图第 3 行（索引 2）第 3 列（索引 2）就是那张没用到的重复叶片
    x0, x1 = xs[2]
    y0, y1 = ys[2]
    icon, mask = cut_icon(sheet, x0, y0, x1, y1)
    small = drop_specks(shrink(icon, mask))
    out = recolor(small)
    out.save(OUT)
    print("写入", OUT)

    # 预览（临时目录，不入库）
    preview = Image.new("RGBA", (16 * 12 * 2 + 24, 16 * 12), (255, 255, 255, 255))
    preview.alpha_composite(small.resize((16 * 12, 16 * 12), Image.NEAREST), (0, 0))
    preview.alpha_composite(out.resize((16 * 12, 16 * 12), Image.NEAREST), (16 * 12 + 24, 0))
    tmp = os.path.join(os.environ.get("TEMP", "."), "snow_lotus_dried_preview.png")
    preview.convert("RGB").save(tmp)
    print("预览", tmp)


if __name__ == "__main__":
    main()
