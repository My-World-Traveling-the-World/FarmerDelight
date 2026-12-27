"""只生成咖啡和酒桶成品的摆放资源，沿用餐食图集和独立物品图标。"""

import base64
import json

from cuisine import ASSETS, ATLAS, ROOT, Dish, save_particles

# 杯身、腰线、液面、杯面装饰。矮杯留出冰淇淋和奶泡的高度。
CUPS = {
    "coffee_cup": ("china", "jade", "clay", "black"),
    "latte": ("china", "mushroom", "mushroom", "heart"),
    "espresso": ("china", "choco", "clay", "crema"),
    "americano": ("blue", "china", "clay", "black"),
    "pour_over": ("jade", "cedar", "walnut", "crema"),
    "cafe_de_olla": ("cedar", "warped", "choco", "stick"),
    "macchiato": ("cream", "walnut", "choco", "dot"),
    "cappuccino": ("china", "cedar", "cream", "dust"),
    "mocha": ("choco", "cream", "choco", "swirl"),
    "egg_coffee": ("jade", "corn", "butter", "egg"),
    "mint_mocha": ("mint", "choco", "choco", "mint"),
    "honey_latte": ("cream", "honey", "mushroom", "honey"),
    "cinnamon_latte": ("milk", "cedar", "cream", "stick"),
    "turkish_coffee": ("warped", "honey", "clay", "crema"),
    "flat_white": ("china", "blue", "mushroom", "leaf"),
    "pumpkin_spice_latte": ("carrot", "basil", "broth", "dust"),
    "affogato": ("glass", "walnut", "choco", "scoop"),
    "ender_mocha": ("dragon", "warped", "clay", "ender"),
}

# 高杯由下至上分为三层，最后一项是冰块旁的点缀。
GLASSES = {
    "freddo_espresso": ("clay", "choco", "mushroom", "walnut"),
    "shakerato": ("choco", "walnut", "cream", "honey"),
    "dirty_coffee": ("milk", "mushroom", "clay", "choco"),
    "salt_coffee": ("walnut", "choco", "china", "cream"),
    "avocado_coffee": ("basil", "lettuce", "choco", "melon"),
    "glow_berry_iced_coffee": ("choco", "cedar", "honey", "corn"),
}

# 瓶型、酒液、封蜡、酒标图案。按酿造原料选择果串、谷穗、花、叶或宝石。
BOTTLES = {
    "grape_wine": ("tall", "chorus", "berry", "fruit"),
    "rose_grape_wine": ("tall", "peach", "crimson", "flower"),
    "ice_grape_wine": ("tall", "glass", "blue", "gem"),
    "berry_grape_wine": ("tall", "crimson", "blueberry", "fruit"),
    "mead": ("round", "honey", "cedar", "gem"),
    "beer": ("short", "broth", "honey", "grain"),
    "sake": ("flask", "china", "blue", "grain"),
    "millet_wine": ("flask", "broth", "chili", "grain"),
    "chicha": ("round", "corn", "basil", "grain"),
    "cane_rum": ("square", "broth", "olive", "leaf"),
    "hard_cider": ("short", "honey", "tomato", "fruit"),
    "bramble_wine": ("tall", "blueberry", "chorus", "fruit"),
    "strawberry_wine": ("round", "peach", "berry", "fruit"),
    "kiwi_wine": ("round", "lettuce", "basil", "fruit"),
    "pumpkin_ale": ("short", "carrot", "basil", "leaf"),
    "cocoa_stout": ("short", "clay", "mushroom", "grain"),
    "witbier": ("short", "butter", "blue", "grain"),
    "kvass": ("short", "walnut", "cedar", "grain"),
    "tepache": ("round", "corn", "olive", "leaf"),
    "kombucha": ("round", "broth", "jade", "leaf"),
    "ginger_beer": ("short", "corn", "walnut", "leaf"),
    "hibiscus_wine": ("tall", "berry", "chili", "flower"),
    "rosehip_wine": ("tall", "salmon", "berry", "flower"),
    "orchard_wine": ("tall", "carrot", "basil", "fruit"),
    "barley_wine": ("square", "cedar", "walnut", "grain"),
    "reserve_wine": ("tall", "dragon", "crimson", "gem"),
    "koshu": ("flask", "honey", "clay", "gem"),
    "dark_rum": ("square", "clay", "cedar", "gem"),
    "sack_mead": ("square", "honey", "choco", "gem"),
    "apple_brandy": ("round", "cedar", "chili", "fruit"),
    "coffee_liqueur": ("square", "choco", "walnut", "leaf"),
    "herbal_vermouth": ("tall", "basil", "warped", "leaf"),
    "glow_mead": ("round", "corn", "carrot", "gem"),
    "blaze_ale": ("short", "red_oil", "chili", "gem"),
    "tide_wine": ("flask", "warped", "blue", "gem"),
    "void_wine": ("square", "dragon", "ube", "gem"),
}


def cup(m):
    """在碟上做出收底杯身、空心把手和可从上方看见的咖啡表面。

    Args:
        m: 已登记在 CUPS 的餐食模型，不能为 None。
    """
    body, trim, liquid, art = CUPS[m.key]
    # 小份浓缩使用更矮的杯子，其他款式的顶部预留 1.5 个模型单位给配料。
    y = 4.5 if m.key in ("espresso", "macchiato", "turkish_coffee") else 5.5
    m.group = "Saucer"
    m.slab(trim, 0, 0, 0, 8, .25, 8, 1.5)
    m.slab(body, 0, .25, 0, 9, .45, 9, 1.5)
    m.group = "Cup"
    m.slab(trim, 0, .7, 0, 4, .55, 4, .75)
    m.slab(body, 0, 1.25, 0, 5, .75, 5)
    m.slab(trim, 0, 2, 0, 6, .5, 6)
    m.slab(body, 0, 2.5, 0, 6, y - 2.5, 6)
    # 杯把在侧面留空，避免从正面看成实心凸块。
    for base in (2, y - 1):
        m.box(body, 3.75, base, 0, 1.5, .6, 1)
    m.box(body, 4.75, 2, 0, .5, y - 2.4, 1)
    m.group = "Coffee"
    m.slab(liquid, 0, y, 0, 5, .1, 5, .75)
    y += .1
    # 液面上按饮品种类制作拉花、香料或奶盖，黑咖啡保留干净的液面。
    if art == "black":
        return
    if art == "heart":
        for x in (-.85, .85):
            m.box("cream", x, y, .65, 1.3, .1, .8)
        m.box("cream", 0, y, -.15, 2.5, .1, .8)
        m.box("cream", 0, y, -.95, 1, .1, .8)
    elif art == "leaf":
        for z, width in ((-1, 1.5), (0, 2.5), (1, 1.75)):
            m.box("cream", 0, y, z, width, .15, .6)
        m.box("cream", 0, y + .15, 0, .4, .1, 3.5)
    elif art == "stick":
        for x in (1, 1.65):
            m.box("walnut", x, y, .5, .55, 1.3, .55)
        m.box("cedar", -.5, y, 0, .6, .1, 3, 45)
    elif art == "crema":
        m.box("mushroom", 0, y, 1.75, 2.5, .1, .5)
        m.box("cedar", 1.5, y, 1, .5, .1, 1)
    else:
        # 奶泡底座托住上层装饰，冰淇淋加高成球形。
        m.slab("cream", 0, y, 0, 3.5, .4, 3.5, .7)
        y += .4
        if art == "scoop":
            m.slab("milk", 0, y, 0, 3, .7, 3, .5)
            m.box("cream", 0, y + .7, 0, 2, .25, 2)
        elif art == "dust":
            for x, z in ((-1, .5), (0, -.6), (.8, .4)):
                m.box("walnut", x, y, z, .45, .12, .45)
        elif art in ("mint", "ender"):
            leaf = "mint" if art == "mint" else "warped"
            for sign in (-1, 1):
                m.box(leaf, sign * .7, y, 0, 1, .4, 1.6, sign * 45)
        elif art in ("honey", "swirl"):
            sauce = "honey" if art == "honey" else "choco"
            for z in (-.65, .65):
                m.box(sauce, 0, y, z, 2.4, .15, .45, 22.5)
        elif art == "egg":
            m.box("corn", 0, y, 0, 1.5, .45, 1.5)


def glass(m):
    """制作分层高杯，玻璃底、杯口和短反光围住饮料。

    Args:
        m: 已登记在 GLASSES 的餐食模型，不能为 None。
    """
    base, middle, foam, garnish = GLASSES[m.key]
    m.group = "Glass"
    m.slab("glass", 0, 0, 0, 5, .75, 5)
    m.slab(base, 0, .75, 0, 5, 3, 5)
    m.slab(middle, 0, 3.75, 0, 5, 2.5, 5)
    m.slab(foam, 0, 6.25, 0, 5, 1, 5)
    m.slab("glass", 0, 7.25, 0, 5.5, .5, 5.5)
    m.box("glass", 1.25, 2, -2.55, .45, 4, .1)
    m.box("china", 1.25, 6.25, -2.55, .45, .65, .1)
    m.group = "Ice"
    m.slab(foam, 0, 7.75, 0, 4.5, .1, 4.5)
    m.box("glass", -.8, 7.85, -.6, 1.5, .75, 1.5, 22.5, top="china")
    m.box("glass", .6, 7.85, .8, 1.5, .5, 1.5, -22.5)
    m.box(garnish, 1, 7.85, -.8, 1, 1, 1)


def bottle(m):
    """按瓶型拼接瓶身、瓶肩与封口，在朝向玩家的一面绘制浮雕酒标。

    Args:
        m: 已登记在 BOTTLES 的餐食模型，不能为 None。
    """
    style, liquid, seal, mark = BOTTLES[m.key]
    # 宽度、瓶身顶高、瓶颈宽度和削角量，单位均为 1/16 格。
    width, y, neck, cut = {
        "tall": (5, 7, 2, .75), "round": (5.5, 6, 2.5, 1),
        "flask": (5.5, 5.5, 3, 1), "short": (5, 7.5, 2.5, .75),
        "square": (5.5, 7, 2.5, .35),
    }[style]
    m.group = "Body"
    m.slab("glass", 0, 0, 0, width - .5, .6, width - .5, cut)
    m.slab(liquid, 0, .6, 0, width, y - .6, width, cut)
    m.slab(liquid, 0, y, 0, width - 1, .8, width - 1, .5)
    m.slab("glass", 0, y + .8, 0, neck + .5, .6, neck + .5, .5)
    m.box("glass", 0, y + 1.4, 0, neck, 10 - y - 1.4, neck)
    m.group = "Seal"
    m.box("honey", 0, 10, 0, neck + .25, .4, neck + .25)
    m.box(seal, 0, 10.4, 0, neck + .75, .8, neck + .75)
    m.box("cedar", 0, 11.2, 0, neck, .8, neck, top=seal)
    # 反光贴着瓶身的左前侧，标签和图案向北逐层外移以免闪烁。
    front = -width / 2
    m.box("glass", width / 2 - cut / 2, 1.4, front + cut - .05, cut * .6, y - 2, .1)
    # 矮肩瓶的高光贴近瓶肩，避开标签上缘。
    m.box("china", 1.25, y - .65, front - .05, .5, .5, .1)
    m.group = "Label"
    m.box("cream", 0, 1.75, front - .05, 3, 3, .1)
    m.box(seal, 0, 1.75, front - .125, 3, .35, .05)
    # 每个矩形依次给出相对标签中心的横向位置、底高、宽、高。
    marks = {
        "fruit": [(-.55, 3.35, .9, .8), (.55, 3.35, .9, .8), (0, 2.45, .9, .8)],
        "flower": [(0, 2.4, .8, 2), (-.7, 3, .6, .8), (.7, 3, .6, .8)],
        "grain": [(0, 2.3, .35, 2.2), (-.5, 3, .65, .6), (.5, 3.6, .65, .6)],
        "leaf": [(-.6, 2.5, .8, .8), (.3, 3.3, 1, 1)],
        "gem": [(0, 2.35, .7, .5), (0, 2.85, 1.8, 1), (0, 3.85, .7, .5)],
    }
    for x, bottom, w, h in marks[mark]:
        m.box(seal, x, bottom, front - .15, w, h, .1)


def generate():
    """核对两类配方的所有成品，读取现有餐食图集并导出模型。

    Raises:
        ValueError: 造型配置与实际配方不一致或缺少独立图标。
    """
    recipes = ROOT / "src/main/resources/data/harvestkit/recipe"
    bitmap = "data:image/png;base64," + base64.b64encode(ATLAS.read_bytes()).decode()
    # 先核对完整清单，防止新增成品遗漏摆放态。
    for kind, keys in (("coffee_machine", CUPS.keys() | GLASSES.keys()), ("brewing", BOTTLES.keys())):
        results = set()
        for path in recipes.glob("*/*.json"):
            recipe = json.loads(path.read_text("utf8"))
            if recipe["type"] == "harvestkit:" + kind:
                results.add(recipe["result"]["id"].split(":")[1])
        if keys != results:
            raise ValueError(keys ^ results)
    # 咖啡杯取液面，高杯取中层，酒瓶取酒液，避免用杯身、冰块或封蜡的颜色。
    particles = {
        **{key: cup_data[2] for key, cup_data in CUPS.items()},
        **{key: layers[1] for key, layers in GLASSES.items()},
        **{key: bottle_data[1] for key, bottle_data in BOTTLES.items()},
    }
    save_particles(particles.values())
    for build, keys in ((cup, CUPS), (glass, GLASSES), (bottle, BOTTLES)):
        for key in keys:
            # 独立物品图标由美术维护，粒子贴图不能替代图标。
            if not (ASSETS / "textures/item" / (key + ".png")).exists():
                raise ValueError(key)
            model = Dish(key)
            build(model)
            model.export(bitmap, particles[key])


if __name__ == "__main__":
    generate()
