#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
玄枢厨具贴图生成。

把农夫乐事的厨锅 / 炉灶贴图**按明度重映射**成「淡紫粉 + 星辰」色阶。

口径（按用户历次反馈定的）：
  * **整体要淡**：色阶从紫灰起步但很快抬到粉紫，不能压成一片暗紫；
  * **白色不纯白**：最亮那一档是粉白（255,236,248），不是白纸；
  * **星辰**：1 px 亮芯 + 对角淡晕，不做十字（16×16 下十字像加号）；
  * **炉灶火焰要显眼**：`stove_*_on` 里「暖且亮」的像素（r-b ≥ 100 且 r ≥ 140）
    单独走一条**高饱和品红**色阶，和周围的淡紫砖墙拉开距离；
    这条判据不会误伤砖块（砖的 r-b 只有 60~80）。

界面不再出底图 —— 厨锅界面改成**代码画**的 AE 亮色风（见 `XuanShuCookingPotScreen`
里的调色板），所以这里只产方块贴图。

用法：
    python tools/xuanshu_kitchen.py

源目录：.none/FarmersDelight/src/main/resources/assets/farmersdelight/textures/block/
输出：src/main/resources/assets/skydeityherbs/textures/block/
"""
import os
import shutil

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, ".none", "FarmersDelight", "src", "main", "resources",
                   "assets", "farmersdelight", "textures", "block")
OUT_BLOCK = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "block")

# ---------------------------------------------------------------- 淡紫粉色阶
# 明度 0 → 1 的取样点：(位置, R, G, B)。整体比第一版抬亮两档、粉调更足。
RAMP = [
    (0.00, 60, 40, 82),
    (0.16, 86, 58, 112),
    (0.32, 118, 82, 148),
    (0.46, 148, 104, 176),
    (0.60, 178, 128, 198),
    (0.72, 206, 154, 214),
    (0.84, 230, 182, 228),
    (0.93, 246, 212, 240),
    (1.00, 255, 236, 248),
]

# ---------------------------------------------------------------- 火焰色阶（品红）
FIRE = [
    (0.00, 150, 34, 104),
    (0.35, 208, 56, 150),
    (0.62, 240, 92, 184),
    (0.82, 255, 138, 212),
    (1.00, 255, 216, 246),
]

STAR_CORE = (255, 246, 255)
STAR_HALO = (236, 196, 240)

# 火焰判据：够暖（r-b ≥ 100）且够亮（r ≥ 140）。砖块的 r-b 只有 60~80，不会被误判。
FIRE_RB = 100
FIRE_R = 140


def ramp_lookup(ramp, t):
    t = 0.0 if t < 0.0 else (1.0 if t > 1.0 else t)
    for i in range(len(ramp) - 1):
        p0, r0, g0, b0 = ramp[i]
        p1, r1, g1, b1 = ramp[i + 1]
        if p0 <= t <= p1:
            k = 0.0 if p1 == p0 else (t - p0) / (p1 - p0)
            return (int(r0 + (r1 - r0) * k + 0.5),
                    int(g0 + (g1 - g0) * k + 0.5),
                    int(b0 + (b1 - b0) * k + 0.5))
    return ramp[-1][1:]


def luminance(r, g, b):
    return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0


def recolor(im, stars=0, seed=1, fire=False):
    """按感知明度重映射到淡紫粉色阶；alpha 原样保留。

    贴图先在**自身**的不透明像素里把明度拉伸到 0..1 再上色阶 ——
    农夫乐事的金属色集中在中间调，直接映射会糊成一整片紫。
    """
    im = im.convert("RGBA")
    px = im.load()
    w, h = im.size

    lums = [luminance(*px[x, y][:3]) for y in range(h) for x in range(w) if px[x, y][3] > 0]
    if lums:
        lums.sort()
        lo = lums[int(len(lums) * 0.04)]
        hi = lums[min(len(lums) - 1, int(len(lums) * 0.96))]
    else:
        lo, hi = 0.0, 1.0
    span = max(0.06, hi - lo)

    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            t = (luminance(r, g, b) - lo) / span
            if fire and (r - b) >= FIRE_RB and r >= FIRE_R:
                nr, ng, nb = ramp_lookup(FIRE, t)
            else:
                nr, ng, nb = ramp_lookup(RAMP, t)
            px[x, y] = (nr, ng, nb, a)

    # 星辰：在「不透明且不太暗」的像素里按固定伪随机挑几颗
    if stars > 0:
        cand = [(x, y) for y in range(1, h - 1) for x in range(1, w - 1)
                if px[x, y][3] > 200 and sum(px[x, y][:3]) > 400]
        if cand:
            st = seed
            picked = []
            for _ in range(stars * 8):
                st = (st * 1103515245 + 12345) & 0x7FFFFFFF
                p = cand[st % len(cand)]
                if all(abs(p[0] - q[0]) + abs(p[1] - q[1]) > 3 for q in picked):
                    picked.append(p)
                if len(picked) >= stars:
                    break
            for (x, y) in picked:
                # 一颗星 = 1 个亮芯 + 对角线上一颗淡晕，不做十字
                for dx, dy in ((1, 1), (-1, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and px[nx, ny][3] > 0:
                        px[nx, ny] = STAR_HALO + (255,)
                px[x, y] = STAR_CORE + (255,)
    return im


def recolor_animated(src_name, dst_name, stars, seed):
    """带 .mcmeta 的动画贴图：逐帧重映射，并把 mcmeta 原样抄过去。"""
    src = os.path.join(SRC, src_name)
    dst = os.path.join(OUT_BLOCK, dst_name)
    im = Image.open(src)
    w, h = im.size
    if h > w:
        out = Image.new("RGBA", (w, h))
        for i in range(h // w):
            frame = recolor(im.crop((0, i * w, w, (i + 1) * w)), stars, seed + i, fire=True)
            out.paste(frame, (0, i * w))
        out.save(dst)
    else:
        recolor(im, stars, seed, fire=True).save(dst)
    meta = src + ".mcmeta"
    if os.path.exists(meta):
        shutil.copyfile(meta, dst + ".mcmeta")


def main():
    os.makedirs(OUT_BLOCK, exist_ok=True)

    # 厨锅：五张 16×16（侧面 / 顶面 / 底面 / 勺与把手 / 提手）+ 托盘两张
    for src_name, dst_name, stars, seed in [
        ("cooking_pot_side.png", "xuanshu_pot_side.png", 3, 11),
        ("cooking_pot_top.png", "xuanshu_pot_top.png", 4, 23),
        ("cooking_pot_bottom.png", "xuanshu_pot_bottom.png", 1, 37),
        ("cooking_pot_parts.png", "xuanshu_pot_parts.png", 0, 0),
        ("cooking_pot_handle.png", "xuanshu_pot_handle.png", 1, 51),
        ("heating_tray_top.png", "xuanshu_tray_top.png", 1, 131),
        ("heating_tray_side.png", "xuanshu_tray_side.png", 0, 0),
    ]:
        recolor(Image.open(os.path.join(SRC, src_name)), stars, seed).save(
            os.path.join(OUT_BLOCK, dst_name))

    # 炉灶：正面 / 侧面 / 顶面 / 底面是静图；带 _on 的是动画（6 帧 / 4 帧），火焰单独上色
    for src_name, dst_name, stars, seed in [
        ("stove_front.png", "xuanshu_stove_front.png", 2, 61),
        ("stove_side.png", "xuanshu_stove_side.png", 3, 71),
        ("stove_top.png", "xuanshu_stove_top.png", 2, 83),
        ("stove_bottom.png", "xuanshu_stove_bottom.png", 1, 97),
    ]:
        recolor(Image.open(os.path.join(SRC, src_name)), stars, seed).save(
            os.path.join(OUT_BLOCK, dst_name))

    recolor_animated("stove_front_on.png", "xuanshu_stove_front_on.png", 2, 103)
    recolor_animated("stove_top_on.png", "xuanshu_stove_top_on.png", 2, 109)

    print("done: 玄枢厨具方块贴图已生成（淡紫粉 + 品红火焰）")


if __name__ == "__main__":
    main()
