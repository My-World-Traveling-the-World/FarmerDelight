"""读取家常菜的独立图标，生成摆盘模型、配方与注册清单。"""

from __future__ import annotations

import argparse
import base64
import io
import json
import math
import sys
import uuid
import importlib.util
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


# 路径由脚本位置确定，允许从任意工作目录运行；预览不进入模组资源目录。
ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/harvestkit"
DATA = ROOT / "src/main/resources/data"
PREVIEW = ROOT / "docs/homestyle"

# 复用项目现有菜品建模器的材质索引和 UV 计算，避免新菜再造一张私有图集。
_CUISINE_PATH = ROOT / "建模/cuisine.py"
_CUISINE_SPEC = importlib.util.spec_from_file_location("harvestkit_cuisine", _CUISINE_PATH)
CUISINE = importlib.util.module_from_spec(_CUISINE_SPEC)
sys.modules[_CUISINE_SPEC.name] = CUISINE
_CUISINE_SPEC.loader.exec_module(CUISINE)

# 食材名称映射到旧菜图集的切面和侧面材质。
SHARED_MATERIAL = {
    "pork": "pork", "belly": "pork", "beef": "beef", "chicken": "chicken",
    "tofu": "cream", "fried_tofu": "fried", "egg": "yolk", "pepper": "lettuce",
    "greens": "leek", "cabbage": "lettuce", "chili": "chili", "tomato": "tomato",
    "carrot": "carrot", "potato": "crumb", "radish": "china", "eggplant": "dragon",
    "mushroom": "mushroom", "peanut": "crumb", "lotus": "rice", "kelp": "kelp",
    "pumpkin": "corn",
}


@dataclass
class SharedModel:
    """以公共 cuisine.png UV 导出的立体菜品及其精确选框。"""

    elements: list[dict]
    particle: str

    def bounds(self):
        """返回旋转后模型选框尺寸，单位为 1/16 格。"""
        points = []
        for element in self.elements:
            rotation = element.get("rotation", {})
            angle = math.radians(rotation.get("angle", 0))
            origin = rotation.get("origin", (8, 0, 8))
            for x in (element["from"][0], element["to"][0]):
                for y in (element["from"][1], element["to"][1]):
                    for z in (element["from"][2], element["to"][2]):
                        dx, dz = x - origin[0], z - origin[2]
                        points.append((origin[0] + dx * math.cos(angle) + dz * math.sin(angle), y,
                                       origin[2] - dx * math.sin(angle) + dz * math.cos(angle)))
        return tuple(math.ceil(max(abs(p[a] - 8) * 2 for p in points) - 1e-6)
                     if a != 1 else math.ceil(max(p[1] for p in points) - 1e-6) for a in range(3))


def build_shared_model(meal: Meal) -> SharedModel:
    """用项目既有的 cuisine.png UV、餐具和菜品剪影生成单道立体模型。

    Args:
        meal: 家常菜清单中的一道菜，不能为 None。

    Returns:
        材质引用公共 UV 图集的独立摆盘模型。
    """
    dish = CUISINE.Dish(meal.key)
    k = meal.key
    rice_keys = {m.key for m in MEALS if m.vessel in ("rice", "noodles")}
    # 餐具与物品图标配套，盘底和碗身复用旧菜的尺寸和公共图集。
    if meal.vessel == "plate":
        blue_rim = {"kung_pao_chicken", "braised_fish", "mapo_tofu", "chive_eggs", "sauteed_lotus_root"}
        if k == "fish_fragrant_pork":
            y = dish.plate("walnut", "cedar")
        else:
            y = dish.plate("china", "blue" if k in blue_rim else "jade")
        # 酱汁收在主料下，盘边留一圈瓷面。
        sauces = {
            "kung_pao_chicken": "red_oil", "red_braised_pork": "stew", "twice_cooked_pork": "red_oil",
            "pepper_pork": "stock", "fish_fragrant_pork": "red_oil", "mapo_tofu": "red_oil",
            "braised_fish": "stew", "mushroom_chicken": "stock", "homestyle_tofu": "stock",
            "di_san_xian": "stew",
        }
        if k in sauces:
            dish.slab(sauces[k], 0, y, 0, 10.5, 0.22, 8.7, 1.45)
            y += 0.22
    elif meal.vessel == "bowl":
        soup = {"tomato_beef_stew": "tomato", "tomato_egg_soup": "stock", "potato_beef_stew": "stew",
                "braised_chicken": "curry", "pumpkin_millet_congee": "broth"}.get(k, "broth")
        if k in {"tomato_egg_soup", "radish_pork_soup", "pumpkin_millet_congee"}:
            y = dish.bowl(soup, "china", "blue")
        elif k in {"kelp_pork_soup", "cabbage_tofu_stew", "mushroom_egg_soup"}:
            y = dish.bowl(soup)
        else:
            y = dish.bowl(soup, "clay", "clay", tall=k in {"potato_beef_stew", "braised_chicken"})
    else:
        grain = {"tomato_egg_noodles": "pasta", "soy_sauce_fried_rice": "crumb"}.get(k, "rice")
        y = dish.bowl(grain, "china", "blue")

    def piece(ingredient, x, z, shape, lift, angle):
        """用同一个旋转中心拼接食材，底面贴住餐具或略沉入汤面。

        Args:
            ingredient: 非空的食材材质键。
            x: 相对盘心的横向位置，单位为 1/16 格。
            z: 相对盘心的纵向位置，单位为 1/16 格。
            shape: 已登记的非空切法名称。
            lift: 比基础切面多露出的高度，单位为 1/16 格，非负。
            angle: 绕竖轴的旋转角，单位为度，取 0、±22.5 或 ±45。
        """
        mat = SHARED_MATERIAL[ingredient]
        # 平盘配料铺开，汤料让出碗沿。微小高差避免相邻切片共面闪烁。
        spacing = 1.08 if meal.vessel == "plate" else 1.0
        x *= spacing
        z *= spacing
        lift += len(dish.elements) * 0.001
        pivot = (x, z)
        if shape == "cube":
            # 豆腐保留直角，肉丁与根茎用公用削角方法拼出整块。
            if ingredient == "tofu":
                height = 1.44 + lift
                if k == "mapo_tofu":
                    # 小块嫩豆腐露出底下的红油与肉末。
                    dish.box(mat, x, y, z, 2.08, height, 2.04, angle)
                    dish.box("red_oil", x, y + height, z + 0.53, 1.72, 0.12, 0.53, angle, pivot=pivot)
                    dish.box("beef", x + 0.44, y + height, z - 0.25, 0.68, 0.26, 0.62, angle, pivot=pivot)
                else:
                    dish.box(mat, x, y, z, 2.53, height, 2.44, angle, top="rice")
                if k == "scallion_tofu":
                    dish.box("basil", x, y + height, z, 0.85, 0.16, 0.48, -22.5)
                    dish.box("leek", x + 0.53, y + height, z - 0.55, 0.44, 0.17, 0.51, 22.5)
            elif ingredient == "fried_tofu":
                dish.slab("roast", x, y, z, 3.3, 1.18 + lift, 2.75, 0.34, angle, top="fried")
            elif ingredient == "pork" and meal.vessel == "bowl":
                # 排骨留一条浅色骨心，露出肉层。
                height = 1.08 + lift
                dish.slab("pork", x, y, z, 2.5, height, 2.9, 0.35, angle, top="roast")
                dish.box("cream", x, y + height, z, 0.78, 0.32, 3.36, angle)
            elif ingredient == "pumpkin" and k == "pumpkin_millet_congee":
                dish.slab("carrot", x, y, z, 2.68, 1.18 + lift, 2.4, 0.49, angle, top="honey")
            elif ingredient == "pumpkin" and k == "corn_pork_soup":
                # 玉米段用三列错色籽粒和短截面区分南瓜块。
                dish.slab("butter", x, y, z, 3.2, 1.02, 2.9, 0.55, angle)
                for row in (-1, 0, 1):
                    for col in (-1, 0, 1):
                        dish.box("corn", x + col, y + 1.02, z + row * 0.9, 0.94,
                                 0.66 if col == 0 else 0.4, 0.84, angle, pivot=pivot)
            else:
                width = 2.55 if ingredient in {"carrot", "tomato"} else 3.0
                height = (1.1 if k == "di_san_xian" else 1.3) + lift
                top = {"chicken": "roast", "potato": "butter", "pumpkin": "corn"}.get(ingredient)
                dish.slab(mat, x, y, z, width, height, 2.62, 0.43, angle, top=top)
        elif shape == "belly":
            dish.slab("beef", x, y, z, 2.82, 0.72 + lift, 2.6, 0.32, angle)
            dish.slab("cream", x, y + 0.72 + lift, z, 2.8, 0.39, 2.58, 0.31, angle)
            dish.slab("pork", x, y + 1.11 + lift, z, 2.82, 0.76, 2.6, 0.32, angle, top="stew")
            dish.box("roast", x - 0.63, y + 1.87 + lift, z, 0.49, 0.11, 1.56, angle, pivot=pivot)
        elif shape == "strip":
            if k == "twice_cooked_pork" and ingredient == "pork":
                dish.slab("pork", x, y, z, 2.24, 0.75 + lift, 4.05, 0.55, angle)
                dish.box("cream", x - 0.56, y + 0.75 + lift, z, 0.47, 0.18, 3.52, angle, pivot=pivot)
            elif ingredient == "greens":
                dish.box("basil", x, y, z, 0.68, 1.24 + lift, 4.31, angle, top="leek")
                dish.box("leek", x + 0.85, y, z, 0.53, 1.15 + lift, 3.48, angle, top="basil", pivot=pivot)
            elif ingredient == "kelp":
                dish.box("kelp", x, y, z, 1.65, 0.53 + lift, 4.2, angle)
                dish.box("kelp", x, y + 0.53 + lift, z, 1.95, 0.4, 1.52, -angle, top="basil")
            elif ingredient == "eggplant":
                dish.slab("ube", x, y, z, 2.25, 0.91 + lift, 3.8, 0.46, angle)
                dish.box("crumb", x, y + 0.91 + lift, z, 1.25, 0.16, 3.1, angle)
            else:
                # 肉丝和土豆丝成束交错，辣椒与韭菜留成长条。
                pair = ingredient in {"potato", "pork", "carrot", "pepper"}
                width = 0.53 if ingredient == "potato" else 0.76
                length = 4.85 if pair else 3.28
                dish.box(mat, x, y, z, width, 0.58 + lift, length, angle,
                         top="butter" if ingredient == "potato" else None)
                if pair:
                    dish.box(mat, x + width + 0.05, y, z + 0.22, width, 0.42 + lift,
                             length - 0.7, angle, pivot=pivot)
        elif shape == "leaf":
            # 叶片的折边、叶脉随整片旋转。
            dish.slab(mat, x, y, z, 3.55, 0.54 + lift, 3.32, 0.65, angle)
            dish.box("basil" if ingredient != "cabbage" else "leek", x - 0.71, y + 0.54 + lift,
                     z, 1.26, 0.45, 2.63, angle, pivot=pivot)
            dish.box("leek", x + 0.39, y + 0.54 + lift, z, 0.51, 0.29, 2.89, angle, pivot=pivot)
        elif shape == "nut":
            dish.slab("mushroom", x, y, z, 1.23, 0.76 + lift, 1.68, 0.29, angle, top="crumb")
        elif shape == "mushroom":
            height = (1.59 if k == "mushroom_egg_soup" else 1.45) + lift
            dish.box("cream", x, y, z, 1.52, 0.64, 1.48)
            dish.slab(mat, x, y + 0.64, z, 2.95, height - 0.64, 2.77, 0.62, angle)
            dish.box("cream", x, y + height, z, 1.62, 0.14, 0.37, 45)
            dish.box("cream", x, y + height, z, 0.39, 0.15, 1.64, 45)
        elif shape == "egg":
            dish.slab(mat, x, y, z, 3.64, 0.54 + lift, 3.2, 0.67, angle)
            dish.box("butter", x - 0.66, y + 0.54 + lift, z, 1.73, 0.49, 2.16, angle, pivot=pivot)
            dish.box(mat, x + 0.89, y + 0.54 + lift, z + 0.3, 1.23, 0.37, 1.54, angle, pivot=pivot)
        elif shape == "lotus":
            # 三道横梁和两组短隔板围出六个贯穿孔，中心与外缘共用轴心。
            for dz in (-1.42, 0, 1.42):
                dish.box(mat, x, y, z + dz, 3.0 if dz else 3.8, 0.56 + lift, 0.56, angle, pivot=pivot)
            for dz in (-0.71, 0.71):
                for dx in (-1.65, -0.55, 0.55, 1.65):
                    dish.box(mat, x + dx, y, z + dz, 0.5, 0.56 + lift, 0.86, angle, pivot=pivot)
        else:
            raise ValueError("未知食材剪影: " + shape)



    def spread(rows):
        """依次摆放配料，顺序决定相邻食材的切面高差。

        Args:
            rows: 非空的配料表，每行依次为材质、横纵偏移、切法、增高量和旋转角。
                长度以 1/16 格为单位，角度以度为单位。
        """
        for mat, x, z, shape, lift, angle in rows:
            piece(mat, x, z, shape, lift, angle)

    meat = {
        "kung_pao_chicken": [("chicken", -3, -2, "cube", 0.25, -22.5), ("chicken", 0, -3, "cube", 0.45, 0),
            ("chicken", 2.5, 0, "cube", 0.2, 22.5), ("chicken", -1.8, 2, "cube", 0.5, -22.5),
            ("chicken", 3, 3.1, "cube", 0.4, 0), ("pepper", 4.0, 1.1, "leaf", 0.59, 22.5),
            ("pepper", -3.8, 0.8, "leaf", 0.25, -22.5), ("pepper", 0.8, 3.5, "leaf", 0.35, 45),
            ("chili", -1.9, -0.6, "strip", 1.31, 45), ("chili", 1.7, -1.2, "strip", 1.39, -22.5),
            ("peanut", -3.3, 3.7, "nut", 1.22, 0), ("peanut", 0.4, 3.7, "nut", 1.05, 0),
            ("peanut", 3.5, -2.5, "nut", 0.75, 0), ("peanut", -1.5, -0.2, "nut", 1.29, 0)],
        "red_braised_pork": [("belly", -3, -2, "belly", 0, -22.5), ("belly", 0, -2.2, "belly", 0.2, 22.5),
            ("belly", 3, -1.7, "belly", 0.1, -22.5), ("belly", -1.53, 0.98, "belly", 0.45, 0),
            ("belly", 1.46, 1.09, "belly", 0.4, 22.5), ("belly", -3.6, 3.65, "belly", 0.25, 0),
            ("belly", 3.6, 3.55, "belly", 0.3, -22.5)],
        "twice_cooked_pork": [("pork", -3, -2.3, "strip", 0.2, -22.5), ("pork", -0.4, -2.7, "strip", 0.4, 22.5),
            ("pork", 2.2, -1.9, "strip", 0.3, 0), ("pepper", -2.8, 1, "leaf", 0.3, 22.5),
            ("pork", 0.1, 1, "strip", 0.45, 45), ("pepper", 2.7, 2.5, "leaf", 0.35, -22.5)],
        "pepper_pork": [("pork", -3.2, -2, "strip", 0, -45), ("pepper", -1.4, -2.6, "strip", 0.2, 22.5),
            ("pork", 1, -2.3, "strip", 0.3, 45), ("pepper", 3, -0.5, "strip", 0.2, 0),
            ("pork", -2.5, 1.2, "strip", 0.45, 22.5), ("pork", 0.2, 1.7, "strip", 0.35, -22.5),
            ("pepper", 2.7, 2.8, "strip", 0.1, 45)],
        "fish_fragrant_pork": [("pork", -3, -2, "strip", 0.1, -22.5), ("carrot", -1, -2.8, "strip", 0.2, 45),
            ("pork", 1.5, -2, "strip", 0.3, 22.5), ("mushroom", 3, 0, "mushroom", 0.2, 0),
            ("pork", -2.5, 1.5, "strip", 0.3, 45), ("carrot", 0, 1.6, "strip", 0.4, -22.5),
            ("pork", 2, 2.7, "strip", 0.25, 0)],
        "mushroom_chicken": [("chicken", -3, -2, "cube", 0.2, -22.5), ("mushroom", 0, -2.7, "mushroom", 0.1, 0),
            ("chicken", 2.8, -1.5, "cube", 0.35, 22.5), ("mushroom", -2.5, 1.2, "mushroom", 0.2, 0),
            ("chicken", 0.2, 1.1, "cube", 0.4, 0), ("mushroom", 2.5, 3, "mushroom", 0.15, 0)],
        "braised_chicken": [("chicken", -2.5, -2, "cube", 0.2, 0), ("potato", 0.4, -2.6, "cube", 0.2, 22.5),
            ("mushroom", 3, -0.7, "mushroom", 0.1, 0), ("pepper", -3, 1.5, "leaf", 0.3, 22.5),
            ("chicken", 0, 1, "cube", 0.4, -22.5), ("potato", 3, 2.3, "cube", 0.2, 0)],
    }
    if k in meat:
        spread(meat[k])
        # 将较薄的配菜插在肉块的空隙，俯视时也能看清花生、辣椒与姜片。
        accents = {
            "kung_pao_chicken": ("chili", "crumb", "pickle"),
            "twice_cooked_pork": ("leek", "chili", "basil"),
            "pepper_pork": ("basil", "leek", "pork"),
            "fish_fragrant_pork": ("carrot", "mushroom", "chili"),
            "mushroom_chicken": ("butter", "chicken", "mushroom"),
            "braised_chicken": ("lettuce", "chicken", "basil"),
        }
        if k in {"pepper_pork", "fish_fragrant_pork"}:
            # 斜搭在底层肉丝上，给盘心留出明显的堆叠高度。
            for index, (x, z) in enumerate(((-2.67, 1.53), (0, -1.43), (2.45, 0.34))):
                color = "lettuce" if k == "pepper_pork" else "carrot"
                angle = 45 if index == 1 else -45
                dish.box(color, x, y, z, 0.66, 1.25 + index * 0.1, 4.8, angle)
                dish.box("pork", x - 0.8, y, z, 0.75, 1.15 + index * 0.12, 4.6, angle, pivot=(x, z))
        if k == "red_braised_pork":
            # 用小块收汁的肉丁填补五花肉之间的空隙。
            for x, z in ((-0.24, 3.63), (3.58, 0.16), (-3.67, 0.23)):
                dish.box("roast", x, y, z, 1.13, 1.22, 1.65, -22.5)
        if k in accents:
            left, middle, right = accents[k]
            dish.box(left, -3.8, y, -0.52, 0.94, 1.37, 2.66, 22.5)
            dish.box(middle, 0.44, y, 0.06, 1.17, 1.45, 2.05, -45)
            dish.box(right, 3.51, y, -2.75, 1.05, 1.33, 2.44, 22.5)
    elif k == "braised_fish":
        # 从鱼头到尾柄逐级收窄，错开的双尾鳍与三道斜刀口在俯视时仍能辨认。
        dish.slab("roast", -0.8, y, 0, 7.6, 1.08, 4.35, 0.95, top="pork")
        dish.slab("stew", -4.31, y, 0, 2.75, 1.2, 3.34, 0.55, top="roast")
        dish.box("cream", -4.5, y + 1.2, 0.48, 0.87, 0.13, 0.87)
        dish.box("nori", -4.55, y + 1.33, 0.51, 0.52, 0.14, 0.52)
        dish.box("roast", 3.3, y, 0, 1.7, 0.81, 1.61)
        for sign in (-1, 1):
            dish.box("pork", 4.67, y, sign * 0.81, 2.48, 0.67, 1.24, -sign * 22.5, top="roast")
            dish.box("roast", 0, y, sign * 2.21, 2.81, 0.47, 1.04, sign * 22.5)
            dish.box("leek", -2.1 * sign, y, sign * 3.35, 3.74, 0.4, 0.72, -22.5)
        for x in (-1.97, -0.15, 1.67):
            dish.box("cod", x, y + 1.08, 0, 0.51, 0.16, 3.2, 22.5)
        dish.box("basil", -0.52, y + 1.24, 0.62, 3.51, 0.17, 0.53, -22.5)

    elif k == "mapo_tofu":
        spread([("tofu", -3, -2.4, "cube", 0.4, 0), ("tofu", 0, -2.7, "cube", 0.3, 22.5),
            ("tofu", 3, -1.6, "cube", 0.5, 0), ("tofu", -2.5, 1, "cube", 0.55, 0),
            ("tofu", 0.5, 1, "cube", 0.6, -22.5), ("tofu", 3, 3.1, "cube", 0.35, 0),
            ("tofu", -3.6, 3.3, "cube", 0.45, 22.5), ("tofu", 0.1, 3.7, "cube", 0.5, -22.5),
            ("tofu", 3.9, 0.6, "cube", 0.42, 45)])
        # 牛肉末沿豆腐间的红油分布，露出深色碎粒。
        for x, z in ((-4.25, 0), (-1.37, -0.7), (1.6, -0.6), (3.78, -3.61), (-2.1, 3.72), (1.82, 3.92)):
            dish.box("beef", x, y, z, 0.96, 0.72, 0.84, 22.5)
    elif k == "homestyle_tofu":
        spread([("fried_tofu", -3, -2, "cube", 0.3, 22.5), ("mushroom", 0, -2.4, "mushroom", 0.3, 0),
            ("pepper", 3, -1.6, "leaf", 0.25, -22.5), ("fried_tofu", -1.5, 1, "cube", 0.55, 0),
            ("fried_tofu", 2, 2.2, "cube", 0.45, 22.5), ("pepper", -3, 3.3, "leaf", 0.25, 22.5)])
    elif k in {"potato_beef_stew", "tomato_beef_stew", "cabbage_tofu_stew", "radish_pork_soup",
               "corn_pork_soup", "kelp_pork_soup", "tomato_egg_soup", "mushroom_egg_soup", "pumpkin_millet_congee"}:
        layouts = {
            "potato_beef_stew": [("beef", -2.6, -1.8, "cube"), ("potato", 1, -2.3, "cube"), ("carrot", 3, 0, "cube"), ("beef", -1, 1, "cube"), ("potato", 2, 2.6, "cube")],
            "tomato_beef_stew": [("beef", -2.4, -1.6, "cube"), ("tomato", 1, -2.2, "cube"), ("beef", 2.8, 0.4, "cube"), ("tomato", -1, 2.4, "cube")],
            "cabbage_tofu_stew": [("cabbage", -2.8, -1.8, "leaf"), ("tofu", 0.3, -2, "cube"), ("cabbage", 3, 0, "leaf"), ("tofu", -2, 1.8, "cube"), ("tofu", 1, 2.3, "cube")],
            "radish_pork_soup": [("radish", -2.6, -1.5, "cube"), ("pork", 1, -2.1, "cube"), ("radish", 2.8, 1.1, "cube"), ("pork", -1.2, 2.1, "cube")],
            "corn_pork_soup": [("pumpkin", -2.5, -1.7, "cube"), ("pork", 1, -2, "cube"), ("carrot", 3, 1.4, "cube"), ("pork", -1, 2.2, "cube")],
            "kelp_pork_soup": [("kelp", -2.6, -1.7, "strip"), ("pork", 1.2, -2, "cube"), ("kelp", 2.7, 1, "strip"), ("pork", -1, 2.1, "cube")],
            "tomato_egg_soup": [("tomato", -2.5, -1.3, "cube"), ("egg", 1.5, -1.6, "egg"), ("tomato", 2.5, 2, "cube"), ("egg", -2, 2.2, "egg")],
            "mushroom_egg_soup": [("mushroom", -2.5, -1.6, "mushroom"), ("mushroom", 2.2, -1.8, "mushroom"), ("egg", -1, 1.3, "egg"), ("egg", 2.2, 2, "egg")],
            "pumpkin_millet_congee": [("pumpkin", -2, -1.2, "cube"), ("pumpkin", 1.8, 1.2, "cube"), ("pumpkin", 2.6, -2.55, "cube")],
        }
        spread([(mat, x, z, shape, 0.2 + i % 2 * 0.18, (-22.5, 0, 22.5)[i % 3])
                for i, (mat, x, z, shape) in enumerate(layouts[k])])
        # 汤料之间露出连贯液面，粥面留浅色小米，排骨汤点姜片。
        garnish = {
            "tomato_egg_soup": "leek", "mushroom_egg_soup": "leek", "pumpkin_millet_congee": "butter",
            "tomato_beef_stew": "milk", "potato_beef_stew": "carrot", "cabbage_tofu_stew": "leek",
            "kelp_pork_soup": "butter", "corn_pork_soup": "carrot", "radish_pork_soup": "butter",
        }[k]
        for x, z in ((-3.5, 0.55), (-3.12, 3.18), (0.18, -0.38), (3.5, -2.36), (1.32, 3.84)):
            dish.box(garnish, x, y, z, 0.71, 0.28, 1.25, 45)
        if k in {"tomato_egg_soup", "mushroom_egg_soup"}:
            # 鸡蛋汤的薄蛋花沿汤面展开，葱段压在蛋花上。
            for x, z, angle in ((-3.65, 1.14, 45), (0, -3.15, -45), (3.6, 0, 22.5)):
                dish.box("butter", x, y, z, 0.93, 0.4, 2.44, angle)
                dish.box("basil", x, y + 0.4, z, 0.58, 0.21, 0.86, angle)
        if k == "pumpkin_millet_congee":
            for x, z in ((-2, 2.6), (0.6, -2.15), (-3.8, -2.78), (3.6, 3.6)):
                dish.box("rice", x, y, z, 0.51, 0.21, 0.64, -22.5)
                dish.box("corn", x + 0.6, y, z - 0.7, 0.55, 0.26, 0.65)
    elif k == "shredded_potatoes":
        for i, (x, z, angle) in enumerate(((-3.6, -2.3, -45), (-1.8, -2.5, 22.5), (0.1, -2.2, 45),
                (2.2, -2.1, -22.5), (3.7, -0.8, 45), (-3.2, 0.2, 22.5), (-1.1, 0.5, -45),
                (1.1, 0.4, 22.5), (3.2, 1.4, -22.5), (-2.1, 2.8, 45), (0.1, 2.9, -22.5), (2.2, 2.7, 22.5))):
            piece("potato", x, z, "strip", 0.18 + (i % 3) * 0.12, angle)
        for x, z, angle in ((-2.8, -1, 22.5), (0.2, -1.4, -45), (2.8, 2, 45)):
            piece("chili", x, z, "strip", 0.65, angle)
        for x, z, angle in ((-2, 1.4, 0), (2.8, -2.8, 22.5)):
            dish.box("lettuce", x, y, z, 0.58, 1.19, 3.48, angle)
        for index, x in enumerate((-2.8, -1.3, 0.2, 1.7, 3.2)):
            dish.box("crumb", x, y, 0.45, 0.55, 1.25 + index * 0.08, 6.41, 22.5, top="butter")
    elif k in {"scallion_tofu", "sauteed_lotus_root", "spinach_peanuts", "stir_fried_cabbage", "di_san_xian",
               "chive_eggs", "onion_eggs", "pepper_eggs"}:
        if k == "scallion_tofu":
            spread([("tofu", x, z, "cube", 0.25 + i % 2 * 0.25, (-22.5, 0, 22.5)[i % 3])
                    for i, (x, z) in enumerate(((-3, -2), (0, -2.4), (3, -1.8), (-2.5, 1.2), (1, 1), (3, 3)))])
        elif k == "sauteed_lotus_root":
            spread([("lotus", x, z, "lotus", 0.2 + i % 3 * 0.15, angle)
                    for i, (x, z, angle) in enumerate(((-2.4, -2.3, 0), (1.75, -2.55, 22.5), (3, 1, -22.5), (-2.8, 1.6, 45), (0.3, 3, 0)))])
            for x, z in ((-3.3, -1.72), (0.46, -2.12), (1.3, 2.36)):
                dish.box("leek", x, y, z, 0.65, 1.24, 1.02, 22.5)
        elif k == "spinach_peanuts":
            spread([("greens", x, z, "leaf", 0.15 + i % 2 * 0.25, angle)
                    for i, (x, z, angle) in enumerate(((-2.7, -2, 22.5), (0.2, -2.4, -22.5), (2.8, -0.6, 45), (-1.8, 1, -45), (1, 2, 22.5), (-2, 3, 0)))])
            spread([("peanut", -3, 3.5, "nut", 0.7, 0), ("peanut", 0, 2.8, "nut", 0.72, 0), ("peanut", 3, 2.4, "nut", 0.7, 0)])
            for x, z in ((-3.48, -1.6), (1.5, -2.51), (-0.5, 0.48), (3.1, 0.1)):
                dish.slab("roast", x, y, z, 1.1, 1.55, 1.45, 0.25, 22.5, top="mushroom")
        elif k == "stir_fried_cabbage":
            spread([("cabbage", x, z, "leaf", 0.15 + i % 3 * 0.22, angle)
                    for i, (x, z, angle) in enumerate(((-3, -2, 22.5), (0, -2.5, -22.5), (3, -1, 45), (-2.5, 1, -45), (0.5, 1, 22.5), (2.5, 3, 0)))])
            for x, z in ((-3.6, 0.15), (1.45, -1.59), (2.3, 2.88)):
                dish.box("chili", x, y, z, 0.64, 1.66, 2.37, -45)
        elif k == "di_san_xian":
            spread([("potato", -2.8, -2, "cube", 0.25, 22.5), ("eggplant", 0.5, -2.4, "strip", 0.2, -22.5),
                ("pepper", 3, -0.8, "leaf", 0.2, 45), ("eggplant", -2.8, 1.5, "strip", 0.4, 22.5),
                ("potato", 0.2, 1.6, "cube", 0.35, 0), ("pepper", 2.6, 2.5, "leaf", 0.2, -22.5)])
        else:
            if k == "chive_eggs":
                egg_locs = ((-2.8, -2, 22.5), (0.3, -2.5, -22.5), (2.8, -0.8, 45), (-1.7, 1.1, 0), (1.2, 2.7, 22.5))
            elif k == "onion_eggs":
                egg_locs = ((-2.8, -1.8, -22.5), (0.2, -2.5, 22.5), (2.8, -0.8, 0), (-1.8, 1.7, 45), (1.4, 2.6, -22.5))
            else:
                egg_locs = ((-2.6, -2, 45), (0.8, -2.4, 0), (2.8, -0.3, -22.5), (-2.2, 1.7, 22.5), (0.7, 2.8, -45))
            spread([("egg", x, z, "egg", 0.2 + i % 3 * 0.18, angle)
                    for i, (x, z, angle) in enumerate(egg_locs)])
            if k == "onion_eggs":
                # 紫皮洋葱的切面沿同一中心转动，外层嵌进蛋块。
                for x, z, angle in ((-3.2, -0.2, 0), (-0.2, -0.5, 22.5), (2.8, 1.4, -22.5)):
                    for sign in (-1, 1):
                        dish.box("ube", x + sign * 1.06, y, z, 0.48, 1.65, 1.68, angle,
                                 top="milk", pivot=(x, z))
                        dish.box("ube", x, y, z + sign * 1.08, 2.12, 1.65, 0.48, angle,
                                 top="milk", pivot=(x, z))
            else:
                companion = "greens" if k == "chive_eggs" else "pepper"
                spread([(companion, x, z, "leaf" if k == "pepper_eggs" else "strip", 0.35, angle)
                        for x, z, angle in ((-3.4, 0, 22.5), (0, -0.3, -22.5), (3, -1.2, 45), (0.8, 3.5, 0))])
    elif k in rice_keys:
        # 逐层收窄饭面，留出碗沿与配菜的高度。
        dish.slab(grain, 0, y, 0, 9.55, 0.65, 9.35, 1.32)
        dish.slab(grain, 0, y + 0.65, 0, 7.75, 0.52, 7.55, 1.21)
        y += 1.17
        if k == "tomato_egg_noodles":
            # 面条在两侧交错，中央留给番茄和蛋花。
            for index, x in enumerate((-3.18, -2.42, -1.66, 1.66, 2.42, 3.18)):
                dish.box("butter", x, y, 0, 0.53, 0.31 + 0.055 * index, 5.3, 22.5)
            for x, z, angle in ((-2, -2.1, 22.5), (1.9, 1.5, -22.5)):
                dish.slab("tomato", x, y, z, 3.15, 1.27, 2.52, 0.45, angle)
            piece("egg", -1.4, 1.35, "egg", 0.27, 22.5)
            piece("egg", 1.23, -1.66, "egg", 0.22, -22.5)
            dish.box("leek", 0.4, y + 1.21, -0.4, 0.65, 0.22, 2.21, -45)
        elif k == "braised_pork_rice":
            # 卤肉偏放在一侧，让白饭和洋葱露出来。
            for index, (x, z) in enumerate(((-0.9, -2.25), (1.68, -2), (-0.64, 0.12),
                                             (2.19, 0.38), (-0.66, 2.58), (1.85, 2.54))):
                height = 0.76 + index * 0.12
                angle = (-22.5, 0, 22.5)[index % 3]
                dish.box("pork", x, y, z, 2.27, height, 2.13, angle, top="stew")
                dish.box("cream", x, y + height, z, 0.49, 0.17, 1.86, angle)
            for x, z in ((-2.8, -1.7), (-2.4, 0.4), (-2.65, 2.25)):
                dish.box("milk", x, y, z, 0.56, 0.3, 1.7, -45)
        else:
            # 炒饭用小粒配菜，酱油饭露出酱色米粒，扬州饭另放豌豆和火腿丁。
            bits = ("yolk", "carrot", "edamame", "ham") if k == "yangzhou_fried_rice" else ("yolk", "basil", "roast", "crumb", "stew")
            dish.slab(grain, 0, y, 0, 5.3, 0.69, 5.2, 0.75)
            for row in range(-2, 3):
                for col in range(-2, 3):
                    # 四角落在饭堆的削角之外。
                    if abs(col) + abs(row) == 4:
                        continue
                    index = row * 5 + col
                    x = 1.48 * col + 0.31 * math.sin(index * 3.8)
                    z = 1.44 * row + 0.29 * math.cos(index * 2.2)
                    surface = y + (0.69 if max(abs(col), abs(row)) < 2 else 0)
                    mat = bits[(col + 2 * row + row * col) % len(bits)]
                    dish.box(mat, x, surface, z, 0.96, 0.65 + 0.1 * (index % 4), 0.88, 22.5 * (index % 3 - 1))
                    dish.box(grain, x - 0.57, surface, z + 0.57, 0.53, 0.35, 0.88, -22.5)


    particle = {"kung_pao_chicken": "chicken", "red_braised_pork": "pork", "twice_cooked_pork": "pork",
        "pepper_pork": "pork", "fish_fragrant_pork": "pork", "potato_beef_stew": "beef",
        "tomato_beef_stew": "beef", "mushroom_chicken": "chicken", "braised_chicken": "chicken",
        "braised_fish": "cod", "mapo_tofu": "cream", "homestyle_tofu": "fried", "cabbage_tofu_stew": "lettuce",
        "scallion_tofu": "cream", "shredded_potatoes": "crumb", "stir_fried_cabbage": "lettuce",
        "di_san_xian": "dragon", "chive_eggs": "yolk", "onion_eggs": "yolk", "pepper_eggs": "yolk",
        "sauteed_lotus_root": "rice", "spinach_peanuts": "lettuce", "tomato_egg_soup": "tomato",
        "kelp_pork_soup": "broth", "radish_pork_soup": "broth", "corn_pork_soup": "broth",
        "mushroom_egg_soup": "broth", "pumpkin_millet_congee": "corn", "yangzhou_fried_rice": "rice",
        "soy_sauce_fried_rice": "rice", "tomato_egg_noodles": "pasta", "braised_pork_rice": "rice"}[k]
    elements = []
    for _, _, element in dish.elements:
        element = json.loads(json.dumps(element))
        for point in (element["from"], element["to"]):
            point[0] = round(point[0] + 8, 5)
            point[1] = round(point[1], 5)
            point[2] = round(point[2] + 8, 5)
        if "rotation" in element:
            x, height, z = element["rotation"]["origin"]
            element["rotation"]["origin"] = [round(x + 8, 5), round(height, 5), round(z + 8, 5)]
        elements.append(element)
    return SharedModel(elements, particle)


@dataclass(frozen=True)
class Meal:
    """家常菜的唯一内容清单，关联注册参数、配方和两套独立美术资源。

    Args:
        key: 未被其他物品占用的 snake_case 注册路径，不能为空。
        chinese: 简体中文显示名，不能为空。
        english: 英文显示名，不能为空。
        nutrition: 饥饿恢复点数，1 点为半格，须为正。
        effect: comfort、nourishment 或 None，None 表示不附加效果。
        vessel: plate、bowl、rice 或 noodles，决定容器外形和选取框。
        ingredients: 空格分隔的原料 ID；m:、f: 分别指原版、前置，无前缀指本模组。
        cooking_ticks: 厨锅耗时，单位游戏刻；0 表示工作台冷拌。
    """

    key: str
    chinese: str
    english: str
    nutrition: int
    effect: str | None
    vessel: str
    ingredients: str
    cooking_ticks: int = 200


# 每道菜均手工选料；两份相同原料在厨锅中占两个槽，避免按堆叠数量误匹配。
MEALS = (
    Meal("kung_pao_chicken", "宫保鸡丁", "Kung Pao Chicken", 11, "nourishment", "plate", "f:chicken_cuts peanut cucumber dried_chili soy_sauce"),
    Meal("red_braised_pork", "红烧肉", "Red-braised Pork Belly", 12, "nourishment", "plate", "f:bacon soy_sauce m:sugar ginger", 300),
    Meal("twice_cooked_pork", "回锅肉", "Twice-cooked Pork", 11, "nourishment", "plate", "f:bacon bell_pepper leek chili_paste"),
    Meal("pepper_pork", "青椒肉丝", "Shredded Pork with Peppers", 10, "nourishment", "plate", "m:porkchop bell_pepper garlic soy_sauce"),
    Meal("fish_fragrant_pork", "鱼香肉丝", "Fish-fragrant Shredded Pork", 11, "nourishment", "plate", "m:porkchop m:carrot m:brown_mushroom chili_paste rice_vinegar"),
    Meal("potato_beef_stew", "土豆炖牛肉", "Beef and Potato Stew", 12, "nourishment", "bowl", "m:beef m:potato m:carrot soy_sauce", 300),
    Meal("tomato_beef_stew", "番茄炖牛腩", "Tomato Beef Stew", 11, "nourishment", "bowl", "m:beef f:tomato f:onion ginger", 300),
    Meal("mushroom_chicken", "香菇滑鸡", "Chicken with Mushrooms", 10, "nourishment", "plate", "f:chicken_cuts m:brown_mushroom ginger soy_sauce"),
    Meal("braised_chicken", "黄焖鸡", "Homestyle Braised Chicken", 12, "nourishment", "bowl", "f:chicken_cuts m:potato m:brown_mushroom bell_pepper soy_sauce", 300),
    Meal("braised_fish", "红烧鱼", "Braised Fish", 11, "nourishment", "plate", "m:cod ginger garlic soy_sauce m:sugar", 300),
    Meal("mapo_tofu", "麻婆豆腐", "Mapo Tofu", 10, "nourishment", "plate", "tofu f:minced_beef chili_paste garlic"),
    Meal("homestyle_tofu", "家常豆腐", "Homestyle Tofu", 9, "comfort", "plate", "tofu bell_pepper m:brown_mushroom soy_sauce cooking_oil"),
    Meal("cabbage_tofu_stew", "白菜炖豆腐", "Cabbage and Tofu Stew", 8, "comfort", "bowl", "chinese_cabbage tofu ginger sea_salt", 240),
    Meal("scallion_tofu", "小葱拌豆腐", "Tofu with Chives", 6, None, "plate", "tofu chives sea_salt", 0),
    Meal("shredded_potatoes", "酸辣土豆丝", "Hot and Sour Shredded Potatoes", 7, "comfort", "plate", "m:potato chili_pepper rice_vinegar cooking_oil"),
    Meal("stir_fried_cabbage", "手撕包菜", "Stir-fried Cabbage", 7, "comfort", "plate", "f:cabbage dried_chili garlic cooking_oil"),
    Meal("di_san_xian", "地三鲜", "Three Treasures Stir-fry", 9, "comfort", "plate", "m:potato eggplant bell_pepper soy_sauce cooking_oil"),
    Meal("chive_eggs", "韭菜炒鸡蛋", "Scrambled Eggs with Chives", 8, "comfort", "plate", "chives m:egg sea_salt cooking_oil"),
    Meal("onion_eggs", "洋葱炒鸡蛋", "Scrambled Eggs with Onions", 8, "comfort", "plate", "f:onion m:egg sea_salt cooking_oil"),
    Meal("pepper_eggs", "青椒炒鸡蛋", "Scrambled Eggs with Peppers", 8, "comfort", "plate", "bell_pepper m:egg sea_salt cooking_oil"),
    Meal("sauteed_lotus_root", "清炒藕片", "Stir-fried Lotus Root", 7, "comfort", "plate", "lotus_slices chives garlic cooking_oil"),
    Meal("spinach_peanuts", "菠菜拌花生", "Spinach and Peanut Salad", 7, None, "plate", "spinach peanut garlic rice_vinegar", 0),
    Meal("tomato_egg_soup", "番茄鸡蛋汤", "Tomato and Egg Soup", 8, "comfort", "bowl", "f:tomato m:egg chives sea_salt ginger"),
    Meal("kelp_pork_soup", "海带排骨汤", "Kelp and Pork Soup", 10, "comfort", "bowl", "m:dried_kelp m:porkchop ginger sea_salt", 300),
    Meal("radish_pork_soup", "萝卜排骨汤", "Radish and Pork Soup", 10, "comfort", "bowl", "white_radish m:porkchop ginger sea_salt", 300),
    Meal("corn_pork_soup", "玉米排骨汤", "Corn and Pork Soup", 10, "comfort", "bowl", "corn m:porkchop m:carrot ginger", 300),
    Meal("mushroom_egg_soup", "菌菇鸡蛋汤", "Mushroom and Egg Soup", 8, "comfort", "bowl", "m:brown_mushroom m:egg chives sea_salt"),
    Meal("pumpkin_millet_congee", "南瓜小米粥", "Pumpkin Millet Congee", 8, "comfort", "bowl", "m:pumpkin millet m:sugar", 240),
    Meal("yangzhou_fried_rice", "扬州炒饭", "Yangzhou Fried Rice", 12, "nourishment", "rice", "f:rice m:egg m:carrot pea f:bacon cooking_oil"),
    Meal("soy_sauce_fried_rice", "酱油炒饭", "Soy Sauce Fried Rice", 11, "nourishment", "rice", "f:rice soy_sauce m:egg chives cooking_oil"),
    Meal("tomato_egg_noodles", "番茄鸡蛋面", "Tomato and Egg Noodles", 11, "nourishment", "noodles", "f:raw_pasta f:tomato m:egg chives"),
    Meal("braised_pork_rice", "卤肉饭", "Braised Pork Rice", 12, "nourishment", "rice", "f:rice f:bacon soy_sauce five_spice f:onion", 300),
)


def item_id(short: str) -> str:
    """将清单中的短 ID 展开成完整资源 ID。

    Args:
        short: 非空物品 ID，m: 和 f: 为命名空间缩写，不能为 None。

    Returns:
        可用于配方原料和进度条件的完整资源 ID。
    """
    namespace, separator, path = short.partition(":")
    # 无前缀的条目均为本模组食材，避免把常见名称误归到原版。
    if not separator:
        return "harvestkit:" + short
    return {"m": "minecraft", "f": "farmersdelight"}.get(namespace, namespace) + ":" + path


def read_icon(key: str) -> Image.Image:
    """读取独立原画，供一致性检查和预览使用。

    Args:
        key: 菜品或基础食材的非空资源 ID，不含命名空间。

    Returns:
        带二值透明通道的 16×16 像素图。

    Raises:
        ValueError: 图标格式、尺寸或透明度不符合静态物品约定。
    """
    path = ASSETS / f"textures/item/{key}.png"
    with Image.open(path) as source:
        # 错误资源在写模型前报出，方便直接修正原画。
        if source.format != "PNG" or source.size != (16, 16):
            raise ValueError(f"物品图标须为 16×16 PNG，文件为 {path}")
        image = source.convert("RGBA")
    if set(image.getchannel("A").tobytes()) != {0, 255}:
        raise ValueError(f"物品图标须同时含有透明和不透明像素，文件为 {path}")
    return image


def make_atlas() -> Image.Image:
    """读取项目现有 cuisine.png，供模型与预览共享同一套 UV。

    Returns:
        256×256 不透明图集，每种材质占两个相邻的 16×16 色块。
    """
    return Image.open(ASSETS / "textures/item/cuisine.png").convert("RGB")


def png_bytes(image: Image.Image) -> bytes:
    """将图像编码到内存，供写入和只读一致性检查共用。

    Args:
        image: 已完成的 Pillow 图像，不能为 None。

    Returns:
        不含时间戳的 PNG 二进制内容。
    """
    stream = io.BytesIO()
    image.save(stream, format="PNG", optimize=True)
    return stream.getvalue()


def json_bytes(value, compact=False) -> bytes:
    """以确定的 UTF-8 格式导出资源，便于重复生成和审查。

    Args:
        value: 可 JSON 序列化的值，不能为 None。
        compact: 是否采用紧凑格式，模型部件使用紧凑格式缩小体积。

    Returns:
        以换行结束的 UTF-8 JSON 内容。
    """
    options = {"separators": (",", ":")} if compact else {"indent": 2}
    return (json.dumps(value, ensure_ascii=False, **options) + "\n").encode("utf8")


def advancement(recipe_path, first_ingredient):
    """将首种食材的获取与配方解锁关联，沿用本仓库的配方书进度结构。

    Args:
        recipe_path: 不含命名空间的配方路径，不能为空。
        first_ingredient: 用于发现配方的完整物品 ID，不能为空。

    Returns:
        Minecraft 配方进度的 JSON 对象。
    """
    recipe = "harvestkit:" + recipe_path
    return {"parent": "minecraft:recipes/root", "criteria": {
        "has_ingredient": {"trigger": "minecraft:inventory_changed",
                           "conditions": {"items": [{"items": first_ingredient}]}},
        "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": recipe}}},
        "requirements": [["has_ingredient", "has_the_recipe"]], "rewards": {"recipes": [recipe]}}


def registry_source(models) -> bytes:
    """生成只负责提供登记参数的 Java 清单，实际注册仍交由 ModItems。

    Args:
        models: 按菜品 ID 索引的完整 SharedModel 字典，不能为 None。

    Returns:
        使用中文 Javadoc 的 Java 21 源文件，编码 UTF-8。
    """
    rows = []
    for meal in MEALS:
        width, height, depth = models[meal.key].bounds()
        effect = "null" if meal.effect is None else "ModEffects." + meal.effect.upper()
        rows.append(f"            // {meal.chinese}。\n"
                    f'            new Definition("{meal.key}", {meal.nutrition}, {effect}, {width}, {height}, {depth})')
    entries = ",\n".join(rows)
    return f'''package farmerdelight.core.registry;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.List;

/** 家常菜登记参数，由 scripts/generate_homestyle.py 维护；注册与食用行为由 ModItems 统一处理。 */
final class HomeCookingMenu {{
    /** 按菜谱顺序排列的不可变清单；尺寸取模型真实边界，避免摆盘超出选取框。 */
    private static final List<Definition> MEALS = List.of(
{entries});

    private HomeCookingMenu() {{}}

    /**
     * 提供本批家常菜的营养、效果与摆放尺寸。
     *
     * @return 按肉菜、素菜、汤羹、主食排列的只读定义，不含基础豆腐
     */
    static List<Definition> all() {{
        return MEALS;
    }}

    /**
     * 连接同名物品、摆盘与食用属性的一条登记定义。
     *
     * @param id 未占用的 snake_case 注册路径，不能为空
     * @param nutrition 每份恢复的饥饿值，须为正，1 点为半格；增大后更顶饿
     * @param effect 食用后持续 60 秒的一级效果，null 表示无效果
     * @param width 选框宽度，1 至 16，单位为 1/16 格
     * @param height 选框高度，1 至 16，单位为 1/16 格
     * @param depth 选框深度，1 至 16，单位为 1/16 格
     */
    record Definition(String id, int nutrition, RegistryEntry<StatusEffect> effect,
                      int width, int height, int depth) {{}}
}}
'''.encode("utf8")


def render_model(model: SharedModel, atlas: Image.Image, size=(240, 208)) -> Image.Image:
    """按实际模型面和 UV 软件渲染预览，以便检查摆盘而不冒充游戏截图。

    Args:
        model: 已构造完成的菜品模型，不能为 None。
        atlas: 与模型 UV 对应的 256×256 图集，不能为 None。
        size: 正的输出宽高像素对，默认 240×208。

    Returns:
        使用最近邻材质和深度缓冲的等距预览图，不含游戏光照效果。
    """
    width, height = size
    scale = min(width / 23, height / 21)
    image = Image.new("RGB", size, "#e8e4d6")
    pixels = image.load()
    texture = atlas.load()
    depth_buffer = [-math.inf] * (width * height)
    # 每张图采用同一盘心和桌面高度，便于横向比较造型与实际大小。
    origin_x, origin_y = width / 2, height * 0.61
    face_indices = {"north": (0, 4, 5, 1), "south": (3, 2, 6, 7),
                    "west": (0, 3, 7, 4), "east": (2, 1, 5, 6),
                    "up": (4, 7, 6, 5), "down": (0, 1, 2, 3)}
    for element in model.elements:
        left, bottom, back = element["from"]
        right, top, front = element["to"]
        vertices = [(left, bottom, back), (right, bottom, back), (right, bottom, front), (left, bottom, front),
                    (left, top, back), (right, top, back), (right, top, front), (left, top, front)]
        rotation = element.get("rotation", {})
        angle = math.radians(rotation.get("angle", 0))
        pivot_x, _, pivot_z = rotation.get("origin", (8, 0, 8))
        transformed = []
        for x, y, z in vertices:
            dx, dz = x - pivot_x, z - pivot_z
            transformed.append((pivot_x + dx * math.cos(angle) + dz * math.sin(angle) - 8, y,
                                pivot_z - dx * math.sin(angle) + dz * math.cos(angle) - 8))
        for face, indices in face_indices.items():
            points = [transformed[index] for index in indices]
            edge_a = tuple(points[1][axis] - points[0][axis] for axis in range(3))
            edge_b = tuple(points[2][axis] - points[1][axis] for axis in range(3))
            normal = (edge_a[1] * edge_b[2] - edge_a[2] * edge_b[1],
                      edge_a[2] * edge_b[0] - edge_a[0] * edge_b[2],
                      edge_a[0] * edge_b[1] - edge_a[1] * edge_b[0])
            # 顶点顺序朝外，背向观察者的面可以跳过，不改变深度遮挡结果。
            if normal[0] + normal[1] * 1.5 + normal[2] <= 0:
                continue
            projected = [(origin_x + (x - z) * 0.8660254 * scale,
                          origin_y + ((x + z) * 0.5 - y) * scale, x + z + y * 1.5) for x, y, z in points]
            u1, v1, u2, v2 = element["faces"][face]["uv"]
            coordinates = ((u1 * 16, v2 * 16), (u2 * 16, v2 * 16),
                           (u2 * 16, v1 * 16), (u1 * 16, v1 * 16))
            # 两个三角形覆盖一个四边形，逐像素插值深度和 UV；材质保持硬像素。
            for triangle in ((0, 1, 2), (0, 2, 3)):
                a, b, c = [projected[index] for index in triangle]
                determinant = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
                if abs(determinant) < 1e-8:
                    continue
                min_x, max_x = max(0, math.floor(min(a[0], b[0], c[0]))), min(width - 1, math.ceil(max(a[0], b[0], c[0])))
                min_y, max_y = max(0, math.floor(min(a[1], b[1], c[1]))), min(height - 1, math.ceil(max(a[1], b[1], c[1])))
                for py in range(min_y, max_y + 1):
                    for px in range(min_x, max_x + 1):
                        alpha = ((b[1] - c[1]) * (px + 0.5 - c[0]) + (c[0] - b[0]) * (py + 0.5 - c[1])) / determinant
                        beta = ((c[1] - a[1]) * (px + 0.5 - c[0]) + (a[0] - c[0]) * (py + 0.5 - c[1])) / determinant
                        gamma = 1 - alpha - beta
                        if min(alpha, beta, gamma) < -1e-7:
                            continue
                        depth = alpha * a[2] + beta * b[2] + gamma * c[2]
                        offset = py * width + px
                        if depth <= depth_buffer[offset]:
                            continue
                        depth_buffer[offset] = depth
                        uv = [sum(weight * coordinates[index][axis] for weight, index in zip((alpha, beta, gamma), triangle)) for axis in range(2)]
                        color = texture[min(255, int(uv[0])), min(255, int(uv[1]))]
                        lighting = 1.0 if face == "up" else 0.78 if face in ("east", "north") else 0.9
                        pixels[px, py] = tuple(round(channel * lighting) for channel in color)
    return image


def preview_font(size):
    """选取本地中文字体，缺失时退回 Pillow 默认字体。

    Args:
        size: 正的字号，单位像素。

    Returns:
        可直接用于预览标注的字体对象。
    """
    for path in ("C:/Windows/Fonts/msyh.ttc", "C:/Windows/Fonts/simhei.ttf",
                 "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def write_previews(selected, models):
    """生成带 1× 图标、放大图标和真实几何体的外部审查图。

    Args:
        selected: 待展示的菜品序列，不能为空。
        models: 按菜品 ID 索引的模型字典，不能为 None。
    """
    PREVIEW.mkdir(parents=True, exist_ok=True)
    columns = min(4, len(selected))
    rows = math.ceil(len(selected) / columns)
    sheet = Image.new("RGB", (columns * 280, rows * 274 + 58), "#e8e4d6")
    drawing = ImageDraw.Draw(sheet)
    font = preview_font(17)
    small = preview_font(12)
    title = "丰饶 · 三十二味家常菜 | 独立像素图标与摆盘模型" if len(selected) > 1 else "丰饶 · " + selected[0].chinese
    subtitle = "模型软件预览（实际 JSON / UV）；游戏中的光照与视角可能不同" if len(selected) > 1 else "JSON / UV 软件预览，非游戏截图"
    drawing.text((20, 14), title, font=font, fill="#493f36")
    drawing.text((20, 38), subtitle, font=small, fill="#6b6258")
    atlas = make_atlas()
    for index, meal in enumerate(selected):
        x, y = index % columns * 280, index // columns * 274 + 58
        preview = render_model(models[meal.key], atlas)
        sheet.paste(preview, (x + 20, y))
        icon = read_icon(meal.key)
        large = icon.resize((64, 64), Image.Resampling.NEAREST)
        sheet.paste(large, (x + 14, y + 197), large)
        sheet.paste(icon, (x + 89, y + 212), icon)
        drawing.text((x + 114, y + 207), meal.chinese, font=font, fill="#493f36")
        drawing.text((x + 90, y + 235), meal.key, font=small, fill="#6b6258")
        drawing.line((x + 16, y + 265, x + 262, y + 265), fill="#c9c2b2")
    target = PREVIEW / ("overview.png" if len(selected) == len(MEALS) else "sample.png")
    sheet.save(target)
    print(target.relative_to(ROOT))


def write_blockbench(selected, models):
    """导出含内嵌贴图和中文分组的 Blockbench 工程，方便后续手工调模。

    Args:
        selected: 待导出的菜品序列，不能为 None。
        models: 按菜品 ID 索引的模型字典，不能为 None。
    """
    directory = ROOT / "build/homestyle/blockbench"
    directory.mkdir(parents=True, exist_ok=True)
    bitmap = "data:image/png;base64," + base64.b64encode(png_bytes(make_atlas())).decode("ascii")
    for meal in selected:
        elements, groups = [], {"食物与器皿": []}
        model = models[meal.key]
        for index, element in enumerate(model.elements):
            identifier = str(uuid.uuid5(uuid.NAMESPACE_URL, f"harvestkit:{meal.key}:{index}"))
            rotation = element.get("rotation", {})
            elements.append({"type": "cube", "name": "Cuisine UV", "uuid": identifier,
                "from": element["from"], "to": element["to"], "origin": rotation.get("origin", [8, 0, 8]),
                "rotation": [0, rotation.get("angle", 0), 0], "box_uv": False, "autouv": 0,
                "faces": {face: {"uv": value["uv"], "texture": 0} for face, value in element["faces"].items()}})
            groups["食物与器皿"].append(identifier)
        project = {"meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False},
            "name": meal.chinese, "resolution": {"width": 16, "height": 16}, "elements": elements,
            "outliner": [{"name": group, "origin": [8, 0, 8], "children": children,
                          "uuid": str(uuid.uuid5(uuid.NAMESPACE_URL, f"harvestkit:{meal.key}:{group}"))}
                         for group, children in groups.items()],
            "textures": [{"name": "cuisine.png", "id": "0", "source": bitmap, "mode": "bitmap",
                          "internal": True, "saved": True, "namespace": "harvestkit", "folder": "item"}]}
        (directory / f"{meal.key}.bbmodel").write_bytes(json_bytes(project, compact=True))
    print(directory.relative_to(ROOT))


def resource_files(selected):
    """在写盘前构造整批资源，摆盘模型统一引用项目公共 UV 图集。

    Args:
        selected: 待生成的 Meal 序列；空序列不生成任何资源，不能为 None。

    Returns:
        路径到文件内容的字典，以及本批完整模型字典。
    """
    files = {}
    models = {meal.key: build_shared_model(meal) for meal in MEALS}
    for meal in selected:
        key = meal.key
        model = models[key]
        assert all(1 <= dimension <= 16 for dimension in model.bounds()), (key, model.bounds())
        particle_path = ASSETS / f"textures/block/food_particle/{model.particle}.png"
        assert model.particle in CUISINE.COLORS and particle_path.exists(), (key, model.particle)
        # 每面都须落在 256×256 公共图集内，并继续使用共享材质槽 #0。
        assert all(face["texture"] == "#0" and all(0 <= value <= 16 for value in face["uv"])
                   for element in model.elements for face in element["faces"].values()), key
        read_icon(key)
        files[ASSETS / f"models/item/{key}.json"] = json_bytes({"parent": "minecraft:item/generated",
            "textures": {"layer0": f"harvestkit:item/{key}"}})
        # 模型按部件换行，既便于审查，也避免缩进把大量面 UV 膨胀为数万行。
        block = {"parent": "harvestkit:block/dish_display", "textures": {
            "particle": f"harvestkit:block/food_particle/{model.particle}", "0": "harvestkit:item/cuisine"},
            "elements": model.elements}
        block_text = json_bytes(block, compact=True).decode("utf8").replace('"elements":[', '\n"elements":[\n')
        block_text = block_text.replace('},{"from"', '},\n{"from"')
        files[ASSETS / f"models/block/{key}.json"] = block_text.encode("utf8")
        variants = {"facing=" + facing: {"model": f"harvestkit:block/{key}", "y": turn * 90}
                    for turn, facing in enumerate(("north", "east", "south", "west"))}
        files[ASSETS / f"blockstates/{key}.json"] = json_bytes({"variants": variants})
        files[DATA / f"harvestkit/loot_table/blocks/{key}.json"] = json_bytes({"type": "minecraft:block", "pools": [
            {"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
             "entries": [{"type": "minecraft:item", "name": f"harvestkit:{key}"}]}]})
        ingredients = [{"item": item_id(ingredient)} for ingredient in meal.ingredients.split()]
        # 工作台冷拌菜在合成时消耗一只碗，厨锅则由成品的 recipeRemainder 推导盛装容器。
        if meal.cooking_ticks:
            path = f"cooking/{key}"
            recipe = {"type": "farmersdelight:cooking", "recipe_book_tab": "meals", "ingredients": ingredients,
                      "cookingtime": meal.cooking_ticks, "experience": 1.0,
                      "result": {"id": f"harvestkit:{key}", "count": 1}}
        else:
            path = f"crafting/{key}"
            recipe = {"type": "minecraft:crafting_shapeless", "category": "food",
                      "ingredients": ingredients + [{"item": "minecraft:bowl"}],
                      "result": {"id": f"harvestkit:{key}", "count": 1}}
        files[DATA / f"harvestkit/recipe/{path}.json"] = json_bytes(recipe)
        files[DATA / f"harvestkit/advancement/recipes/{path}.json"] = json_bytes(advancement(path, ingredients[0]["item"]))
    # 样品模式只生成指定菜的资源；全量模式才更新共享登记表、语言和兼容标签。
    if len(selected) == len(MEALS):
        files[ROOT / "src/main/java/farmerdelight/core/registry/HomeCookingMenu.java"] = registry_source(models)
        for locale, attribute in (("zh_cn", "chinese"), ("en_us", "english")):
            path = ASSETS / f"lang/{locale}.json"
            translations = json.loads(path.read_text("utf8"))
            translations.update({f"item.harvestkit.{meal.key}": getattr(meal, attribute) for meal in MEALS})
            translations["item.harvestkit.tofu"] = "豆腐" if locale == "zh_cn" else "Tofu"
            files[path] = json_bytes(translations)
        for tag, values in (("meals", [f"harvestkit:{meal.key}" for meal in MEALS]), ("snacks", ["harvestkit:tofu"])):
            path = DATA / f"farmersdelight/tags/item/{tag}.json"
            content = json.loads(path.read_text("utf8"))
            content["values"].extend(value for value in values if value not in content["values"])
            files[path] = json_bytes(content)
        read_icon("tofu")
        files[ASSETS / "models/item/tofu.json"] = json_bytes({"parent": "minecraft:item/generated",
            "textures": {"layer0": "harvestkit:item/tofu"}})
        files[DATA / "harvestkit/recipe/cooking/tofu.json"] = json_bytes({"type": "farmersdelight:cooking",
            "recipe_book_tab": "misc", "ingredients": [{"item": "harvestkit:soybean"},
                {"item": "harvestkit:soybean"}, {"item": "harvestkit:brine"}],
            "cookingtime": 200, "experience": 0.5, "result": {"id": "harvestkit:tofu", "count": 2}})
        files[DATA / "harvestkit/advancement/recipes/cooking/tofu.json"] = json_bytes(
            advancement("cooking/tofu", "harvestkit:soybean"))
    return files, models


def main():
    """按命令行选择生成整批、先验样品，或只读检查资源可重复性。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--only", nargs="+", choices=[meal.key for meal in MEALS], help="只生成指定样品")
    parser.add_argument("--check", action="store_true", help="只读比较生成结果，不写入任何文件")
    parser.add_argument("--models-only", action="store_true", help="仅重建模型和选框，保留全部独立图标与配方")
    parser.add_argument("--previews", action="store_true", help="生成原尺寸图标和立体模型联系表")
    parser.add_argument("--blockbench", action="store_true", help="在 build/homestyle/blockbench 导出可编辑工程")
    args = parser.parse_args()
    # 只读模式必须名副其实，避免与预览或工程导出组合后意外写盘。
    if args.check and (args.previews or args.blockbench):
        parser.error("--check 不能与 --previews 或 --blockbench 一起使用")
    selected = [meal for meal in MEALS if not args.only or meal.key in args.only]
    assert len({meal.key for meal in MEALS}) == len(MEALS) == 32
    files, models = resource_files(selected)
    if args.models_only:
        files = {path: content for path, content in files.items()
                 if any(part in ("blockstates", "blocks") for part in path.parts)
                 or "block" in path.parts and "assets" in path.parts
                 or path.name == "HomeCookingMenu.java"}
    mismatches = []
    for path, content in files.items():
        # 文本统一比较换行，保留 Git 在 Windows 工作副本中自动转换 CRLF 的能力。
        actual = path.read_bytes() if path.exists() else b""
        expected = content
        if path.suffix in (".json", ".java"):
            actual = actual.replace(b"\r\n", b"\n")
        if actual != expected:
            mismatches.append(str(path.relative_to(ROOT)))
            if not args.check:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(content)
    if args.check and mismatches:
        raise SystemExit("生成结果不一致:\n" + "\n".join(mismatches))
    if args.previews:
        write_previews(selected, models)
    if args.blockbench:
        write_blockbench(selected, models)
    print(f"{len(selected)} 道菜，{len(files)} 个资源；" + ("只读一致性检查通过" if args.check else f"更新 {len(mismatches)} 个文件"))


if __name__ == "__main__":
    main()
