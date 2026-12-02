"""玄枢锭的贴图（16×16）：直接拿原版铁锭当底，只换颜色、不动明暗。

原版铁锭是一张 8 档灰阶图 —— 按亮度顺序一一映射到「粉紫」色阶
（白粉高光 → 粉紫 → 紫 → 近黑紫），高光 / 阴影的分布与铁锭完全一致，
所以立体感不变。再点三粒星屑（两白一粉），就是「带一点星辰特效」。

底图放在 ``tools/_ref/iron_ingot.png``（从原版 client jar 里拿的一份）。

用法：
    python tools/xuanshu_ingot.py
"""

import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")
REF = os.path.join(ROOT, "tools", "_ref", "iron_ingot.png")

# 灰阶 → 粉紫：亮度顺序一一对应（与玄枢厨锅同一族色）
GRAY_TO_PINK = {
    (255, 255, 255): (255, 246, 255),   # 白粉高光
    (216, 216, 216): (222, 170, 216),   # 浅粉紫
    (168, 168, 168): (185, 134, 202),
    (130, 130, 130): (157, 111, 183),
    (114, 114, 114): (122, 85, 151),
    (94, 94, 94): (96, 66, 124),
    (88, 88, 88): (80, 54, 105),
    (53, 53, 53): (44, 26, 56),         # 近黑紫
}

# 星屑：锭面右上三粒（两白一粉），够「星辰」不抢戏
STARS = ((11, 4, (255, 250, 255)), (13, 5, (240, 214, 244)), (10, 6, (255, 250, 255)))


def main():
    src = Image.open(REF).convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    px = out.load()
    spx = src.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = spx[x, y]
            if a == 0:
                continue
            px[x, y] = GRAY_TO_PINK[(r, g, b)] + (255,)
    for x, y, color in STARS:
        px[x, y] = color + (255,)

    path = os.path.join(TEX, "item", "xuanshu_ingot.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out.save(path)
    print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
