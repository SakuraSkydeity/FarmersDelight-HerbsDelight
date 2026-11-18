#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
玄枢骨粉贴图（第 6 批）。

取**原版骨粉**（`assets/minecraft/textures/item/bone_meal.png`，16×16 灰度）的剪影与明暗，
按「蓝紫 → 浅蓝白」的色阶重上色，再点两颗星 —— 与厨具贴图是同一套「星辰」口径，
颜色换成蓝紫（骨粉本身是冷色粉末，蓝紫比粉紫更像「粉」）。

原图从本机 Minecraft 客户端 jar 里读：
    ~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar
取不到就报错（不要凭空画，用户要的就是原版那撮粉）。

用法：
    python tools/xuanshu_bonemeal.py
"""
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item",
                   "xuanshu_bone_meal.png")

CLIENT_JAR = os.path.expanduser(
    "~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar")
ENTRY = "assets/minecraft/textures/item/bone_meal.png"

# 蓝紫色阶：暗 → 亮
RAMP = [
    (0.00, 28, 24, 62),
    (0.22, 52, 44, 108),
    (0.42, 80, 66, 152),
    (0.62, 112, 94, 192),
    (0.80, 148, 132, 224),
    (0.92, 186, 176, 244),
    (1.00, 224, 218, 252),
]

STAR_CORE = (246, 244, 255)
STAR_HALO = (176, 168, 230)


def ramp_color(t):
    t = 0.0 if t < 0.0 else (1.0 if t > 1.0 else t)
    for i in range(len(RAMP) - 1):
        p0, r0, g0, b0 = RAMP[i]
        p1, r1, g1, b1 = RAMP[i + 1]
        if p0 <= t <= p1:
            k = 0.0 if p1 == p0 else (t - p0) / (p1 - p0)
            return (int(r0 + (r1 - r0) * k + 0.5),
                    int(g0 + (g1 - g0) * k + 0.5),
                    int(b0 + (b1 - b0) * k + 0.5))
    return RAMP[-1][1:]


def main():
    if not os.path.exists(CLIENT_JAR):
        raise SystemExit("找不到客户端 jar：" + CLIENT_JAR)
    with zipfile.ZipFile(CLIENT_JAR) as zf:
        import io
        data = zf.read(ENTRY)

    src = Image.open(io.BytesIO(data)).convert("RGBA")
    px = src.load()
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    op = out.load()

    # 原图是灰度：按自身明度拉伸到 0..1 再上蓝紫色阶
    lums = [px[x, y][0] / 255.0 for y in range(16) for x in range(16) if px[x, y][3] > 0]
    lo, hi = (min(lums), max(lums)) if lums else (0.0, 1.0)
    span = max(0.15, hi - lo)

    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            t = ((r + g + b) / 3.0 / 255.0 - lo) / span
            nr, ng, nb = ramp_color(t)
            op[x, y] = (nr, ng, nb, a)

    # 两颗星（1 px 亮芯 + 对角淡晕）
    for (x, y) in [(5, 4), (10, 9)]:
        for dx, dy in ((1, 1), (-1, 1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and op[nx, ny][3] > 0:
                op[nx, ny] = STAR_HALO + (255,)
        if op[x, y][3] > 0:
            op[x, y] = STAR_CORE + (255,)

    out.save(OUT)
    print("写出", os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
