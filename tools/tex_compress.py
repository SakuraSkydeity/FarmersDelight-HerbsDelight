#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
贴图**无损**压缩（只动 PNG 的编码方式，不动任何像素）。

每个文件都试两种写法，取体积最小的那个：

1. **RGBA + optimize + zlib 9** —— 只重新打包，像素完全不动；
2. **精确调色板**（仅当整图不同的 RGBA 组合 ≤ 256 种时）—— 把用到的颜色原样写进 PLTE，
   alpha 逐项写进 tRNS（PIL 的 `transparency=bytes`），解出来逐像素与原始相等。

写完会**回读校验**：只要有一个像素对不上就回滚成原文件。所以是零损失，不是「看不出来」。

首次运行会把整棵贴图目录备份到 `tools/_bak_textures/`；已存在则跳过（不覆盖旧备份）。

用法：
    python tools/tex_compress.py
"""
import glob
import io
import os
import shutil

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")
BAK = os.path.join(ROOT, "tools", "_bak_textures")


def backup():
    if os.path.isdir(BAK):
        return False
    shutil.copytree(TEX, BAK)
    return True


def encode(im):
    """返回 (bytes, 方式)，两种都是逐像素无损。"""
    buf = io.BytesIO()
    im.save(buf, "PNG", optimize=True, compress_level=9)
    best = buf.getvalue()
    kind = "rgba"

    colors = sorted(set(im.getdata()))
    if len(colors) <= 256:
        index = {c: i for i, c in enumerate(colors)}
        pal = Image.new("P", im.size)
        pal.putpalette([v for c in colors for v in c[:3]])
        pal.putdata([index[c] for c in im.getdata()])
        buf2 = io.BytesIO()
        pal.save(buf2, "PNG", optimize=True, compress_level=9,
                 transparency=bytes(c[3] for c in colors))
        if len(buf2.getvalue()) < len(best):
            best = buf2.getvalue()
            kind = "palette"
    return best, kind


def main():
    made = backup()
    print("backup:", "created tools/_bak_textures" if made else "tools/_bak_textures 已存在，跳过")

    files = sorted(glob.glob(os.path.join(TEX, "**", "*.png"), recursive=True))
    before = sum(os.path.getsize(p) for p in files)
    saved = 0
    changed = 0
    for path in files:
        original = open(path, "rb").read()
        im = Image.open(io.BytesIO(original)).convert("RGBA")
        data, kind = encode(im)
        if len(data) >= len(original):
            continue
        # 回读校验：必须逐像素完全一致
        back = Image.open(io.BytesIO(data)).convert("RGBA")
        if back.size != im.size or back.tobytes() != im.tobytes():
            print("  !! 校验失败，跳过", os.path.basename(path))
            continue
        with open(path, "wb") as f:
            f.write(data)
        saved += len(original) - len(data)
        changed += 1

    after = sum(os.path.getsize(p) for p in files)
    print("files %d, changed %d" % (len(files), changed))
    print("size %d -> %d  (-%d, %.1f%%)" % (before, after, before - after, (before - after) * 100.0 / before))


if __name__ == "__main__":
    main()
