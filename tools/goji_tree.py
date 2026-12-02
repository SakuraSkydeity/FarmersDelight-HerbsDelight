#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
枸杞树（{@code goji_tree}）的方块资源：贴图 + 模型 + blockstate。

贴图与模型**照抄水果乐事（fruitsdelight）的柠檬树**，只把命名空间 / 文件名换成
`goji_tree_*` —— 用户口径是「生长方块贴图保留、改个名字复用」，所以叶片颜色、树干画法
一个像素都不改，只是换名字保存到本模组（不依赖水果乐事这个前置）。

★ 第 19 批：方块从「两格高、5 阶段」改成 **一格高、3 阶段**（幼苗 / 成株 / 结果）。
柠檬树的模型里 `tall_bush_small` / `tall_bush_mid` 本来就是**一格装得下**的完整灌木
（树干十字 + 叶冠盒子），直接拿来当单块模型；`tall_bush`（只有顶部叶环、没有顶面）
不适合单块，弃用。红果贴图替换的是 `_fruits_*` 那一套，保证成熟时红果在方块表面可见。

只有一处改了颜色：柠檬树的果实是黄柠檬，枸杞是红果，把这 4 个黄像素换成红果色阶
（`FRUIT_RECOLOR`，想还原清空那张表即可），叶片 / 树皮一个像素没动。

用法：
    python tools/goji_tree.py
"""
import json
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, ".none", "fruitsdelight-1.2.14.jar")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs")
TEX_BLOCK = os.path.join(ASSETS, "textures", "block")
MODELS_BLOCK = os.path.join(ASSETS, "models", "block")
BLOCKSTATES = os.path.join(ASSETS, "blockstates")

NS = "skydeityherbs"

# 源贴图 → 本模组的文件名
TEXTURES = {
    "lemon_tree_lower": "goji_tree_lower",
    "lemon_tree_upper": "goji_tree_upper",
    "lemon_tree_top": "goji_tree_top",
    "lemon_tree_trunk": "goji_tree_trunk",
    "lemon_tree_small_trunk": "goji_tree_small_trunk",
    "lemon_tree_fruits_lower": "goji_tree_fruits_lower",
    "lemon_tree_fruits_upper": "goji_tree_fruits_upper",
    "lemon_tree_fruits_top": "goji_tree_fruits_top",
}

# 柠檬树的果实是黄柠檬；枸杞是红果，所以只把这 4 个黄色换成红果色阶，
# 叶片、树皮、树冠一个像素都不动（想还原成黄柠檬就把这张表清空）。
FRUIT_RECOLOR = {
    (212, 231, 0): (238, 92, 88),
    (212, 193, 0): (204, 56, 64),
    (219, 160, 0): (168, 32, 46),
    (174, 128, 0): (112, 16, 32),
}

# 3 个阶段 → (底模, 树干贴图, 叶环贴图, 顶面贴图, 树冠侧面贴图)
STAGES = [
    ("base_small", "small_trunk", "lower", "top", "upper"),                       # age 0 幼苗
    ("base_mid", "trunk", "lower", "top", "upper"),                               # age 1 成株
    ("base_mid", "trunk", "fruits_lower", "fruits_top", "fruits_upper"),          # age 2 结果
]

# 第 15/16 批留下的两格模型，这次不再生成
STALE_MODELS = [
    "goji_tree.json", "goji_tree_upper.json",
    "goji_tree_small.json", "goji_tree_small_upper.json",
    "goji_tree_mid.json", "goji_tree_mid_upper.json",
    "goji_tree_flowers.json", "goji_tree_flowers_upper.json",
    "goji_tree_fruits.json", "goji_tree_fruits_upper.json",
    "goji_tree_base.json",
]


def dump(path, obj):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")


def main():
    os.makedirs(TEX_BLOCK, exist_ok=True)
    os.makedirs(MODELS_BLOCK, exist_ok=True)
    os.makedirs(BLOCKSTATES, exist_ok=True)

    with zipfile.ZipFile(JAR) as jar:
        # 1) 贴图：原样搬过来，只换文件名（果实换红色）
        for src, dst in TEXTURES.items():
            raw = jar.read("assets/fruitsdelight/textures/block/%s.png" % src)
            out = os.path.join(TEX_BLOCK, dst + ".png")
            with open(out, "wb") as f:
                f.write(raw)
            if dst.startswith("goji_tree_fruits") and FRUIT_RECOLOR:
                img = Image.open(out).convert("RGBA")
                px = img.load()
                for y in range(img.height):
                    for x in range(img.width):
                        r, g, b, a = px[x, y]
                        if a and (r, g, b) in FRUIT_RECOLOR:
                            px[x, y] = FRUIT_RECOLOR[(r, g, b)] + (255,)
                img.save(out)
            print("texture", dst + ".png", Image.open(out).size)

        # 2) 底模：两个「一格装得下」的完整灌木模型，原样复制
        for src, dst in (("tall_bush_small", "goji_tree_base_small"),
                         ("tall_bush_mid", "goji_tree_base_mid")):
            model = json.loads(jar.read(
                "assets/fruitsdelight/models/block/%s.json" % src).decode("utf-8"))
            dump(os.path.join(MODELS_BLOCK, dst + ".json"), model)
            print("model", dst + ".json")

    # 3) 三个阶段的模型（单块，没有 half / upper）
    for age, (base, trunk, lower, top, upper) in enumerate(STAGES):
        dump(os.path.join(MODELS_BLOCK, "goji_tree_stage%d.json" % age), {
            "parent": "%s:block/goji_tree_%s" % (NS, base),
            "textures": {
                "lower": "%s:block/goji_tree_%s" % (NS, lower),
                "top": "%s:block/goji_tree_%s" % (NS, top),
                "trunk": "%s:block/goji_tree_%s" % (NS, trunk),
                "upper": "%s:block/goji_tree_%s" % (NS, upper),
            },
        })
        print("model goji_tree_stage%d" % age)

    # 4) blockstate：age=0/1/2
    dump(os.path.join(BLOCKSTATES, "goji_tree.json"), {
        "variants": {"age=%d" % age: {"model": "%s:block/goji_tree_stage%d" % (NS, age)}
                     for age in range(len(STAGES))}
    })
    print("blockstate goji_tree.json")

    # 5) 清掉两格时代的旧模型 / 用不到的花期模型
    for name in STALE_MODELS:
        p = os.path.join(MODELS_BLOCK, name)
        if os.path.exists(p):
            os.remove(p)
            print("removed", name)


if __name__ == "__main__":
    main()
