#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把用户给的两张参考图处理成游戏贴图（第 10 批）。

* `tools/_ref/spawn_ref.jpg`   → `textures/mob_effect/herbs_spawn.png`（16×16）
  中央那颗蛋（红顶 / 橙黄身 / 褐底 / 右下小柄），去掉紫色背景与光晕。
* `tools/_ref/lingzhi_ref.jpg` → `textures/item/lingzhi.png`（32×32）
  两朵灵芝（橙红菌盖 + 黄边 + 深褐菌柄），去掉米白背景与白色光晕。

抠图流程（两张图共用，只是前景判据不同）：
1. **前景判据**：见 `mask_warm` / `mask_light_bg`；
2. 取**最大连通块**，丢掉背景上的零碎噪点与光晕；
3. **补洞**：从画布边缘对「非前景」洪泛，灌不到的内部空洞（蛋顶的米白高光、
   菌盖里的米色反光）算作前景，否则会被抠成透明洞；
4. 裁到包围盒 → 面积平均缩到目标尺寸 → 中位切分量化（保住像素画的块感）；
5. alpha 以 128 为界二值化。

用法：
    python tools/ref_textures.py
"""
import os
from collections import deque

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REF = os.path.join(ROOT, "tools", "_ref")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "textures")


def mask_warm(im):
    """蛋那张图：前景 = 暖色（红 / 橙 / 褐，`r-b > 40`）或深描边（`max < 100`）。

    这张图的背景是淡紫-粉的渐晕，`max-min` 经常超过 30，用「亮 + 低饱和」判据会把
    背景整片留下来；暖色判据对紫色背景很稳。
    """
    w, h = im.size
    px = im.load()
    mask = bytearray(w * h)
    for y in range(h):
        row = y * w
        for x in range(w):
            r, g, b = px[x, y]
            if (r - b) > 40 or max(r, g, b) < 100:
                mask[row + x] = 1
    return mask


def mask_light_bg(im):
    """灵芝那张图：背景是均匀米白，直接按「亮 + 低饱和」判背景。

    米白 (235,229,218) 与白色光晕 (255,250,240) 的 `max-min` 都只有 17~20，
    菌盖的橙红 / 黄边、深褐菌柄要么高饱和、要么暗，都判成前景。
    """
    w, h = im.size
    px = im.load()
    mask = bytearray(w * h)
    for y in range(h):
        row = y * w
        for x in range(w):
            r, g, b = px[x, y]
            mx, mn = max(r, g, b), min(r, g, b)
            if not (mx > 170 and (mx - mn) < 30):
                mask[row + x] = 1
    return mask


def keep_largest(mask, w, h):
    """最大连通块 + 补洞，返回 0/1 的 bytearray。"""
    seen = bytearray(w * h)
    best = []
    for y in range(h):
        for x in range(w):
            i = y * w + x
            if not mask[i] or seen[i]:
                continue
            q = deque([(x, y)])
            seen[i] = 1
            comp = []
            while q:
                cx, cy = q.popleft()
                comp.append((cx, cy))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = cx + dx, cy + dy
                    if 0 <= nx < w and 0 <= ny < h:
                        j = ny * w + nx
                        if mask[j] and not seen[j]:
                            seen[j] = 1
                            q.append((nx, ny))
            if len(comp) > len(best):
                best = comp

    keep = bytearray(w * h)
    for (x, y) in best:
        keep[y * w + x] = 1

    outside = bytearray(w * h)
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            i = y * w + x
            if not keep[i] and not outside[i]:
                outside[i] = 1
                q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            i = y * w + x
            if not keep[i] and not outside[i]:
                outside[i] = 1
                q.append((x, y))
    while q:
        cx, cy = q.popleft()
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = cx + dx, cy + dy
            if 0 <= nx < w and 0 <= ny < h:
                j = ny * w + nx
                if not keep[j] and not outside[j]:
                    outside[j] = 1
                    q.append((nx, ny))

    for i in range(w * h):
        if not keep[i] and not outside[i]:
            keep[i] = 1
    return keep


def mode_downsample(im, alpha, rw, rh):
    """按格取「出现最多的那档颜色」，而不是面积平均。

    参考图是 AI 画的像素风：每格内部有渐变、边缘还有抗锯齿。直接 BOX 平均会把深描边
    和亮面色混成灰褐，16×16 就糊成一团。改成每格取主色：先按 5 bit 量化找众数，
    再把落在这一档里的真实像素平均，颜色就保住了。
    """
    px = im.load()
    ap = alpha.load()
    ow, oh = im.size
    out = Image.new("RGBA", (rw, rh), (0, 0, 0, 0))
    op = out.load()
    for cy in range(rh):
        y0, y1 = cy * oh // rh, max(cy * oh // rh + 1, (cy + 1) * oh // rh)
        for cx in range(rw):
            x0, x1 = cx * ow // rw, max(cx * ow // rw + 1, (cx + 1) * ow // rw)
            buckets = {}
            total = 0
            opaque = 0
            for y in range(y0, y1):
                for x in range(x0, x1):
                    total += 1
                    if ap[x, y] < 128:
                        continue
                    opaque += 1
                    r, g, b = px[x, y]
                    key = (r >> 3, g >> 3, b >> 3)
                    slot = buckets.setdefault(key, [0, 0, 0, 0])
                    slot[0] += r
                    slot[1] += g
                    slot[2] += b
                    slot[3] += 1
            if not buckets or opaque * 2 < total:
                continue
            key = max(buckets, key=lambda k: buckets[k][3])
            n, (sr, sg, sb, cnt) = buckets[key][3], buckets[key]
            op[cx, cy] = (sr // n, sg // n, sb // n, 255)
    return out


def add_outline(canvas, color):
    """在透明像素上贴一圈 1 px 深色描边 —— 缩到 16×16 后原图的柔和边缘会糊掉，
    补一圈硬描边才认得出轮廓（只画在外圈，不啃掉主体）。"""
    px = canvas.load()
    w, h = canvas.size
    ring = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] != 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and px[nx, ny][3] > 0:
                    ring.append((x, y))
                    break
    for (x, y) in ring:
        px[x, y] = color + (255,)


def build(src_name, dst_path, size, colors, pad_ratio, mask_fn, crop=None, outline=None, mode=False):
    im = Image.open(os.path.join(REF, src_name)).convert("RGB")
    if crop:
        im = im.crop(crop)
    w, h = im.size
    keep = keep_largest(mask_fn(im), w, h)

    xs = [x for y in range(h) for x in range(w) if keep[y * w + x]]
    ys = [y for y in range(h) for x in range(w) if keep[y * w + x]]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    im = im.crop((x0, y0, x1 + 1, y1 + 1))

    alpha = Image.new("L", (x1 - x0 + 1, y1 - y0 + 1), 0)
    ap = alpha.load()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if keep[y * w + x]:
                ap[x - x0, y - y0] = 255

    tw = int(size[0] * (1.0 - pad_ratio * 2))
    th = int(size[1] * (1.0 - pad_ratio * 2))
    scale = min(tw / im.width, th / im.height)
    rw, rh = max(1, round(im.width * scale)), max(1, round(im.height * scale))

    if mode:
        raw = mode_downsample(im, alpha, rw, rh)
        keep_a = raw.getchannel("A")
        sprite = raw.convert("RGB").quantize(colors=colors, method=Image.MEDIANCUT).convert("RGBA")
        sprite.putalpha(keep_a)
    else:
        small = im.resize((rw, rh), Image.BOX).quantize(colors=colors, method=Image.MEDIANCUT).convert("RGB")
        sm_alpha = alpha.resize((rw, rh), Image.BOX).point(lambda v: 255 if v >= 128 else 0)
        sprite = small.convert("RGBA")
        sprite.putalpha(sm_alpha)

    canvas = Image.new("RGBA", size, (0, 0, 0, 0))
    canvas.paste(sprite, ((size[0] - rw) // 2, (size[1] - rh) // 2), sprite)
    if outline:
        add_outline(canvas, outline)
    canvas.save(dst_path)
    print("wrote", os.path.relpath(dst_path, ROOT), size)


def main():
    build("spawn_ref.jpg", os.path.join(ASSETS, "mob_effect", "herbs_spawn.png"),
          (16, 16), 14, 0.0625, mask_warm, crop=(250, 155, 800, 745), outline=(58, 18, 44), mode=True)
    build("lingzhi_ref.jpg", os.path.join(ASSETS, "item", "lingzhi.png"),
          (32, 32), 14, 0.03, mask_light_bg)


if __name__ == "__main__":
    main()
