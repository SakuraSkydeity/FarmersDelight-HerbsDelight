#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
白术 / 茯苓 / 乌头附子 / 鸡血藤 的生长图（16×16，各 3 阶段）。

素材包里的生长图是 AI 出的、整张盖着一层灰绿雾（alpha 40~200），按前几批的做法
「只留实体像素」会把植株打碎成飞散的绿点 —— 这批索性**重画**：
沿用项目里其它作物的画法（竖茎 + 成对的叶簇 + 根部特征），颜色取自各自的药材：

  * 白术：绿茎叶 + 基部米白块根；
  * 茯苓：绿茎叶 + 基部灰白苓块（不长地上茎那么高）；
  * 乌头附子：绿茎叶 + 深褐块根 + 顶端蓝紫小花；
  * 鸡血藤：绿茎叶 + 暗红藤蔓缠绕 + 红色豆荚。

用法：
    python tools/fuling_crops.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures", "block")

W = H = 16
GROUND = 14

GREEN = {"d": (46, 78, 26), "m": (74, 118, 38), "l": (104, 152, 54), "h": (140, 188, 84)}
STEM = {"d": (84, 56, 26), "m": (118, 80, 38)}
CREAM = {"d": (176, 154, 120), "m": (214, 196, 160), "l": (240, 228, 200)}
RED = {"d": (110, 18, 24), "m": (158, 34, 34), "l": (196, 62, 52)}
PURPLE = {"d": (82, 48, 112), "m": (122, 80, 158), "l": (166, 124, 200)}


def px(im, x, y, color):
    if 0 <= x < W and 0 <= y < H:
        im.putpixel((x, y), color + (255,))


def stem(im, x, top, bottom, woody=False):
    """草本用绿茎，木质藤本（鸡血藤）才用褐茎。"""
    for y in range(top, bottom + 1):
        px(im, x, y, STEM["m"] if woody else GREEN["m"])
    px(im, x, bottom, STEM["d"] if woody else GREEN["d"])


def leaf(im, x, y, direction, pal, length=2, tip="h"):
    """一片斜向上的叶子（长度 2~3），末端提亮，叶根下方压暗一格。"""
    for i in range(length):
        lx, ly = x + i * direction, y - i
        px(im, lx, ly, pal[tip] if i == length - 1 else pal["l"])
    px(im, x, y + 1, pal["d"])


def stage0(im, x, pal, feature=None, woody=False):
    stem(im, x, GROUND - 4, GROUND, woody)
    leaf(im, x - 1, GROUND - 3, -1, pal)
    leaf(im, x + 1, GROUND - 4, 1, pal)
    if feature:
        feature(im, 0)


def stage1(im, x, pal, feature=None, woody=False):
    stem(im, x, GROUND - 8, GROUND, woody)
    for dy, d, n in ((3, 1, 2), (5, -1, 3), (7, 1, 2), (8, -1, 2)):
        leaf(im, x + d if d > 0 else x - 1, GROUND - dy, d, pal, n)
    if feature:
        feature(im, 1)


def stage2(im, x, pal, feature=None, woody=False):
    stem(im, x, GROUND - 11, GROUND, woody)
    for dy, d, n in ((2, -1, 3), (4, 1, 3), (6, -1, 2), (8, 1, 3), (10, -1, 2)):
        leaf(im, x + d if d > 0 else x - 1, GROUND - dy, d, pal, n)
    if feature:
        feature(im, 2)


# ------------------------------------------------------------------ 各自的「根部 / 顶部特征」
def baizhu_feature(im, stage):
    if stage == 0:
        return
    y = GROUND + 1 if stage == 1 else GROUND + 2
    if stage == 1:
        px(im, 8, GROUND + 1, CREAM["m"])
        px(im, 9, GROUND + 1, CREAM["d"])
    else:
        for (dx, dy) in ((0, 0), (1, 0), (-1, 0), (0, -1), (1, 1)):
            px(im, 8 + dx, GROUND + dy, CREAM["l"] if dx == 0 else CREAM["m"])
        for (dx, dy) in ((-2, 1), (2, 1)):
            px(im, 8 + dx, GROUND + dy, CREAM["d"])


def fuling_feature(im, stage):
    if stage == 0:
        return
    if stage == 1:
        px(im, 6, GROUND, CREAM["m"])
        px(im, 7, GROUND, CREAM["d"])
    else:
        for (dx, dy) in ((-2, 0), (-1, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1)):
            px(im, 8 + dx, GROUND + dy, CREAM["m"] if (dx + dy) % 2 else CREAM["l"])
        px(im, 7, GROUND, CREAM["d"])
        px(im, 9, GROUND, CREAM["d"])


def fuzi_feature(im, stage):
    if stage == 0:
        return
    if stage == 1:
        px(im, 7, GROUND + 1, STEM["d"])
        px(im, 8, GROUND + 1, STEM["d"])
    else:
        for (dx, dy) in ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (3, 1)):
            px(im, 6 + dx, GROUND + dy, STEM["d"])
        # 顶端蓝紫小花
        for (dx, dy) in ((-1, 0), (0, 0), (1, 0), (0, -1)):
            px(im, 8 + dx, GROUND - 12 + dy, PURPLE["m"])
        px(im, 8, GROUND - 12, PURPLE["l"])
        px(im, 7, GROUND - 12, PURPLE["d"])


def jixueteng_feature(im, stage):
    if stage == 0:
        return
    if stage == 1:
        for (x, y) in ((7, GROUND - 4), (6, GROUND - 5), (6, GROUND - 6)):
            px(im, x, y, RED["m"])
    else:
        # 缠绕的暗红藤
        for (x, y) in ((7, GROUND - 1), (6, GROUND - 2), (6, GROUND - 3), (7, GROUND - 4),
                       (8, GROUND - 5), (9, GROUND - 6), (9, GROUND - 7), (8, GROUND - 8)):
            px(im, x, y, RED["d"])
        # 两串红荚
        for (x0, y0) in ((4, GROUND - 5), (11, GROUND - 7)):
            for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
                px(im, x0 + dx, y0 + dy, RED["l"] if (dx + dy) == 0 else RED["m"])


CROPS = {
    "baizhu": (GREEN, baizhu_feature),
    "fuling": (GREEN, fuling_feature),
    "wutou_fuzi": (GREEN, fuzi_feature),
    "jixueteng": (GREEN, jixueteng_feature),
}


def main():
    for name, (pal, feature) in CROPS.items():
        for stage, fn in enumerate((stage0, stage1, stage2)):
            im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            fn(im, 8, pal, feature)
            im.save(os.path.join(OUT, "%s_stage%d.png" % (name, stage)))
            print("wrote", "%s_stage%d.png" % (name, stage))


if __name__ == "__main__":
    main()
