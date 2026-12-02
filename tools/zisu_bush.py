#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
紫苏的生长方块（{@code zisu_bush}）—— 照水果乐事的蓝莓灌木做。

蓝莓灌木是「一格高、5 个阶段」的灌木（`age 0/1` 幼苗、`2` 成株、`3` 开花、`4` 结果），
模型由一块**顶面方块 + 两片斜十字叶**组成（父模型 `bush` / `bush_small`）。
这里把模型与贴图从 `.none/fruitsdelight-1.2.14.jar` 里**改名搬过来**，贴图做两处改色：

  * 蓝莓（蓝紫色浆果）→ 紫苏籽的**深紫**；
  * 白色小花 → **淡紫花**；
  * 叶片保留绿色（紫苏叶正面本来就是绿的，背面才紫）。

用法：
    python tools/zisu_bush.py
"""
import json
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, ".none", "fruitsdelight-1.2.14.jar")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs")
TEX = os.path.join(ASSETS, "textures", "block")
MODELS = os.path.join(ASSETS, "models", "block")
BLOCKSTATES = os.path.join(ASSETS, "blockstates")
NS = "skydeityherbs"

TEXTURES = {
    "blueberry_bush_small_cross": "zisu_bush_small_cross",
    "blueberry_bush_small_face": "zisu_bush_small_face",
    "blueberry_bush_cross": "zisu_bush_cross",
    "blueberry_bush_face": "zisu_bush_face",
    "blueberry_bush_flowers_cross": "zisu_bush_flowers_cross",
    "blueberry_bush_flowers_face": "zisu_bush_flowers_face",
    "blueberry_bush_fruits_cross": "zisu_bush_fruits_cross",
    "blueberry_bush_fruits_face": "zisu_bush_fruits_face",
}

# 浆果（蓝）→ 深紫；白花 → 淡紫
BERRY = {
    (12, 25, 60): (36, 16, 52),
    (32, 34, 105): (68, 30, 92),
    (45, 75, 124): (94, 46, 124),
    (69, 100, 146): (122, 72, 152),
    (120, 147, 174): (162, 124, 192),
}
# 蓝莓的花本来就是淡紫，不动


def dump(path, obj):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(BLOCKSTATES, exist_ok=True)

    with zipfile.ZipFile(JAR) as jar:
        for src, dst in TEXTURES.items():
            raw = jar.read("assets/fruitsdelight/textures/block/%s.png" % src)
            out = os.path.join(TEX, dst + ".png")
            with open(out, "wb") as f:
                f.write(raw)
            img = Image.open(out).convert("RGBA")
            px = img.load()
            for y in range(img.height):
                for x in range(img.width):
                    r, g, b, a = px[x, y]
                    if not a:
                        continue
                    rgb = (r, g, b)
                    if rgb in BERRY:
                        px[x, y] = BERRY[rgb] + (255,)
            img.save(out)
            print("texture", dst + ".png")

        # 父模型：bush / bush_small
        for src, dst in (("bush", "zisu_bush_base"), ("bush_small", "zisu_bush_base_small")):
            model = json.loads(jar.read("assets/fruitsdelight/models/block/%s.json" % src).decode("utf-8"))
            dump(os.path.join(MODELS, dst + ".json"), model)
            print("model", dst + ".json")

    # 四个阶段模型（只换 texture 路径）
    ages = {
        "zisu_bush_small": ("zisu_bush_base_small", "small"),
        "zisu_bush": ("zisu_bush_base", ""),
        "zisu_bush_flowers": ("zisu_bush_base", "flowers"),
        "zisu_bush_fruits": ("zisu_bush_base", "fruits"),
    }
    for name, (parent, suffix) in ages.items():
        tex = "zisu_bush" + ("_" + suffix if suffix else "")
        dump(os.path.join(MODELS, name + ".json"), {
            "parent": "%s:block/%s" % (NS, parent),
            "textures": {
                "cross": "%s:block/%s_cross" % (NS, tex),
                "face": "%s:block/%s_face" % (NS, tex),
            },
        })
        print("model", name + ".json")

    dump(os.path.join(BLOCKSTATES, "zisu_bush.json"), {
        "variants": {
            "age=0": {"model": "%s:block/zisu_bush_small" % NS},
            "age=1": {"model": "%s:block/zisu_bush_small" % NS},
            "age=2": {"model": "%s:block/zisu_bush" % NS},
            "age=3": {"model": "%s:block/zisu_bush_flowers" % NS},
            "age=4": {"model": "%s:block/zisu_bush_fruits" % NS},
        }
    })
    print("blockstate zisu_bush.json")


if __name__ == "__main__":
    main()
