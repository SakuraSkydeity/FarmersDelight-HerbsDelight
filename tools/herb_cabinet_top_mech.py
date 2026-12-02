#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
柜顶改「微机械」金属面板（第 69 批）。

毛病：`herb_cabinet_top.png` 是横条木纹板，和紫檀柜身的浮雕门板对不上味。

做法（整张确定性重画，可重跑，仍用柜子现在的紫罗兰 + 金铜色）：
  外圈 1px 深色框 + 十字拼缝把顶分成四块金属板（缝下 / 右带 1px 高光做浮雕），
  板面竖向拉丝（稀疏亮丝），四块板各嵌一枚金铜铆钉 —— 一点点机械感，不做成机器。
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main/resources/assets/skydeityherbs/textures/block")
PATH = os.path.join(TEX, "herb_cabinet_top.png")

FRAME = (0x40, 0x24, 0x4E)    # 深框
EDGE = (0x57, 0x38, 0x68)     # 缝
BODY = (0xC1, 0x83, 0xCB)     # 板面
SHEEN = (0xE1, 0xA0, 0xEA)    # 拉丝亮 / 高光
RIVET = (0xEE, 0xC8, 0x68)    # 金铜铆钉
RIVET_DK = (0xCE, 0x9E, 0x40) # 铆钉暗边


def redraw():
    im = Image.new("RGBA", (16, 16), BODY + (255,))
    px = im.load()
    # 外框：最外 1px 深框，里圈压一档
    for i in range(16):
        px[i, 0] = px[i, 15] = px[0, i] = px[15, i] = FRAME + (255,)
        px[i, 1] = px[i, 14] = px[1, i] = px[14, i] = EDGE + (255,)
    # 十字拼缝（x=7 / y=7），缝的下、右各 1px 高光 → 浮雕
    for i in range(1, 15):
        px[7, i] = EDGE + (255,)
        px[i, 7] = EDGE + (255,)
        px[8, i] = SHEEN + (255,)
        px[i, 8] = SHEEN + (255,)
    # 板面竖向拉丝：确定性稀疏亮丝（1~3 px 长）
    for y in range(2, 14):
        for x in range(2, 14):
            if x in (7, 8) or y in (7, 8):
                continue
            if (x * 37 + y * 23) % 11 == 0 and (x + y) % 2 == 0:
                px[x, y] = SHEEN + (255,)
    # 四块板各一枚金铜铆钉（角落内收 3px）
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        px[x, y] = RIVET + (255,)
        px[x + 1, y] = RIVET_DK + (255,)
    im.save(PATH)


if __name__ == "__main__":
    redraw()
    print("herb_cabinet_top 重画完成（金属面板 + 铆钉）")
