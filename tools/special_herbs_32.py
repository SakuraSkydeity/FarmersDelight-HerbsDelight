#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
狐星花 / 幸运四叶草：32×32 原生像素图（第 57 批重画）。

这两张以前是 16×16 画完再放大两倍塞进 32，游戏里就是一块块 2×2 的方砖，
和其他 32×32 的药材放在一起明显糙一档。这次按 32 直接画：

  * 形状用极坐标算（花瓣 = 五个泪滴、四叶草 = 四个心形叶 + 花心 + 弯茎）；
  * 每个像素做 3×3 超采样求覆盖率，边缘按覆盖率二值化 —— 保持 MC 的硬边；
  * 明暗按「左上受光」算，每个部位给 4~5 档色阶，最后一步把所有颜色吸附到这组色阶上，
    不产生过渡色。

用法：python tools/special_herbs_32.py
"""
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/skydeityherbs/textures/item")

S = 3              # 每个像素的超采样边长
N = 32

# ---- 狐星花：粉花五瓣 ----
FOX = [
    (255, 236, 246),   # 0 高光
    (252, 198, 220),   # 1 亮
    (240, 158, 190),   # 2 中间
    (214, 108, 150),   # 3 暗
    (170, 58, 106),    # 4 更深
]
FOX_CORE = [(196, 34, 92), (140, 16, 66)]
FOX_LEAF = [(148, 196, 112), (104, 164, 82), (64, 118, 58)]
FOX_EDGE = (104, 36, 66)

# ---- 四叶草：四片心形叶 + 黄花心 ----
CLOVER = [
    (176, 218, 128),   # 0 高光
    (138, 194, 100),   # 1 亮
    (104, 168, 80),    # 2 中间
    (74, 134, 60),     # 3 暗
    (50, 100, 44),     # 4 更深
]
CLOVER_FLOWER = [(255, 232, 140), (248, 206, 92), (222, 168, 56)]
CLOVER_EDGE = (34, 66, 30)


def cover(fn):
    """覆盖率图：fn(x, y)（0..32 的浮点坐标）返回 True 记 1/9。"""
    grid = [[0.0] * N for _ in range(N)]
    for py in range(N):
        for px_ in range(N):
            hit = 0
            for sy in range(S):
                for sx in range(S):
                    x = px_ + (sx + 0.5) / S
                    y = py + (sy + 0.5) / S
                    if fn(x, y):
                        hit += 1
            grid[py][px_] = hit / (S * S)
    return grid


def ramp_color(ramp, t, shade):
    """t：0 外 → 1 内；shade：0..1 受光程度。取色阶里最近的一档。"""
    idx = (1.0 - shade) * 0.55 + (1.0 - t) * 0.45
    i = max(0, min(len(ramp) - 1, round(idx * (len(ramp) - 1))))
    return ramp[i]


def fox_mask(x, y):
    """五瓣花：五片圆头花瓣 + 花心 + 左上角一片叶子 + 一截短梗。"""
    cx, cy = 15.5, 15.0
    dx, dy = x - cx, y - cy
    if math.hypot(dx, dy) <= 3.1:                     # 花心
        return True
    for k in range(5):                                # 五片花瓣
        a = -math.pi / 2 + k * 2 * math.pi / 5
        u = dx * math.cos(a) + dy * math.sin(a)       # 沿花瓣方向
        v = -dx * math.sin(a) + dy * math.cos(a)      # 垂直花瓣方向
        if ((u - 6.4) / 5.9) ** 2 + (v / 3.5) ** 2 <= 1.0:
            return True
    if math.hypot(x - 6.0, y - 24.6) < 4.4:           # 叶子
        return True
    if 3.0 <= math.hypot(dx, dy) <= 12.4:             # 通向叶子的短梗
        if math.hypot(x - 9.2, y - 21.2) < 1.25:
            return True
    return False


def fox_leaf(x, y):
    return math.hypot(x - 6.0, y - 24.6) < 4.4


def clover_mask(x, y):
    """四叶草：四片心形叶（尖朝花心）+ 花心 + 弯茎。"""
    cx, cy = 16.0, 15.0
    dx, dy = x - cx, y - cy
    if math.hypot(dx, dy) <= 3.3:                     # 花心（黄）
        return True
    for k in range(4):                                # 四片心叶
        a = math.pi / 4 + k * math.pi / 2
        u = dx * math.cos(a) + dy * math.sin(a)
        v = -dx * math.sin(a) + dy * math.cos(a)
        if math.hypot(u - 7.4, v - 2.3) <= 3.3:
            return True
        if math.hypot(u - 7.4, v + 2.3) <= 3.3:
            return True
        # 朝花心方向的尖角：一个从 (2.2, 0) 张到两圆之间的三角
        if 2.0 <= u <= 7.4 and abs(v) <= (u - 2.0) * 0.72:
            return True
    if 2.6 <= dy <= 16.5:                             # 茎
        t = (dy - 2.6) / 13.9
        sx = math.sin(t * 2.2) * 2.4 - t * 1.6
        if abs(dx - sx) < 1.6:
            return True
    return False


def clover_flower(x, y):
    return math.hypot(x - 16.0, y - 15.0) < 3.3


def fox_leaf_zone(x, y):
    return fox_leaf(x, y)


def build():
    # ---------------- 狐星花 ----------------
    cov = cover(fox_mask)
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()
    for y in range(N):
        for x in range(N):
            c = cov[y][x]
            if c < 0.34:
                continue
            if fox_leaf_zone(x + 0.5, y + 0.5):
                t = math.hypot(x + 0.5 - 5.0, y + 0.5 - 24.5) / 4.6
                shade = max(0.0, min(1.0, 0.95 - (x / N) * 0.35 - (y / N) * 0.15))
                color = ramp_color(FOX_LEAF, 1 - t, shade)
            else:
                d = math.hypot(x + 0.5 - 15.5, y + 0.5 - 14.0) / 12.6
                shade = max(0.0, min(1.0, 1.0 - ((x + y) / (2 * N)) * 0.85))
                color = ramp_color(FOX, 1 - d * 0.75, shade)
            px[x, y] = color + (255,)

    # 花心：暗红 + 一粒高光
    for y in range(N):
        for x in range(N):
            if px[x, y][3] == 0:
                continue
            d = math.hypot(x + 0.5 - 15.5, y + 0.5 - 14.0)
            if d < 2.6:
                px[x, y] = FOX_CORE[0] + (255,)
            elif d < 3.6:
                px[x, y] = FOX_CORE[1] + (255,)
    px[15, 13] = FOX[0] + (255,)
    px[14, 13] = FOX[0] + (255,)

    # 描边：紧贴透明的一圈压深
    edge = []
    for y in range(N):
        for x in range(N):
            if px[x, y][3] == 0:
                continue
            nb = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if any(not (0 <= nx < N and 0 <= ny < N) or px[nx, ny][3] == 0 for nx, ny in nb):
                edge.append((x, y))
    for x, y in edge:
        r, g, b, _ = px[x, y]
        lr, lg, lb = FOX_EDGE
        px[x, y] = ((r * 2 + lr) // 3, (g * 2 + lg) // 3, (b * 2 + lb) // 3, 255)
    # 叶脉 / 花瓣分层：从花心往外两道暗线
    for k in range(5):
        a = -math.pi / 2 + k * 2 * math.pi / 5
        for r in range(4, 11):
            x = int(15.5 + math.cos(a) * r)
            y = int(14.0 + math.sin(a) * r)
            if 0 <= x < N and 0 <= y < N and px[x, y][3]:
                px[x, y] = FOX[3] + (255,)
    img.save(os.path.join(OUT, "fox_star_flower.png"))
    print("wrote fox_star_flower.png")

    # ---------------- 四叶草 ----------------
    cov = cover(clover_mask)
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()
    for y in range(N):
        for x in range(N):
            if cov[y][x] < 0.34:
                continue
            fx, fy = x + 0.5, y + 0.5
            if clover_flower(fx, fy):
                t = math.hypot(fx - 16.0, fy - 14.5) / 3.2
                px[x, y] = ramp_color(CLOVER_FLOWER, 1 - t, 0.9) + (255,)
                continue
            d = min(math.hypot(fx - 16.0 - math.cos(math.pi / 4 + k * math.pi / 2) * 6.4,
                               fy - 14.5 - math.sin(math.pi / 4 + k * math.pi / 2) * 6.4) / 5.6
                    for k in range(4))
            shade = max(0.0, min(1.0, 1.0 - ((fx + fy) / (2 * N)) * 0.8))
            if fy > 26 and abs(fx - (16 + math.sin((fy - 16.5) / 13.5 * 2.4) * 2.6)) > 0.9:
                # 茎
                px[x, y] = CLOVER[3] + (255,)
                continue
            px[x, y] = ramp_color(CLOVER, d, shade) + (255,)

    # 叶脉：从花心向四片叶各一道亮线
    for k in range(4):
        a = math.pi / 4 + k * math.pi / 2
        for r in range(4, 12):
            x = int(16 + math.cos(a) * r)
            y = int(14.5 + math.sin(a) * r)
            if 0 <= x < N and 0 <= y < N and px[x, y][3]:
                px[x, y] = CLOVER[1] + (255,)
    # 花心的四粒花瓣尖
    for dx, dy in ((-1, -3), (3, -1), (1, 3), (-3, 1)):
        px[16 + dx, 14 + dy] = CLOVER_FLOWER[1] + (255,)

    edge = []
    for y in range(N):
        for x in range(N):
            if px[x, y][3] == 0:
                continue
            nb = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if any(not (0 <= nx < N and 0 <= ny < N) or px[nx, ny][3] == 0 for nx, ny in nb):
                edge.append((x, y))
    for x, y in edge:
        r, g, b, _ = px[x, y]
        px[x, y] = ((r + CLOVER_EDGE[0] * 2) // 3, (g + CLOVER_EDGE[1] * 2) // 3,
                    (b + CLOVER_EDGE[2] * 2) // 3, 255)
    img.save(os.path.join(OUT, "lucky_clover.png"))
    print("wrote lucky_clover.png")


if __name__ == "__main__":
    build()
