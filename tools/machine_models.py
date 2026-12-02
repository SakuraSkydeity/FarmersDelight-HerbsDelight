#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
石臼（研钵 + 研杵）与玄枢晒网的两份方块模型（第 52 批重做）。

以前这两份 JSON 是手写的，每加一块都要算一遍 uv；现在统一由本脚本生成：
**uv 默认按「面的实际尺寸居中取样」**，所以改一块的坐标不用再动 uv。

产出：
    assets/skydeityherbs/models/block/stone_mortar.json
    assets/skydeityherbs/models/block/xuanshu_drying_rack.json
    assets/skydeityherbs/models/block/herb_cabinet.json

石臼 = 研钵（圈足 → 鎏金装饰带 → 素铜上腹 → 厚沿，膛里是金色内壁 + 研磨底）+ 一根 45° 斜插的研杵。
晒网（第 56 批重做）= 古雕花晒架：鎏金铜柱 + 回纹横枨 + 四面斜格镂空雕花板 + 束腰绳箍（结心）
           + 回纹顶框（四角角件外挑）+ 深蓝斜格顶网，参考「金色雕花箱」那张图。
储物柜（第 62 批）= 紫檀双开门药柜：底座 → 柜体 → 顶檐，正面两扇门（门缝正中）+ 金把手 + 铭牌。

用法：
    python tools/machine_models.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "skydeityherbs", "models", "block")

ALL_FACES = ("north", "east", "south", "west", "up", "down")


def box(name, f, t, tex, skip=(), uv=None, rot=None):
    """一个长方体。uv 不给就按面的尺寸在 16×16 里居中取一块。"""
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    size = {
        "north": (dx, dy), "south": (dx, dy),
        "east": (dz, dy), "west": (dz, dy),
        "up": (dx, dz), "down": (dx, dz),
    }
    faces = {}
    for face in ALL_FACES:
        if face in skip:
            continue
        if uv is not None:
            faces[face] = {"uv": uv, "texture": tex}
        else:
            w, h = size[face]
            x0 = int(round((16 - w) / 2))
            y0 = int(round((16 - h) / 2))
            # uv 必须是整数（selfcheck 会卡），尺寸带 .5 时四舍五入到最近的格
            faces[face] = {"uv": [x0, y0, x0 + max(1, int(round(w))), y0 + max(1, int(round(h)))],
                           "texture": tex}
    el = {"name": name, "from": list(f), "to": list(t), "faces": faces}
    if rot is not None:
        el["rotation"] = {"origin": list(rot[0]), "axis": rot[1],
                          "angle": rot[2], "rescale": False}
    return el


def write(path, model):
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(model, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
    print("wrote", os.path.relpath(path, ROOT))


# --------------------------------------------------------------------------- 石臼

def stone_mortar():
    """石臼 = 研钵 + 研杵（第 59 批重做）。

    研钵：圈足（鎏金乳钉）→ 外壁装饰带（鎏金斜格暗纹）→ 素铜上腹 → 外挑的厚沿（乳钉 + 鎏金沿面）；
    钵膛里是上亮下暗的金色内壁和一块鎏金研磨底。
    研研杵：鎏金雕花杵头泡在钵底，漆木柄绕 z 轴斜 45°，末端金钉探出沿口。
    """
    tex = {
        "particle": "skydeityherbs:block/stone_mortar_side",
        "side": "skydeityherbs:block/stone_mortar_side",
        "carved": "skydeityherbs:block/stone_mortar_carved",
        "gold": "skydeityherbs:block/stone_mortar_gold",
        "basin": "skydeityherbs:block/stone_mortar_basin",
        "shade": "skydeityherbs:block/stone_mortar_shade",
        "parts": "skydeityherbs:block/stone_mortar_parts",
    }
    els = []

    def narrow(uv):
        """把 16 宽的 uv 窗口裁成中间 4 像素 —— 给转角处的窄端面用，免得整条花纹被压扁。"""
        return [6, uv[1], 10, uv[3]]

    def ring(prefix, y0, y1, outer, inner, outer_tex, outer_uv, up_tex, inner_uv, down_tex):
        """一圈四块：外壁 outer 见方、中间留 inner 见方的钵膛。"""
        o0, o1 = outer
        i0, i1 = inner
        parts = (
            ("n", [o0, y0, o0], [o1, y1, i0], "north", "south", ("east", "west")),
            ("s", [o0, y0, i1], [o1, y1, o1], "south", "north", ("east", "west")),
            ("w", [o0, y0, i0], [i0, y1, i1], "west", "east", ("north", "south")),
            ("e", [i1, y0, i0], [o1, y1, i1], "east", "west", ("north", "south")),
        )
        for tag, f, t, out_face, in_face, ends in parts:
            el = box(f"{prefix}_{tag}", f, t, outer_tex)
            el["faces"][out_face] = {"uv": list(outer_uv), "texture": outer_tex}
            for end in ends:
                el["faces"][end] = {"uv": narrow(outer_uv), "texture": outer_tex}
            el["faces"][in_face] = {"uv": list(inner_uv), "texture": "#shade"}
            el["faces"]["up"] = {"uv": [0, 0, 16, 16], "texture": up_tex}
            el["faces"]["down"] = {"uv": [0, 0, 16, 16], "texture": down_tex}
            els.append(el)

    # 圈足：实心，四面一排鎏金乳钉
    els.append(box("foot", [4, 0, 4], [12, 1.5, 12], "#carved", skip=("down", "up")))
    for f in ("north", "south", "east", "west"):
        els[-1]["faces"][f]["uv"] = [0, 7, 16, 9]

    # 下腹：外壁一圈鎏金斜格装饰带（比上腹略瘦，上腹压下来形成一道金线）
    ring("belly", 1.5, 5, (2.5, 13.5), (5, 11), "#carved", [0, 0, 16, 6],
         "#gold", [6, 0, 10, 16], "#gold")

    # 上腹：素铜，钵膛放宽到 4..12；下沿露出一道金线
    ring("body", 5, 9, (2, 14), (4, 12), "#side", [0, 0, 16, 16],
         "#gold", [0, 4, 16, 8], "#gold")

    # 厚沿：外挑到 1..15，外壁一排乳钉、沿面鎏金、内壁最亮
    ring("rim", 9, 11, (1, 15), (4, 12), "#carved", [0, 7, 16, 9],
         "#gold", [0, 0, 16, 4], "#gold")

    # 钵膛的芯子：从圈足顶一直填到 y=7，只露顶面（鎏金研磨面）
    els.append(box("basin", [3.9, 1.5, 3.9], [12.1, 7, 12.1], "#basin",
                   skip=("down", "north", "south", "east", "west")))
    els[-1]["faces"]["up"] = {"uv": [0, 0, 16, 16], "texture": "#basin"}

    # 研杵：整根绕同一根轴斜 45°（绕 z 轴，往 +x 倒），杵头泡在钵里、末端探出沿口
    rot = ((7.5, 8.6, 7.5), "z", -45)
    els += [
        box("pestle_bulb", [5.9, 7.2, 5.9], [9.1, 9.6, 9.1], "#parts", rot=rot,
            skip=("up", "down")),
        box("pestle_neck", [6.5, 9.6, 6.5], [8.5, 10.6, 8.5], "#parts", rot=rot,
            skip=("up", "down")),
        box("pestle_shaft", [6.6, 10.6, 6.6], [8.4, 14.8, 8.4], "#parts", rot=rot,
            skip=("up", "down")),
        box("pestle_knob", [6.1, 14.8, 6.1], [8.9, 15.9, 8.9], "#parts", rot=rot),
    ]
    uv_of = {
        "pestle_bulb": ([0, 0, 4, 3], None),
        "pestle_neck": ([0, 3, 4, 5], None),
        "pestle_shaft": ([0, 5, 4, 12], None),
        "pestle_knob": ([0, 12, 4, 16], [0, 13, 4, 15]),
    }
    for el in els:
        if el["name"] in uv_of:
            side_uv, up_uv = uv_of[el["name"]]
            for face_name, f in el["faces"].items():
                f["uv"] = list(up_uv if (face_name == "up" and up_uv) else side_uv)

    return {
        "parent": "block/block",
        "format_version": "1.9.0",
        "textures": tex,
        "elements": els,
    }


# --------------------------------------------------------------------------- 晒网

def face(el, names, uv, tex=None):
    """给某几个面单独指定 uv（默认是「按面尺寸居中取样」），可选顺便换贴图。"""
    for name in names:
        el["faces"][name] = {"uv": list(uv), "texture": tex or el["faces"][name]["texture"]}
    return el


# 四个角的柱心：(x, z)
CORNERS = ((1, 1), (13, 1), (1, 13), (13, 13))


def drying_rack():
    tex = {
        "particle": "skydeityherbs:block/drying_rack_carved",
        "post": "skydeityherbs:block/drying_rack_post",
        "frame": "skydeityherbs:block/drying_rack_frame",
        "carved": "skydeityherbs:block/drying_rack_carved",
        "plaque": "skydeityherbs:block/drying_rack_plaque",
        "lattice": "skydeityherbs:block/drying_rack_lattice",
        "rope": "skydeityherbs:block/drying_rack_rope",
        "net": "skydeityherbs:block/drying_rack_net",
    }
    els = []

    # ① 底座：四根横枨（回纹带）围一圈，柱脚角件压在上面外挑 1 像素
    els += [
        box("base_n", [1, 0, 1],  [15, 3, 3],  "#carved", skip=("down",)),
        box("base_s", [1, 0, 13], [15, 3, 15], "#carved", skip=("down",)),
        box("base_w", [1, 0, 3],  [3, 3, 13],  "#carved", skip=("down",)),
        box("base_e", [13, 0, 3], [15, 3, 13], "#carved", skip=("down",)),
    ]
    for i, (x, z) in enumerate(CORNERS):
        els.append(box(f"foot_{i}", [x - 1, 0, z - 1], [x + 3, 1, z + 3], "#frame", skip=("down",)))

    # ② 四根鎏金铜柱：坐在底座上、顶着顶框（3 → 10），北南 / 东西各取一对明暗不同的列
    for i, (x, z) in enumerate(CORNERS):
        el = box(f"post_{i}", [x, 3, z], [x + 2, 10, z + 2], "#post", skip=("down",))
        face(el, ("north", "south"), [6, 0, 8, 7])
        face(el, ("east", "west"), [9, 0, 11, 7])
        face(el, ("up",), [6, 0, 8, 2])
        els.append(el)

    # ③ 四面斜格镂空雕花板：1 像素厚、贴着柱子外沿，上下各嵌在横枨与顶框之间
    els += [
        box("panel_n", [3, 3, 1],  [13, 10, 2],  "#lattice", skip=("up", "down")),
        box("panel_s", [3, 3, 14], [13, 10, 15], "#lattice", skip=("up", "down")),
        box("panel_w", [1, 3, 3],  [2, 10, 13],  "#lattice", skip=("up", "down")),
        box("panel_e", [14, 3, 3], [15, 10, 13], "#lattice", skip=("up", "down")),
    ]

    # ④ 束腰绳箍：2 像素高的绞绳，绕着四面外挑 1 像素；四面各压一枚方回纹「结心」
    els += [
        box("rope_n", [0, 5, 0],  [16, 7, 1],  "#rope", skip=("down",)),
        box("rope_s", [0, 5, 15], [16, 7, 16], "#rope", skip=("down",)),
        box("rope_w", [0, 5, 1],  [1, 7, 15],  "#rope", skip=("down",)),
        box("rope_e", [15, 5, 1], [16, 7, 15], "#rope", skip=("down",)),
    ]
    knots = (
        ("n", [6, 4, -0.5], [10, 8, 0.5], "north"),
        ("s", [6, 4, 15.5], [10, 8, 16.5], "south"),
        ("w", [-0.5, 4, 6], [0.5, 8, 10], "west"),
        ("e", [15.5, 4, 6], [16.5, 8, 10], "east"),
    )
    for tag, f, t, outward in knots:
        el = box(f"knot_{tag}", f, t, "#frame", skip=("down",))
        face(el, (outward,), [0, 0, 4, 4], "#plaque")
        face(el, ("up",), [0, 4, 4, 5], "#plaque")
        els.append(el)

    # ⑤ 顶框：回纹横枨（10 → 13），四角的角件再外挑 1 像素、上面嵌方回纹片
    els += [
        box("rail_n", [1, 10, 1],  [15, 13, 3],  "#carved", skip=("down",)),
        box("rail_s", [1, 10, 13], [15, 13, 15], "#carved", skip=("down",)),
        box("rail_w", [1, 10, 3],  [3, 13, 13],  "#carved", skip=("down",)),
        box("rail_e", [13, 10, 3], [15, 13, 13], "#carved", skip=("down",)),
    ]
    for i, (x, z) in enumerate(CORNERS):
        el = box(f"plaque_{i}", [x - 1, 13, z - 1], [x + 3, 14, z + 3], "#frame", skip=("down",))
        face(el, ("up",), [0, 0, 4, 4], "#plaque")
        face(el, ("north", "south", "east", "west"), [0, 4, 4, 5], "#plaque")
        els.append(el)

    # ⑥ 顶网：深蓝绳斜格，绷在顶框里、与枨顶齐平
    els.append({
        "name": "net",
        "from": [3, 12, 3], "to": [13, 13, 13],
        "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#net"}},
    })

    # ⑦ 垂头：顶枨正中垂下来的一枚鎏金铆钉头，比雕花板再凸出半像素
    els += [
        box("drop_n", [7, 8, 0.5],  [9, 10, 2.5],  "#frame", skip=("down",)),
        box("drop_s", [7, 8, 13.5], [9, 10, 15.5], "#frame", skip=("down",)),
        box("drop_w", [0.5, 8, 7],  [2.5, 10, 9],  "#frame", skip=("down",)),
        box("drop_e", [13.5, 8, 7], [15.5, 10, 9], "#frame", skip=("down",)),
    ]

    return {
        "parent": "block/block",
        "format_version": "1.9.0",
        "textures": tex,
        "elements": els,
    }


# --------------------------------------------------------------------------- 中药储物柜

def herb_cabinet():
    """中药储物柜（第 62 批）：紫檀双开门药柜。

    自下而上：底座（0..1）→ 柜体（1..14）→ 顶檐（14..15，比柜体外挑 1 像素）。
    正面（north，z=0 侧）两扇门凸出 1 像素，门缝在正中；门上有一对金把手、上方一块金铭牌。
    贴图全在 tools/herb_cabinet.py：侧板竖纹 / 双开门 / 顶板 / 鎏金 / 底座。
    """
    tex = {
        "particle": "skydeityherbs:block/herb_cabinet_side",
        "side": "skydeityherbs:block/herb_cabinet_side",
        "front": "skydeityherbs:block/herb_cabinet_front",
        "top": "skydeityherbs:block/herb_cabinet_top",
        "gold": "skydeityherbs:block/herb_cabinet_gold",
        "plinth": "skydeityherbs:block/herb_cabinet_plinth",
    }
    els = []

    # 底座 / 柜体 / 顶檐
    els.append(box("plinth", [0, 0, 0], [16, 1, 16], "#plinth"))
    els.append(box("body", [1, 1, 1], [15, 14, 15], "#side"))
    els.append(box("crown", [0, 14, 0], [16, 15, 16], "#top"))

    # 两扇门：只画朝外那面（north）+ 上下窄边，省面
    left = box("door_l", [2, 1.5, 0], [7.8, 13.5, 1], "#front", skip=("east", "west", "south"))
    face(left, ("north",), [0, 0, 8, 16])
    right = box("door_r", [8.2, 1.5, 0], [14, 13.5, 1], "#front", skip=("east", "west", "south"))
    face(right, ("north",), [8, 0, 16, 16])
    els += [left, right]

    # 门缝：一条压深的窄木条，让两扇门看着是分开的
    els.append(box("seam", [7.8, 1.5, 0], [8.2, 13.5, 1], "#plinth",
                   skip=("east", "west", "south", "up", "down")))

    # 门环：一片鎏金圆片 + 前面压一块深色小方，看去就是一枚「环」
    for tag, f, t, hole_f, hole_t in (
            ("l", [6.85, 6.1, -0.28], [7.95, 8.3, 0.1], [7.15, 6.6, -0.36], [7.65, 7.8, -0.26]),
            ("r", [8.05, 6.1, -0.28], [9.15, 8.3, 0.1], [8.35, 6.6, -0.36], [8.85, 7.8, -0.26])):
        els.append(box("ring_" + tag, f, t, "#gold"))
        els.append(box("hole_" + tag, hole_f, hole_t, "#plinth",
                       skip=("east", "west", "south", "up", "down")))

    # 铭牌：门上方正中的鎏金横片
    els.append(box("plaque", [6.2, 11.2, -0.25], [9.8, 12.4, 0.15], "#gold"))

    return {
        "parent": "block/block",
        "format_version": "1.9.0",
        "textures": tex,
        "elements": els,
    }


def main():
    write(os.path.join(MODELS, "stone_mortar.json"), stone_mortar())
    write(os.path.join(MODELS, "xuanshu_drying_rack.json"), drying_rack())
    write(os.path.join(MODELS, "herb_cabinet.json"), herb_cabinet())


if __name__ == "__main__":
    main()
