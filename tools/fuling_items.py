#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
白术 / 紫苏 / 鸡血藤 / 乌头附子 / 茯苓 的物品图标（32×32）。

素材是 AI 出的：主体没问题，但左右各挂着一道**半透明的暗橄榄色弧线**（背景残留，
alpha 大多在 40~160、饱和度很低）。这里只抠「alpha < 245 且几乎无彩色」的像素（实心主体 alpha 都是 255，不会被动到），
主体的实心部分与彩色抗锯齿边一律保留。

用法：
    python tools/fuling_items.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = r"D:/.codepy/trea/slash/texture/mc_chinese_crops_textures/fuling"
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "item")

ITEMS = {
    "bai_zhu": "baizhu",
    "zi_su": "zisu",
    "ji_xue_teng": "jixueteng",
    "fu_zi": "wutou_fuzi",
    "fu_ling": "fuling",
}


def clean(im):
    px = im.load()
    # 1) 半透明、几乎无彩色的雾（alpha 245 以下）
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if 0 < a < 245 and (max(r, g, b) - min(r, g, b)) < 35:
                px[x, y] = (0, 0, 0, 0)

    # 2) 残在边上的低饱和半透明像素（贴着透明的），再剥一圈
    strip = []
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0 or a >= 250 or (max(r, g, b) - min(r, g, b)) >= 45:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < im.width and 0 <= ny < im.height) or px[nx, ny][3] == 0:
                    strip.append((x, y))
                    break
    for (x, y) in strip:
        px[x, y] = (0, 0, 0, 0)


def main():
    for src, dst in ITEMS.items():
        im = Image.open(os.path.join(SRC, src + ".png")).convert("RGBA")
        clean(im)
        im.save(os.path.join(OUT, dst + ".png"))
        print("wrote", dst + ".png", im.size)


if __name__ == "__main__":
    main()
