"""玄枢砧板 / 玄枢菜刀的贴图生成器（第 36 批，第 41 批删掉瓷杯部分）。

全部程序化画，可复跑：

  * ``block/xuanshu_cutting_board.png`` —— 玄枢木砧板（紫粉，细腻木纹）；
  * ``item/xuanshu_cleaver.png``        —— 拿农夫乐事 ``netherite_knife`` 当底，刀柄紫粉星辰、柄底暗紫。

底图放在 ``tools/_ref/netherite_knife.png``（从农夫乐事 jar 里拿的一份），不读成品自己，
所以重复跑不会越画越糊。
"""

import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")
REF = os.path.join(ROOT, "tools", "_ref", "netherite_knife.png")

W = H = 16

# ---- 星辰紫粉（与玄枢厨锅 / 炉灶 / 砂锅同一族）----
# 暗紫 + 粉紫（第 42 批：砧板单独走一套更沉的紫）
EDGE = (44, 26, 56)
DARK = (70, 42, 84)
DARK2 = (94, 58, 108)
MID = (126, 78, 134)
MID2 = (160, 104, 160)
LIGHT = (192, 140, 186)
LIGHT2 = (220, 176, 208)
STAR = (240, 214, 244)
WHITE = (255, 250, 255)

def new():
    return Image.new("RGBA", (W, H), (0, 0, 0, 0))


def shade(color, amount):
    return tuple(max(0, min(255, c + amount)) for c in color)


def cutting_board():
    """玄枢砧板顶面：粉紫木板 + 暗紫包边，带提手孔和刀痕，一眼是块砧板。

    uv 布局照农夫乐事的砧板模型：
      x 1..11 是板面、x 12 是中间的缝、x 13..14 是提手、x 0 / 15 与 y 0 / 15 是包边。
    """
    img = Image.new("RGBA", (W, H), DARK + (255,))
    px = img.load()
    rnd = random.Random(4217)

    # 板面：粉紫木料，中间略亮、贴边略暗（有厚度感）
    for y in range(1, 15):
        for x in range(1, 12):
            edge = min(x - 1, 11 - x, y - 1, 14 - y)
            if edge == 0:
                base = DARK2
            elif edge == 1:
                base = shade(MID2, -10)
            else:
                base = MID2 if (x + y) % 5 else LIGHT
            px[x, y] = base + (255,)

    # 两道板缝（横贯板面的拼板线：暗线 + 下缘一线高光）
    for x in range(1, 12):
        for y in (5, 10):
            px[x, y] = DARK + (255,)
            px[x, y + 1] = shade(MID2, 8) + (255,)

    # 木纹：几道短横纹
    for _ in range(5):
        y = rnd.randint(2, 13)
        x0 = rnd.randint(1, 6)
        x1 = min(11, x0 + rnd.randint(3, 5))
        for x in range(x0, x1 + 1):
            px[x, y] = MID + (255,)

    # 刀痕：两道很短、很淡的斜痕（用过的砧板，点到为止）
    for (x0, y0, n) in ((4, 7, 2), (8, 3, 2)):
        for i in range(n):
            px[x0 + i, y0 - i] = shade(MID2, 24) + (255,)

    # 中间的缝（板面与提手之间）
    for y in range(1, 15):
        px[12, y] = EDGE + (255,)

    # 提手：同木料，中间开一个贯穿的提手孔
    for y in range(1, 15):
        px[13, y] = MID2 + (255,)
        px[14, y] = MID + (255,)
    for y in range(6, 10):
        px[13, y] = EDGE + (255,)
        px[14, y] = EDGE + (255,)
    px[13, 5] = DARK + (255,)
    px[14, 5] = DARK + (255,)
    px[13, 10] = DARK + (255,)
    px[14, 10] = DARK + (255,)

    # 包边
    for i in range(16):
        px[i, 0] = EDGE + (255,)
        px[i, 15] = EDGE + (255,)
        px[0, i] = EDGE + (255,)
        px[15, i] = EDGE + (255,)

    # 星屑：两粒
    px[3, 3] = STAR + (255,)
    px[9, 13] = LIGHT2 + (255,)
    return img


def cleaver():
    """把下界合金小刀重新上色：刀身冷紫钢、刀柄紫粉、柄底暗紫、柄上两粒星。"""
    base = Image.open(REF).convert("RGBA")
    img = new()
    src = base.load()
    dst = img.load()

    for y in range(H):
        for x in range(W):
            r, g, b, a = src[x, y]
            if a == 0:
                continue
            lum = (r * 299 + g * 587 + b * 114) // 1000
            warm = (r - b) >= 8 and (r - g) >= 8
            if warm:
                if lum <= 40:
                    color = EDGE
                elif lum <= 60:
                    color = DARK
                elif lum <= 75:
                    color = DARK2
                elif lum <= 95:
                    color = MID
                else:
                    color = LIGHT
            else:
                if lum <= 45:
                    color = (52, 44, 68)
                elif lum <= 70:
                    color = (92, 82, 112)
                elif lum <= 120:
                    color = (150, 142, 176)
                else:
                    color = (212, 206, 232)
            dst[x, y] = color + (255,)

    dst[4, 10] = STAR + (255,)
    dst[5, 11] = WHITE + (255,)
    dst[3, 12] = EDGE + (255,)
    return img


# ---------------------------------------------------------------------------- 瓷杯

def save(img, *parts):
    path = os.path.join(TEX, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    save(cutting_board(), "block", "xuanshu_cutting_board.png")
    save(cleaver(), "item", "xuanshu_cleaver.png")


if __name__ == "__main__":
    main()
