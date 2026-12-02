#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
曲奇贴图修整（16×16）。

问题：除了狐星花曲奇，其余曲奇的左上角药材装饰是「浮」在饼干外面的 —— 装饰块伸到
x=0 / y=0 的画布边缘，和饼干之间留着一圈透明缝，看起来像缺了一块，整体也比狐星花
那枚大一圈。

做法（以狐星花曲奇为样板）：

  1. 直接拿狐星花的 alpha 剪影当目标轮廓（它是一枚完整的、四周留 1 px 的圆饼，
     叶子是压在饼边上而不是浮在外面的）；
  2. 原图有像素 → 保留原色（装饰保留自己的形状与配色，只是被收进轮廓里）；
  3. 轮廓内原本透明的格子（也就是那些「空白」）→ 用同一行左右镜像过来的饼边颜色补上，
     补出来的是烘烤过的饼沿，不会打破明暗关系；
  4. 轮廓外的一律清空（顺手清掉 x=0 / y=0 上那几粒飘着的浮点）。

用法：
    python tools/cookie_fix.py            # 写入贴图
    python tools/cookie_fix.py --preview  # 只出对比图，不写盘
"""
import os
import sys
import tempfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

W = H = 16
REF = "fox_star_flower_cookie.png"
TARGETS = [
    "ambergris_cookie.png",
    "goji_cookie.png",
    "heshouwu_cookie.png",
    "qilinjie_cookie.png",
    "snow_lotus_cookie.png",
    "tusizi_cookie.png",
]


def mask_of(img):
    px = img.load()
    return {(x, y) for y in range(H) for x in range(W) if px[x, y][3] > 0}


def fix(img, mask):
    px = img.load()
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    opx = out.load()

    for (x, y) in sorted(mask):
        if px[x, y][3] > 0:
            opx[x, y] = px[x, y]
            continue

        # 轮廓内、原图是空的 → 找颜色补
        color = None
        for dx in (1, -1, 2, -2, 3, -3, 4, -4):
            mx = x + dx
            if 0 <= mx < W and (mx, y) in mask and px[mx, y][3] > 0:
                color = px[mx, y]
                break
        if color is None:
            for dy in (1, -1, 2, -2):                      # 同列上下找
                my = y + dy
                if 0 <= my < H and (x, my) in mask and px[x, my][3] > 0:
                    color = px[x, my]
                    break
        if color is None:
            continue
        opx[x, y] = color
    return out


def preview(imgs, path):
    S = 24
    names = [REF] + TARGETS
    sheet = Image.new("RGB", (len(names) * (W * S + 8) + 8, H * S + 30), (118, 118, 128))
    for i, (name, im) in enumerate(zip(names, imgs)):
        bg = Image.new("RGBA", (W * S, H * S))
        bpx = bg.load()
        for y in range(H * S):
            for x in range(W * S):
                c = ((x // S + y // S) % 2) * 28 + 152
                bpx[x, y] = (c, c, c, 255)
        bg.alpha_composite(im.resize((W * S, H * S), Image.NEAREST))
        sheet.paste(bg.convert("RGB"), (8 + i * (W * S + 8), 24))
    sheet.save(path)


def main():
    dry = "--preview" in sys.argv
    ref = Image.open(os.path.join(TEX, REF)).convert("RGBA")
    mask = mask_of(ref)
    print("ref mask px:", len(mask))

    imgs = []
    for name in TARGETS:
        src = Image.open(os.path.join(TEX, name)).convert("RGBA")
        fixed = fix(src, mask)
        imgs.append(fixed)
        if not dry:
            bak = os.path.join(ROOT, "tools", "_bak_textures", name)
            if not os.path.exists(bak):
                src.save(bak)
            fixed.save(os.path.join(TEX, name))
        print("%-24s %d -> %d px" % (name, len(mask_of(src)), len(mask_of(fixed))))

    preview([ref] + imgs, os.path.join(tempfile.gettempdir(), "cookies_fixed.png"))
    print("preview ->", os.path.join(tempfile.gettempdir(), "cookies_fixed.png"), "(dry run)" if dry else "")


if __name__ == "__main__":
    main()
