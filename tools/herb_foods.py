#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
新增食物贴图（第 5 批建，第 6/7 批改为「只改内含物」）。

用户口径（第 7 批明确）：「用派 / 曲奇饼干 / 卷饼**只改内容**，没让你把整个贴图全改了」。
所以这里不再自己画饼，而是：

  * **曲奇**：直接以 `fox_star_flower_cookie.png` 为底 —— 饼身、烤边、明暗一个像素都不动，
    只把它的**内容**（顶上那簇绿叶 + 饼里的粉色颗粒）换成各药材的颜色；
  * **卷饼**：直接以 `renshen_veggie_wrap.png` 为底 —— 面包五档原样保留，
    只把**左端露出来的馅**换成各药材的颜色，再按需要在馅边补一两粒「根须 / 菌褶」。

判定「哪些像素算内容」用参考图的调色板做精确匹配（饼身 6 色 / 面包 5 色 = 底，
其余 = 内容），所以底图改版也不会把饼身涂花。

用法：
    python tools/herb_foods.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

COOKIE_BASE = "fox_star_flower_cookie.png"
WRAP_BASE = "renshen_veggie_wrap.png"

# 底图里属于「饼身 / 面包」的颜色（这些一律不动）
COOKIE_BODY = {
    (252, 236, 242), (250, 222, 232), (250, 206, 220),      # 奶白到浅粉
    (224, 172, 116), (196, 132, 80), (150, 92, 52),         # 烤边三档
}
WRAP_BREAD = {
    (138, 101, 30), (177, 145, 107), (221, 188, 124), (243, 216, 166), (100, 74, 23),
}


def load(name):
    im = Image.open(os.path.join(TEX, name)).convert("RGBA")
    return im, im.load()


def luminance(rgb):
    return (0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]) / 255.0


def recolor_content(src_name, dst_name, body_set, tones, accent_tones=None, hairs=()):
    """把「非底图颜色」的像素按明度重排到给定色阶；accent 给顶上那簇叶子单独用。"""
    im, px = load(src_name)
    cells = []
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if (r, g, b) in body_set:
                continue
            green = g > r + 15 and g > b + 15
            cells.append((x, y, (r, g, b), green))

    def paint(group, palette):
        group.sort(key=lambda c: luminance(c[2]))
        for i, (x, y, _rgb, _g) in enumerate(group):
            k = 0 if len(group) == 1 else i / (len(group) - 1)
            idx = int(round(k * (len(palette) - 1)))
            px[x, y] = palette[idx] + (255,)

    if accent_tones is None:
        paint(cells, tones)
    else:
        paint([c for c in cells if not c[3]], tones)
        paint([c for c in cells if c[3]], accent_tones)

    # 根须 / 菌褶：只在原本是面包的格子上补，不覆盖馅料
    for (x, y) in hairs:
        if 0 <= x < 16 and 0 <= y < 16:
            r, g, b, a = px[x, y]
            if a > 0 and (r, g, b) in body_set:
                px[x, y] = tones[0] + (255,)

    im.save(os.path.join(TEX, dst_name))
    print("wrote", dst_name)


def main():
    # ---------------- 曲奇：只换绿叶与颗粒 ----------------
    # 何首乌：颗粒＝深褐块根粒；顶上那簇叶换成一小块「块根皮」
    recolor_content(
        COOKIE_BASE, "heshouwu_cookie.png", COOKIE_BODY,
        tones=[(88, 48, 22), (128, 74, 38), (168, 106, 58)],
        accent_tones=[(74, 44, 22), (110, 68, 34), (146, 96, 52)],
    )

    # 菟丝子：颗粒＝琥珀小籽；顶上换成缠卷的金色藤
    recolor_content(
        COOKIE_BASE, "tusizi_cookie.png", COOKIE_BODY,
        tones=[(178, 116, 26), (226, 168, 52), (252, 220, 132)],
        accent_tones=[(120, 140, 44), (156, 176, 66), (198, 210, 96)],
    )

    # 天山雪莲：颗粒＝淡紫花屑；顶上换成紫粉花瓣 + 金心
    recolor_content(
        COOKIE_BASE, "snow_lotus_cookie.png", COOKIE_BODY,
        tones=[(168, 122, 196), (204, 158, 222), (234, 198, 240)],
        accent_tones=[(186, 96, 160), (216, 140, 190), (244, 206, 120)],
    )

    # ---------------- 卷饼：只换左端馅料 ----------------
    # 肉苁蓉：褐黄肉质茎 + 根须伸进面包
    recolor_content(
        WRAP_BASE, "roucongrong_wrap.png", WRAP_BREAD,
        tones=[(104, 62, 26), (150, 96, 44), (196, 138, 76), (226, 176, 112)],
        hairs=[(6, 9), (6, 10), (5, 12)],
    )

    # 灵芝：红棕菌片 + 金黄菌缘 + 一道菌褶
    recolor_content(
        WRAP_BASE, "lingzhi_wrap.png", WRAP_BREAD,
        tones=[(92, 32, 20), (142, 56, 34), (188, 92, 58), (228, 168, 74)],
        hairs=[(6, 9), (4, 12)],
    )


if __name__ == "__main__":
    main()
