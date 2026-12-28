"""Build Harvest Kit Java 1.21.1 placed dishes + portable Blockbench projects (Pillow)."""

import base64
import json
import math
import re
import uuid
from pathlib import Path

from PIL import Image, ImageColor

BACKUP = Path(__file__).resolve().parent
ROOT = BACKUP.parent
ASSETS = ROOT / "src/main/resources/assets/harvestkit"
ATLAS = ASSETS / "textures/item/cuisine.png"
LANG = json.loads((ASSETS / "lang/zh_cn.json").read_text("utf8"))
FACE = ("north", "east", "south", "west", "up", "down")

# Each row of the palette goes from occlusion to highlight. Each material has
# two adjacent 16px swatches: top/cut surface and vertical grain/crust.
PALETTE = """
walnut 462835 693a35 8c523d af7450 d79d65
cedar 784034 9d5838 c47d47 e4a55e f7cf88
clay 392836 57323c 794244 a65e4b d89165
jade 365259 527578 7ea49c b1cfc0 e4f1d6
china 807b89 b4aaa9 e4ddd0 f7f3df fffff7
blue 31455f 456280 6287a1 9abfc9 ddf2ec
glass 3f647e 6394af 8fc5d7 c5edec f4ffff
bread 783729 af5127 e18a3a f8bb59 ffe79b
crumb b56839 d68e47 efb966 ffda8d fff3c2
toast 763128 aa5027 d97b34 f5ae4c ffda84
bun af7453 d59c72 f2c896 ffe3b6 fff4d6
rice a98071 d9b794 f4dfbc fff4d9 fffef1
fried 9d4020 c36121 ef9427 ffc750 ffe992
yolk be4418 e67014 ff9e0b ffd033 fff899
cheese b7521b da7917 f5a723 ffd55c fff4ac
butter d6842d eead47 ffda77 fff0ad fffbd9
cream b08977 d7b198 f6dac0 fff2df fffff8
milk a37783 d3a5a2 fad6c3 fff2df fffff9
lettuce 21513c 40803e 80b939 bbdf51 f0fa95
basil 163e38 1f6445 429747 85c545 cdee78
leek 326647 639f46 9ad24f d5ef86 f6ffcc
olive 48532e 6d7f30 a6b437 e2db63 fff1ac
pickle 24533f 3c8242 75b342 b6db57 eff694
kelp 162833 1f4745 34654f 609548 a2c962
nori 1e2331 273542 355052 487266 83a281
beef 51202b 812e29 b4482a df743a ffac62
pork 712435 a3362c d95b32 f58949 ffc381
sausage 66202c 99312a cf4b29 ef713d ffae68
roast 742a21 ab4221 d76c25 f59d38 ffd26b
chicken 934223 c3652b e8923f ffc368 ffe7a5
ham 963548 c85159 e87870 ffa58d ffd6b0
salmon a83f48 dc5341 f47b54 ffa877 ffe3ad
cod b86b51 de936b f8c28f ffe2b8 fff8e3
tomato 862037 b92729 ed4027 ff6736 ffab6a
chili 771732 aa1925 d82919 f74a1b ff9037
carrot b83c21 e05a17 ff8219 ffb338 ffe581
melon 609056 91b865 bcdc8b e7f6b2 fffbdc
berry 771536 a91e3d e13548 ff6460 ffafa0
blueberry 352151 483075 6259b2 8983dc cac9ff
peach 9d3858 c5526d e97d91 ffaeb0 ffdad0
mint 23685c 31967b 5dc398 a1edb6 e6ffd7
ube 592c5f 80428e af68bc de9ae2 ffd3f4
chorus 451c44 742856 a94077 dd66a4 f9acce
choco 391d27 622f30 8d4537 b26b48 e3a369
bean 45152c 6c1f32 903030 b44c39 de8151
broth a84b28 c7732b e59a42 f9c362 ffe695
stock 79352c a64925 cd6928 ef9638 ffcc68
red_oil 8d1a28 b62919 dc4419 ff7426 ffbc51
curry 8e331c b94e1b d97517 f8a520 ffd15b
stew 622731 893329 a94c27 d5752e ffb854
corn b95917 d98419 f6ae1d ffd344 fff184
pasta ba6b27 da9037 f9b948 ffda73 fff2a3
pesto 56611f 7f8c23 a2af2f c3d258 f1ee93
edamame 225444 388144 5fa448 91ca5c d4ee8b
mushroom 694031 905339 b5794d d9a376 f1c793
crimson 651c40 982040 ca3643 f05943 ff9b57
warped 164451 166263 248d80 4bb498 9be6ab
dragon 372039 652744 913747 c55b4d f79969
honey a64c0c cc7211 e8920f ffbf19 ffe763
ash 383046 59506b 82768c b1a8a4 e1d3bf
"""
COLORS = {
    key: [ImageColor.getrgb("#" + v) for v in row]
    for key, *row in (line.split() for line in PALETTE.strip().splitlines())
}
# 每个数字索引材质的明暗色阶，每行对应色块的一行像素。
GRAIN = {
    "glaze": [
        "2233333222222222",
        "2333222222222222",
        "3322222222222222",
        "3222222222222222",
        "2222222222222222",
        "2222222222222222",
        "2222222222222222",
        "2222222222222222",
    ],
    "liquid": [
        "2222222222222222",
        "2222333222222222",
        "2233422222222332",
        "2332222222222222",
        "2322222222221222",
        "2222222222222222",
        "2222222223322222",
        "2222222232222222",
    ],
    "leaf": [
        "2122322223321122",
        "2223222333211223",
        "2233223442112232",
        "2332233322223322",
        "3322332212333221",
        "2223321123322211",
        "1233211222221122",
        "2332122233211223",
    ],
    "roast": [
        "2222233322222211",
        "2333332222111122",
        "3344222111222223",
        "3322211222223333",
        "2222222333333222",
        "1122233443222221",
        "2233333222221112",
        "3322222211122223",
    ],
    "crust": [
        "1222222233332221",
        "2223333333333222",
        "2233443332233322",
        "2333333222233332",
        "2333222223333322",
        "2222221233333221",
        "1222333333222211",
        "1122222222221112",
    ],
    "crisp": [
        "2223321223332232",
        "2334422233221233",
        "3322223332233322",
        "2212234322334432",
        "3332222223322221",
        "3422233212223322",
        "2223344322333223",
        "1233222223442223",
    ],
    "fruit": [
        "2222233322222222",
        "2223333333222222",
        "2234433332222222",
        "2334333222222212",
        "2333322222222112",
        "2322222223322222",
        "2222222234322222",
        "2222222233222221",
    ],
    "sea": [
        "2223322222222221",
        "2233222222211112",
        "2322221111222222",
        "2221112222222222",
        "2222222222332222",
        "2222222233322221",
        "2222222222211112",
        "2111222222222222",
    ],
    "salmon": [
        "4332222221244332",
        "3222222112433222",
        "2222211224322222",
        "2221122443222221",
        "2112244332222112",
        "1224433222211224",
        "2443322222122443",
        "4332222221244332",
    ],
    "wood": [
        "0033332111222233",
        "1122233333333222",
        "2333332221112333",
        "3333322222233332",
        "2211122333333322",
        "3333333332222223",
        "2211122222333333",
        "2333333332233222",
    ],
    "rice": [
        "4233342332233343",
        "3322333344332433",
        "2334432233332322",
        "4333323342233443",
        "3342233333433332",
        "2333344323322433",
        "3422333324333332",
        "3333442333332234",
    ],
    "liquid": [
        "2222333222222222",
        "2232222222223322",
        "2322222221222222",
        "2222222212222222",
        "2222212222222232",
        "2222222222332222",
        "2223322222222222",
        "2222222222222122",
    ],
    "noodle": [
        "2343321234333321",
        "3211232321122323",
        "2233232323332323",
        "3232232123212323",
        "3232323323232321",
        "1243211233232333",
        "3321233322232112",
        "2233312233332333",
    ],
    "leaf": [
        "1122233211223321",
        "1222332112233211",
        "2223321122332112",
        "2233211223321122",
        "2332112233211222",
        "3321122332112223",
        "3211223321122233",
        "2112233211222332",
    ],
    "flesh": [
        "2333321223321233",
        "2333212233212333",
        "2334122334212332",
        "3341222342122332",
        "3341223421223322",
        "3412233421233321",
        "4122334212333212",
        "1223342123333122",
    ],
    "crumb": [
        "2223322223222221",
        "2232223222212222",
        "2322212222332212",
        "3322222223222222",
        "2223322122223322",
        "2222222221233221",
        "2212223222222212",
        "2222332222212222",
    ],
    "corn": [
        "3432343232323432",
        "3322332233323332",
        "2111211121112111",
        "2323432332343233",
        "2323332332333233",
        "1112112112112111",
        "3432333234323232",
        "3322332233323332",
    ],
}


def swatch(key, side):
    """按材质纹理和明暗色阶绘制一个色块。

    Args:
        key: 调色板内的材质名，不能为 None。
        side: 0 选顶面，1 选侧面，不能为 None。

    Returns:
        16×16 像素的 RGB 图像。
    """
    # 窄面只取中央几列，鱼脂、叶脉和油光要在中央也能读出。
    style = "crumb"
    if key in ("cedar", "walnut"):
        style = "wood"
    elif key in ("jade", "china", "blue", "clay", "glass"):
        style = "glaze"
    elif key == "rice":
        style = "rice"
    elif key in ("bread", "bun", "toast", "choco"):
        style = "crust"
    elif key == "fried":
        style = "crisp"
    elif key in ("broth", "stock", "red_oil", "curry", "stew", "honey", "milk"):
        style = "liquid"
    elif key in ("pasta", "pesto"):
        style = "noodle"
    elif key in ("lettuce", "basil", "leek", "pickle", "edamame"):
        style = "leaf"
    elif key in ("kelp", "nori"):
        style = "sea"
    elif key in ("ham", "pork", "cod"):
        style = "flesh"
    elif key in ("roast", "chicken", "sausage", "beef", "dragon"):
        style = "roast"
    elif key in ("salmon", "corn"):
        style = key
    elif key in ("berry", "blueberry", "tomato", "chili", "peach", "yolk", "carrot"):
        style = "fruit"
    pixels = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            # 上下半幅错开纹理，鱼肉保留连续斜纹。
            shift = 0 if y < 8 else (2 if style == "salmon" else 5)
            v = int(GRAIN[style][y % 8][(x + shift) % 16])
            if side:
                # 薄片仅采样底部两行，保留一行本色，最深阴影只落在局部。
                if y < 2:
                    v += 1
                elif y == 15 or (y >= 12 and x > 11):
                    v -= 1
                if style == "wood" and y >= 12:
                    # 木盘侧边压低横纹反差，避免层叠的盘沿抢过主菜。
                    v = 1 + int(y < 15 and (x < 10 or v >= 3))
                if key == "glass" and x in (2, 3, 12):
                    v += 2
            elif style == "glaze":
                # 盘心留白，釉色只在边角转折。
                v = 2 + int(x + y < 8) - int(x + y > 26)
            elif style not in ("liquid", "wood"):
                # 小块切面也能取到左上亮部，避免沿四周描边。
                if x + y < 9 and v == 2:
                    v += 1
                elif x + y >= 23:
                    v -= 1
            pixels.putpixel((x, y), COLORS[key][min(4, max(0, v))])
    return pixels


def atlas():
    """按调色板顺序成对排布顶面和侧面，写入共享图集。

    Returns:
        供 Blockbench 工程内嵌的 PNG 数据 URI。
    """
    img = Image.new("RGB", (256, 256))
    # 保留图集原有的填充和 UV 索引，破坏粒子另用单一食材的顶面纹理。
    foods = (
        "berry", "mint", "honey", "ube",
        "corn", "tomato", "lettuce", "salmon", "blueberry", "cream", "peach", "basil",
        "chili", "melon", "bread", "chorus", "rice", "edamame", "carrot", "ham",
        "mint", "yolk", "crimson", "leek", "choco", "peach", "pasta", "pickle",
        "ube", "chicken", "pesto", "berry", "butter", "blueberry", "cheese", "warped",
        "roast", "milk", "olive", "sausage", "bun",
    )
    materials = list(COLORS)
    # 每组顶面和侧面共占 32×16 像素，从最后一组已用材质之后开始补齐。
    capacity = (img.width // 32) * (img.height // 16)
    materials.extend(foods[i % len(foods)] for i in range(capacity - len(materials)))
    for i, key in enumerate(materials):
        for side in (0, 1):
            img.paste(swatch(key, side), (i % 8 * 32 + 16 * side, i // 8 * 16))
    img.save(ATLAS)
    return "data:image/png;base64," + base64.b64encode(ATLAS.read_bytes()).decode()


def save_particles(materials):
    """用与图集相同的顶面色块生成不透明的 16×16 粒子，避免跨食材采样。

    Args:
        materials: 本批模型使用的材质名序列，名称须在 COLORS 中，不能为 None。
    """
    directory = ASSETS / "textures/block/food_particle"
    directory.mkdir(parents=True, exist_ok=True)
    # 同批食物共享相同材质，每种只导出一次。
    for material in sorted(set(materials)):
        swatch(material, 0).save(directory / (material + ".png"))


def uv(key, side, w, h):
    """按模型面尺寸从对应色块居中或贴底裁取纹理。

    Args:
        key: 调色板内的材质名，不能为 None。
        side: 0 选顶面，1 选侧面，不能为 None。
        w: 宽度，须为正，不能为 None。
        h: 高度，须为正，不能为 None。

    Returns:
        依次为左、上、右、下边界的 UV 坐标。
    """
    i = list(COLORS).index(key)
    x, y = (i % 8) * 2 + int(side), i // 8
    # Crop instead of squeezing the whole grain onto a small garnish.
    u = min(16, max(2, round(w * 1.5))) / 16
    v = min(16, max(2, round(h * 1.5))) / 16
    return [
        x + 0.5 - u / 2,
        y + 1 - v if side else y + 0.5 - v / 2,
        x + 0.5 + u / 2,
        y + 1 if side else y + 0.5 + v / 2,
    ]


class Dish:
    """收集单道菜的分组几何体。除角度和 UV 外，模型坐标与长度均以 1/16 格为单位。"""

    def __init__(self, key):
        """为一份可摆放食物建立独立的部件列表。

        Args:
            key: 与物品注册路径相同的菜品 ID，不能为 None。
        """
        self.key = key
        self.elements = []
        self.group = "Food"

    def box(self, material, x, y, z, width, height, depth, angle=0, top=None, pivot=None):
        """添加长方体，按各面的实际尺寸选取纹理。

        Args:
            material: 主体材质名，须在调色板中，不能为 None。
            x: 相对桌面中心的横向偏移，不能为 None。
            y: 相对桌面的基准高度，不能为 None。
            z: 相对桌面中心的纵向偏移，不能为 None。
            width: 宽度，须为正，不能为 None。
            height: 高度，须为正，不能为 None。
            depth: 深度，须为正，不能为 None。
            angle: 绕竖轴旋转的角度，单位为度，不能为 None。
            top: 顶面材质，None 表示沿用主体材质。
            pivot: 水平旋转中心坐标对，None 表示使用部件中心。
        """
        # Coordinates relative to table center, y is height above the foot.
        l, b, r = x - width / 2, y, z - depth / 2
        e = {"from": [l, b, r], "to": [l + width, b + height, r + depth]}
        if angle:
            a, c = pivot or (x, z)
            e["rotation"] = {"origin": [a, y, c], "axis": "y", "angle": angle}
        faces = {}
        for face in FACE:
            vertical = face not in ("up", "down")
            mat = (top or material) if face == "up" else material
            w = depth if face in ("west", "east") else width
            faces[face] = {"uv": uv(mat, vertical, w, height if vertical else depth), "texture": "#0"}
        e["faces"] = faces
        self.elements.append((self.group, material, e))

    def slab(self, mat, x, y, z, w, h, d, cut=1, angle=0, top=None):
        """用共用旋转中心的三块几何体拼出削角薄片。

        Args:
            mat: 主体材质名，须在调色板中，不能为 None。
            x: 相对桌面中心的横向偏移，不能为 None。
            y: 相对桌面的基准高度，不能为 None。
            z: 相对桌面中心的纵向偏移，不能为 None。
            w: 宽度，须为正，不能为 None。
            h: 高度，须为正，不能为 None。
            d: 深度，须为正，不能为 None。
            cut: 非负的削角长度，须保留正宽度的主体，不能为 None。
            angle: 绕竖轴旋转的角度，单位为度，不能为 None。
            top: 顶面材质，None 表示沿用主体材质。
        """
        # Stepped corners; all three parts share a pivot.
        for shift, width, depth in (
            (0, w, d - 2 * cut),
            ((cut - d) / 2, w - 2 * cut, cut),
            ((d - cut) / 2, w - 2 * cut, cut),
        ):
            self.box(mat, x, y, z + shift, width, h, depth, angle, top, (x, z))

    def ring(self, mat, x, y, z, w, h, d, t, cut=0):
        """用四条边围出中空的器皿边框。

        Args:
            mat: 主体材质名，须在调色板中，不能为 None。
            x: 相对桌面中心的横向偏移，不能为 None。
            y: 相对桌面的基准高度，不能为 None。
            z: 相对桌面中心的纵向偏移，不能为 None。
            w: 宽度，须为正，不能为 None。
            h: 高度，须为正，不能为 None。
            d: 深度，须为正，不能为 None。
            t: 边框厚度，须为正且小于半个深度，不能为 None。
            cut: 非负的削角长度，须保留正宽度的主体，不能为 None。
        """
        for sign in (-1, 1):
            self.box(mat, x, y, z + sign * (d - t) / 2, w - 2 * cut, h, t)
            self.box(mat, x + sign * (w - t) / 2, y, z, t, h, d - 2 * t)

    def bowl(self, liquid, mat="walnut", rim="cedar", tall=False):
        """绘制碗身与液面，并将后续部件归入配料组。

        Args:
            liquid: 液面材质名，须在调色板中，不能为 None。
            mat: 主体材质名，须在调色板中，不能为 None。
            rim: 边沿材质名，须在调色板中，不能为 None。
            tall: 是否加高碗身，不能为 None。

        Returns:
            摆放配料的液面高度，单位为 1/16 格。
        """
        self.group = "Bowl"
        self.box(mat, 0, 0, 0, 6, 1, 6)
        self.slab(mat, 0, 1, 0, 9, 1.5, 9)
        self.slab(mat, 0, 2.5, 0, 11, 2 if tall else 1.5, 11)
        y = 4.5 if tall else 4
        self.slab(rim, 0, y, 0, 13, 0.75, 13, 1.5)
        self.ring(rim, 0, y + 0.75, 0, 13, 0.5, 13, 1.5, 1.5)
        self.group = "Surface"
        self.box(liquid, 0, y + 0.75, 0, 10, 0.25, 10)
        self.group = "Toppings"
        return y + 1

    def plate(self, mat="china", rim="jade"):
        """铺设盘底和盘沿。

        Args:
            mat: 主体材质名，须在调色板中，不能为 None。
            rim: 边沿材质名，须在调色板中，不能为 None。

        Returns:
            食物摆放高度，单位为 1/16 格。
        """
        self.group = "Plate"
        self.slab(mat, 0, 0, 0, 10, 0.5, 10)
        self.slab(mat, 0, 0.5, 0, 14, 0.75, 14, 1.5)
        self.ring(rim, 0, 1.25, 0, 14, 0.375, 14, 1.5, 1.5)
        self.group = "Food"
        return 1.25

    def scatter(self, y, rows):
        """按配料表逐件摆放，让底部略微沉入汤汁。

        Args:
            y: 相对桌面的基准高度，不能为 None。
            rows: 配料序列，每项依次为材质、横纵偏移、宽、深、高和旋转角度，不能为 None。
        """
        for i, (mat, x, z, w, d, h, angle) in enumerate(rows):
            # Sink each overlapping garnish into the sauce at a different level.
            inset = 0.012 * (i + 1)
            self.box(mat, x, y - inset, z, w, h + inset, d, angle)

    def export(self, bitmap, particle):
        """将坐标原地平移到方块中心并导出模型，同一实例只导出一次。

        Args:
            bitmap: 内嵌到工程中的 PNG 图集数据 URI，不能为 None。
            particle: 本批已导出的粒子材质名，须在 COLORS 中，不能为 None。
        """
        name = LANG["item.harvestkit." + self.key]
        elems, bb, groups = [], [], {}

        def uid(part):
            return str(uuid.uuid5(uuid.NAMESPACE_URL, "harvestkit:" + self.key + ":" + str(part)))

        # 方块原点在角落，横纵各移 8 个模型单位，旋转中心也要同步平移。
        for index, (group, mat, e) in enumerate(self.elements):
            for point in [e["from"], e["to"]] + ([e["rotation"]["origin"]] if "rotation" in e else []):
                point[:] = [round(v + offset, 5) for v, offset in zip(point, (8, 0, 8))]
            elems.append(e)
            rot = e.get("rotation", {})
            bb.append(
                {
                    "type": "cube",
                    "name": mat,
                    "uuid": uid(index),
                    "from": e["from"],
                    "to": e["to"],
                    "origin": rot.get("origin", [8, 8, 8]),
                    "rotation": [0, rot.get("angle", 0), 0],
                    "box_uv": False,
                    "autouv": 0,
                    "faces": {k: {"uv": v["uv"], "texture": 0} for k, v in e["faces"].items()},
                }
            )
            groups.setdefault(group, []).append(uid(index))
        model = {
            "parent": "harvestkit:block/dish_display",
            "textures": {"particle": "harvestkit:block/food_particle/" + particle, "0": "harvestkit:item/cuisine"},
            "elements": elems,
        }
        project = {
            "meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False},
            "name": name,
            "resolution": {"width": 16, "height": 16},
            "elements": bb,
            "outliner": [
                {"name": k, "origin": [8, 8, 8], "uuid": uid(k), "children": v} for k, v in groups.items()
            ],
            "textures": [
                {
                    "name": "cuisine.png",
                    "id": "0",
                    "uuid": uid("texture"),
                    "namespace": "harvestkit",
                    "folder": "item",
                    "source": bitmap,
                    "mode": "bitmap",
                    "internal": True,
                    "saved": True,
                }
            ],
        }
        file = self.key + ".json"
        path = ASSETS / "models/block" / file
        text = (
            json.dumps(model, separators=(",", ":"))
            .replace('"elements":[', '\n"elements":[\n')
            .replace('},{"from"', '},\n{"from"')
        )
        path.write_text(text + "\n", encoding="utf8")
        # 物品栏和手持使用独立图标，摆放后的立体模型由方块状态引用。
        item = {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "harvestkit:item/" + self.key},
        }
        item_path = ASSETS / "models/item" / file
        # 已有图标引用正确时保留原文件，避免重建摆放模型改动手持资源。
        if not item_path.exists() or json.loads(item_path.read_text("utf8")) != item:
            item_path.write_text(json.dumps(item, indent=2) + "\n", encoding="utf8")
        variants = {}
        for turn, facing in enumerate(("north", "east", "south", "west")):
            variants["facing=" + facing] = {"model": "harvestkit:block/" + self.key, "y": turn * 90}
        loot = {
            "type": "minecraft:block",
            "pools": [
                {
                    "rolls": 1,
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                    "entries": [{"type": "minecraft:item", "name": "harvestkit:" + self.key}],
                }
            ],
        }
        (ASSETS / "blockstates" / file).write_text(
            json.dumps({"variants": variants}, indent=2) + "\n", encoding="utf8"
        )
        loot_dir = ROOT / "src/main/resources/data/harvestkit/loot_table/blocks"
        (loot_dir / file).write_text(json.dumps(loot, indent=2) + "\n", encoding="utf8")
        # Never overwrite work saved by hand in Blockbench.
        backup = BACKUP / (self.key + ".bbmodel")
        if backup.exists() and "display" in json.loads(backup.read_text("utf8")):
            backup = BACKUP / (self.key + "_block.bbmodel")
        if not backup.exists():
            backup.write_text(json.dumps(project, ensure_ascii=False, separators=(",", ":")), encoding="utf8")


def lotus(m):
    """为当前模型添加莲藕排骨汤的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("broth")
    for x, z in [(-2.5, -1.7), (1.5, 2.4)]:
        m.slab("cod", x, y, z, 4, 0.7, 4, 0.8, top="bun")
        for dx, dz in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            m.box("mushroom", x + dx, y + 0.7, z + dz, 0.65, 0.08, 0.65)
    m.scatter(
        y,
        [
            ("pork", 2, -2, 3, 2, 1.35, 22.5),
            ("ham", -2.6, 2, 2.5, 2, 1, -22.5),
            ("leek", 0, -3.8, 1.8, 0.75, 0.4, 22.5),
            ("basil", 3.6, 0, 1, 1.6, 0.35, 45),
            ("leek", 0, -0.6, 1, 1, 0.4, 0),
        ],
    )
    m.box("bun", 2, y + 1.35, -2, 1.25, 0.2, 1)


def sandwich(m):
    """为当前模型添加三明治的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    m.group = "Lower toast"
    m.slab("bread", 0, 0, 0, 11, 1.75, 10, 1, top="crumb")
    m.group = "Filling"
    m.slab("lettuce", 0, 1.75, 0, 11.6, 0.8, 10.8, 1.25, 22.5)
    if m.key == "pickle_sandwich":
        for x in (-2.6, 2.6):
            m.slab("pork", x, 2.55, 0, 5, 1, 9, 1, top="ham")
        for i, x in enumerate([-3.75, 0, 3.75]):
            m.slab("pickle", x, 3.55, i % 2 - 0.5, 3.5, 1.35, 10.5, 0.6, top="melon")
        m.box("lettuce", 0, 4.9, 0, 9.5, 0.45, 9.8)
        y = 5.35
    else:
        m.slab("ham", 0, 2.55, 0, 11, 2.25, 10, 0.65)
        m.slab("lettuce", 0, 4.8, 0, 10.7, 0.75, 10.5, 0.5, -22.5)
        y = 5.55
    m.group = "Top toast"
    m.slab("bread", 0, y, 0, 11, 1.5, 10, 1, top="toast")
    m.slab("toast", 0, y + 1.5, 0, 9, 0.5, 8, 1, top="crumb")
    for x, z in ((-3, -2), (-1, 1), (2, -1), (3, 2)):
        m.box("bun", x, y + 2, z, 1.2, 0.12, 0.5, 22.5)


# Broths are kept visible. Each tuple describes one ingredient on the surface:
# material, offset X/Z, width/depth, height above the broth, turn in degrees.
SOUPS = {
    "sauerkraut_fish": (
        "broth",
        [
            ("cod", -2.5, -2, 4, 2, 1.1, -22.5),
            ("cod", 1, 0, 4.5, 2, 1, 22.5),
            ("olive", 2.7, -2.8, 3, 1.5, 0.6, 45),
            ("lettuce", -2.7, 1.5, 3.5, 1.5, 0.85, -45),
            ("olive", 0, 3.2, 4.5, 1, 0.5, 0),
            ("chili", -1, -0.5, 2.6, 0.7, 0.8, 45),
            ("chili", 3.5, 2, 1, 1.5, 0.55, 0),
        ],
    ),
    "garden_congee": (
        "rice",
        [
            ("basil", -2.5, 1, 2, 3, 0.55, -22.5),
            ("edamame", 1, -2.2, 3.5, 2, 0.7, 22.5),
            ("leek", 2, 2, 2, 1.5, 0.6, -45),
            ("bean", -2.5, -2.3, 1.3, 1, 0.4, 0),
            ("bean", 0, 0, 1.3, 1, 0.45, 0),
            ("leek", -0.6, 3.6, 1.4, 0.75, 0.4, 0),
        ],
    ),
    "red_bean_soup": (
        "bean",
        [
            ("rice", -1.5, 0, 3, 2.5, 0.65, 22.5),
            ("rice", 1, 1.4, 2, 2, 0.5, 0),
            ("berry", 2, -2.2, 1.8, 1.3, 0.6, 22.5),
            ("choco", -2, -2.9, 1.75, 1.3, 0.4, -22.5),
            ("choco", -3, 2.5, 1.5, 1, 0.6, 22.5),
            ("berry", 3.5, 1.5, 1, 1.6, 0.5, 0),
        ],
    ),
    "winter_melon_soup": (
        "broth",
        [
            ("melon", -2, -1.5, 4, 2.8, 1.4, 22.5),
            ("melon", 2.7, 1, 3, 3, 1.2, -22.5),
            ("melon", -2, 2.3, 3, 2, 0.8, 0),
            ("ham", 2, -2.7, 3.2, 1.3, 0.85, 22.5),
            ("ham", 0, 0.8, 1, 2, 0.55, 0),
            ("leek", 1, 3.7, 1.5, 0.8, 0.4, 0),
        ],
    ),
    "root_stew": (
        "stock",
        [
            ("carrot", -2.5, -2, 2.8, 2, 1.1, -22.5),
            ("mushroom", 1.5, -2, 3, 2.2, 1.5, 22.5),
            ("bun", -2, 1.5, 2.3, 3, 1.3, -22.5),
            ("carrot", 2.7, 1.6, 2, 2, 1, 45),
            ("leek", 0, 0, 2, 1, 0.6, 0),
            ("mushroom", 0.3, 3.4, 2, 1.3, 0.65, 0),
        ],
    ),
    "egg_custard": (
        "butter",
        [
            ("basil", 0, 0, 3, 0.8, 0.35, 45),
            ("leek", 1.7, 0.5, 1, 1.6, 0.45, -22.5),
            ("leek", -1, -1.5, 1.7, 0.7, 0.5, 22.5),
            ("stew", -3, 0.5, 1.5, 1.3, 0.1, 0),
            ("stew", 1, 2.2, 2, 1, 0.1, 0),
        ],
    ),
    "ginger_pudding": (
        "milk",
        [
            ("butter", -1.4, 0, 4, 0.9, 0.45, -45),
            ("broth", 1, -1, 0.8, 3, 0.6, 22.5),
            ("butter", 1, 1, 3, 0.75, 0.35, 22.5),
            ("cream", -3, 2.4, 1.8, 0.65, 0.25, 0),
        ],
    ),
    "lamb_stew": (
        "cream",
        [
            ("beef", -2, -2, 3, 3, 1.6, 0),
            ("pork", 2.5, 1, 3, 2, 1.2, 22.5),
            ("chicken", 0, 3, 2, 2, 1, 0),
            ("butter", 2.5, -2.5, 2.7, 2, 1.3, -22.5),
            ("leek", -2.8, 1.4, 3, 1.5, 0.7, 45),
            ("basil", 0.5, 0, 1, 1, 0.6, 0),
        ],
    ),
    "butter_chicken": (
        "red_oil",
        [
            ("chicken", -2.3, -2.5, 3, 2.5, 1.6, 22.5),
            ("roast", 1.8, -2, 3.1, 2.8, 1.9, 0),
            ("chicken", -2.5, 1, 2.3, 2.8, 1, 0),
            ("chicken", 1.5, 2.3, 3.7, 2.4, 1.4, 22.5),
            ("cream", -0.3, 0.25, 3.1, 1, 0.25, 0),
            ("cream", 3.8, 0, 0.8, 2.4, 0.3, 0),
        ],
    ),
    "salmon_chowder": (
        "cream",
        [
            ("salmon", -2, -2, 3.8, 2.5, 1.4, -22.5),
            ("salmon", 2, 1.2, 3.3, 2.2, 1.3, 22.5),
            ("butter", -2.6, 1.8, 2, 2, 0.9, 0),
            ("butter", 2.4, -2.6, 2, 1.8, 0.85, 0),
            ("basil", 0.1, 0, 1.6, 1.2, 0.6, 22.5),
            ("basil", -0.5, 3, 1, 1, 0.5, 0),
        ],
    ),
    "guardian_soup": (
        "stock",
        [
            ("warped", -2, 0, 2.8, 5, 1.75, -22.5),
            ("warped", 2.2, 1.7, 2, 3, 1, 22.5),
            ("butter", 2, -2.3, 3, 2, 0.75, 0),
            ("kelp", -2.5, 3.7, 3, 1, 0.5, 0),
            ("kelp", -0.5, -3.5, 2.3, 1, 0.6, 0),
        ],
    ),
    "hoglin_stew": (
        "stew",
        [
            ("pork", -2.1, -1.8, 3.6, 3, 2.1, -22.5),
            ("ham", 2.5, 1.4, 3, 2.8, 1.65, 0),
            ("chicken", -2.5, 2.2, 2.5, 2.5, 1.2, 22.5),
            ("butter", 2.4, -2.5, 2, 2, 1.15, 0),
            ("bun", 0, 1, 1, 3, 0.5, 0),
        ],
    ),
    "strider_soup": (
        "red_oil",
        [
            ("crimson", 0, -2, 6, 2, 1.3, -22.5),
            ("crimson", 0.5, 1.5, 5, 2.4, 1.65, 22.5),
            ("chili", -3.5, 1.4, 1.5, 2, 1, 0),
            ("bun", -2, 3.3, 1.4, 1.1, 0.5, 0),
            ("bun", 3.5, -1.4, 1.2, 1.8, 0.4, 0),
        ],
    ),
    "shulker_soup": (
        "ube",
        [
            ("chorus", -2, -2, 3, 3, 1.8, 0),
            ("chorus", 2, 2, 3.4, 3.4, 1.45, 0),
            ("milk", 2.4, -2.5, 2, 2, 1, 0),
            ("milk", -2.3, 2, 2, 2, 1, 0),
            ("dragon", 0, 0, 1, 1, 0.5, 0),
        ],
    ),
    "creamed_corn": (
        "butter",
        [
            ("corn", -2, -1, 3.7, 2, 0.65, 22.5),
            ("corn", 1.5, 1.6, 3.2, 2.5, 0.55, 0),
            ("cream", 2.4, -1.8, 2.8, 2, 0.65, 0),
            ("corn", -2.6, 2.2, 1.8, 1.7, 0.5, 0),
        ],
    ),
    "corn_chowder": (
        "cream",
        [
            ("corn", -1, 1.5, 5, 3, 1.1, 22.5),
            ("corn", 2, -2.3, 3, 2, 0.65, 0),
            ("ham", -2.7, -2.2, 2.7, 1.2, 0.9, -22.5),
            ("ham", 3.5, 1, 1.2, 2, 0.8, 0),
            ("butter", -3.8, 0, 1.5, 2, 0.6, 0),
        ],
    ),
    "millet_porridge": (
        "corn",
        [
            ("cream", -2, -1.5, 3, 1.5, 0.3, 22.5),
            ("butter", 1.5, -1, 2, 1.5, 0.6, 0),
            ("cream", 0, 1.7, 3, 1, 0.45, -22.5),
            ("rice", 2, 2.5, 1, 1, 0.3, 0),
        ],
    ),
    "clam_chowder": (
        "milk",
        [
            ("cod", -1.5, -2, 4, 2, 1.5, -22.5),
            ("cod", 2, 1.5, 3.5, 2, 1.1, 22.5),
            ("kelp", -2.2, 1.8, 1, 4, 0.6, 45),
            ("kelp", 1, -0.5, 1.3, 1, 0.7, 0),
            ("chicken", 2.6, -2.3, 2, 2, 0.9, 0),
            ("butter", -1, 3, 2, 1, 0.55, 0),
        ],
    ),
    "rice_pudding": (
        "milk",
        [("rice", 0, 0, 6, 4, 0.85, 0), ("rice", 0, 2.5, 4, 1, 0.5, 0), ("rice", 0, -2.5, 4, 1, 0.55, 0)],
    ),
    "cheese_fondue": (
        "cheese",
        [
            ("bread", -2, -2, 3, 3, 1.3, 22.5),
            ("bread", 2.3, 1, 2.7, 2.8, 1.6, 0),
            ("pickle", -2.5, 2, 2, 2, 1, -22.5),
            ("leek", 1.7, -2.6, 2.5, 1.5, 0.7, 0),
        ],
    ),
}


def soup(m):
    """为当前模型添加汤品的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    liquid, pieces = SOUPS[key]
    mat = ("walnut", "cedar")
    if key in (
        "rice_pudding",
        "ginger_pudding",
        "egg_custard",
        "salmon_chowder",
        "clam_chowder",
        "creamed_corn",
    ):
        mat = ("china", "blue" if key.endswith("chowder") else "jade")
    if key in ("hoglin_stew", "strider_soup", "shulker_soup", "cheese_fondue", "lamb_stew", "butter_chicken"):
        mat = ("clay", "clay")
    y = m.bowl(liquid, *mat)
    m.scatter(y, pieces)
    if key == "rice_pudding":
        m.box("honey", 0, y + 0.85, 0, 4, 0.24, 1.5, 22.5)
    if key == "cheese_fondue":
        for x in (-6.75, 6.75):
            m.box("clay", x, 3.5, 0, 2, 1, 3)
        m.box("cedar", 3, y + 1.6, 1, 0.65, 3, 0.65)
    if key == "guardian_soup":
        for z in (-1, 1):
            m.box("carrot", -2, y + 1.75, z, 1, 1.1, 0.6)
    if key == "shulker_soup":
        for a in (-2, 2):
            m.box("butter", a, y + (1.8 if a < 0 else 1.45), a, 1.5, 0.4, 1.5)


def egg(m, x, y, z):
    """为当前模型添加煎蛋的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
        x: 相对桌面中心的横向偏移，不能为 None。
        y: 相对桌面的基准高度，不能为 None。
        z: 相对桌面中心的纵向偏移，不能为 None。
    """
    m.slab("milk", x, y - 0.04, z, 4.7, 0.69, 4.5, 1)
    m.box("yolk", x + 0.2, y + 0.65, z, 2.4, 0.85, 2.4)


def greens(m, x, y, z):
    """为当前模型添加叠放的绿叶的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
        x: 相对桌面中心的横向偏移，不能为 None。
        y: 相对桌面的基准高度，不能为 None。
        z: 相对桌面中心的纵向偏移，不能为 None。
    """
    m.box("basil", x - 0.65, y - 0.075, z, 1.5, 0.675, 3, 45)
    m.box("lettuce", x + 0.7, y + 0.14, z, 1.6, 0.71, 2.5, -45)


def main_course(m):
    """为当前模型添加米饭和面食的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key in ("claypot_rice", "egg_noodles", "ghasta_noodles"):
        y = m.bowl(
            {"claypot_rice": "rice", "egg_noodles": "red_oil", "ghasta_noodles": "chorus"}[key],
            "clay",
            "clay",
        )
        if key == "claypot_rice":
            for x in (-3.5, -1.7, 0.1):
                m.box("pork", x, y, 1, 1.45, 1.6, 5.4, 0)
            greens(m, 3, y, 2)
            egg(m, 2, y, -2)
        else:
            for i in range(4):
                m.box(
                    "pasta" if i % 2 or key == "egg_noodles" else "milk",
                    0,
                    y,
                    -3 + i * 2,
                    7 + i % 2,
                    1 + (i % 2) * 0.45,
                    1.6,
                )
            if key == "egg_noodles":
                egg(m, -1.5, y + 1.45, -1)
                greens(m, 2.5, y + 1.45, 1)
            else:
                m.slab("milk", 0, y + 1.45, 0, 5, 0.85, 5)
                for x in (-1.6, 0, 1.6):
                    m.box("chorus", x, y + 2.3, 0, 1, 0.5, 2.8)
    elif key in ("spicy_bean_rice", "pineapple_fried_rice", "mushroom_risotto", "katsu_curry"):
        y = m.plate("china", "blue" if key == "pineapple_fried_rice" else "jade")
        if key == "katsu_curry":
            m.slab("curry", 0, y, 0, 11, 0.6, 10, 1.5)
            m.slab("rice", -2.7, y + 0.6, 0, 5.3, 1.5, 9, 1)
            for i in range(4):
                m.box("fried", 1.4, y + 0.55, i * 2 - 3, 5.1, 1.75, 1.65, top="roast")
            for z in (-2, 1.5):
                m.box("carrot", 4.7, y + 0.6, z, 1, 1, 1.5)
            return
        mat = {"spicy_bean_rice": "broth", "pineapple_fried_rice": "butter", "mushroom_risotto": "rice"}[key]
        m.slab(mat, 0, y, 0, 11, 1.35, 10, 2)
        m.slab(mat, 0, y + 1.35, 0, 8, 1.45, 7, 1.5)
        m.slab(mat, 0, y + 2.8, 0, 5, 0.9, 4, 0.8)
        a, b, c = {
            "spicy_bean_rice": ("bean", "chili", "basil"),
            "pineapple_fried_rice": ("corn", "yolk", "leek"),
            "mushroom_risotto": ("mushroom", "cheese", "basil"),
        }[key]
        m.scatter(
            y + 3.7, [(a, -1, 0, 2, 2, 1, 22.5), (b, 1.5, 0.6, 1.4, 1.5, 0.6, 0), (c, 1, -1, 1.3, 1, 0.7, 0)]
        )
        for x, z, t in [(-3.2, 1, a), (0, -2.8, b), (2, 2.7, a), (3.2, -0.8, c)]:
            m.box(t, x, y + 2.8, z, 1.35, 0.7, 1.15)
    else:
        y = m.plate() if key != "herb_noodles" else m.bowl("pasta")
        mat = "pesto" if key == "pesto_pasta" else "pasta"
        m.slab(mat, 0, y, 0, 10, 1.25, 9, 1.5)
        m.slab(mat, 0, y + 1.25, 0, 8, 1.15, 7, 1.25)
        y += 2.4
        if key == "sausage_pasta":
            m.slab("cheese", 0, y, 0, 7, 0.55, 6)
            for x, z in [(-2, -1.5), (1.6, -1), (0, 1.5)]:
                m.slab("sausage", x, y + 0.55, z, 2.5, 0.95, 2.5, 0.5, top="ham")
        elif key == "basil_pasta":
            m.slab("tomato", 0, y, 0, 6.8, 0.8, 5.5, 1)
            greens(m, 0, y + 0.8, 0)
        elif key == "herb_noodles":
            for x in (-2.7, -1.1, 0.5):
                m.box("pickle", x, y, 0, 1.25, 0.8, 5, top="melon")
            greens(m, 2.4, y, 0)
        else:
            for x, z in [(-2, 1), (2, -1), (1, 2), (-2, -2)]:
                m.box("butter", x, y, z, 1.5, 0.4, 0.9, 22.5)
            greens(m, 0, y, 0)


STIR_FRY = {
    # sauce, mains, side vegetables, finishing touch, cut (width,depth,height)
    "chili_chicken": ("red_oil", "roast", "chicken", "chili", "lettuce", "chili", (2.5, 2.5, 1.8)),
    "spicy_rabbit": ("chili", "beef", "pork", "chili", "butter", "carrot", (2.8, 1.75, 1.4)),
    "braised_beef": ("stew", "beef", "beef", "bun", "rice", "leek", (3, 2.9, 2.2)),
    "sweet_sour_pork": ("tomato", "pork", "salmon", "lettuce", "tomato", "honey", (3.4, 1.8, 1.65)),
    "tomato_eggs": ("yolk", "tomato", "butter", "yolk", "tomato", "basil", (3.1, 2.4, 1.5)),
    "salted_yolk_yam": ("butter", "fried", "corn", "butter", "fried", "yolk", (3.5, 1.4, 1.5)),
    "pepper_steak": ("stew", "beef", "beef", "tomato", "lettuce", "cream", (3.5, 1.25, 1.2)),
    "lemongrass_chicken": ("broth", "chicken", "roast", "leek", "butter", "olive", (3, 2.3, 1.8)),
}


def stir_fry(m):
    """为当前模型添加炒菜的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    sauce, a, b, c, d, e, (w, t, h) = STIR_FRY[m.key]
    if m.key == "braised_beef":
        y = m.bowl(sauce, "clay", "cedar")
    else:
        y = m.plate(
            "china", "blue" if m.key in ("sweet_sour_pork", "tomato_eggs", "lemongrass_chicken") else "jade"
        )
        m.slab(sauce, 0, y, 0, 10, 0.45, 9, 1.6)
        y += 0.45
    # Offset the high pieces so the garnish remains visible from both hands.
    for i, (x, z) in enumerate([(-2.9, -3.2), (1.1, -3.2), (-1.6, 0), (2.5, 0.2), (-2.9, 3.2), (1.1, 3.2)]):
        m.box(
            a if i % 3 else b,
            x,
            y,
            z,
            w,
            h if i in (2, 3) else h - 0.25,
            t,
            (-22.5, 0, 22.5)[i % 3] if w < 3 and t < 2.5 else 0,
        )
    m.scatter(
        y,
        [
            (c, -4, 0, 1, 2.6, 1.25, -22.5),
            (d, 3.7, -2.8, 1.3, 2.4, 1.8, 22.5),
            (c, 3.8, 3, 1.4, 2.2, 1.45, -22.5),
        ],
    )
    m.scatter(y + h, [(b, -1.4, -0.5, w, t, h * 0.75, 22.5), (c, 1.8, 0.4, 1.2, 3.8, 0.95, -45)])
    m.box(e, -1.4, y + h * 1.75, -0.5, 2.4, 0.38, 0.75, -22.5)


def salads(m):
    """为当前模型添加沙拉的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key == "cucumber_salad":
        y = m.bowl("pickle", "china", "blue")
        for x, z in [(-2.5, -2.3), (2, -2.3), (-2.5, 2), (2, 2), (0, 0)]:
            m.slab("pickle", x, y + (0.95 if x == 0 else 0), z, 4, 0.95, 4, 0.85, top="melon")
        m.box("chili", 0, y + 1.9, 0, 2, 0.55, 1, 45)
        for x, z in [(-3, 1.5), (2, -2.5)]:
            m.box("cream", x, y + 0.95, z, 1, 0.65, 1)
    elif key == "guacamole":
        y = m.bowl("edamame", "clay", "clay")
        m.slab("edamame", 0, y, 0, 8, 1.3, 8, 2)
        m.slab("lettuce", 0, y + 1.3, 0, 5, 0.75, 4)
        m.scatter(y + 2.05, [("chili", -1, 0, 1.4, 1.5, 0.65, 0), ("bun", 1, 0.5, 1.2, 1.6, 0.5, 0)])
        for x in (-3, 3):
            m.box("tomato", x, y + 1.3, 1, 1, 0.45, 1.8)
    elif key == "braised_sea_pickle":
        y = m.plate("china", "jade")
        m.slab("stew", 0, y, 0, 10, 0.45, 9)
        for x, z, h in [(-3, -2, 2.6), (0, -1, 3.4), (3, -2, 2.75), (-2, 2, 2), (2, 2, 2.2)]:
            m.box("olive", x, y + 0.45, z, 2.3, h, 2.3, top="pickle")
            m.box("butter", x, y + 0.45 + h, z, 1, 0.6, 1)
    else:
        y = m.bowl("kelp" if key != "nether_salad" else "crimson")
        a, b, c = {
            "nether_salad": ("crimson", "warped", "dragon"),
            "seagrass_salad": ("kelp", "edamame", "leek"),
            "honey_kelp": ("kelp", "kelp", "honey"),
        }[key]
        for i in range(5):
            m.box(a if i % 2 else b, i * 2 - 4, y, 0, 1.7, 1.4 + i % 2 * 0.6, 7 + i % 2)
        if key == "nether_salad":
            for x, z, t in [(-2, -1, a), (2, 1, b)]:
                m.box(c, x, y + 2, z, 1.7, 1.3, 1.7)
                m.slab(t, x, y + 3.3, z, 4, 1.15, 4, 0.75)
                m.box("carrot", x, y + 4.45, z, 1.65, 0.35, 1.35)
        else:
            for i, z in enumerate((-2.4, 0, 2.4)):
                m.box(c if i != 1 else b, 0, y + 2, z, 6 - i, 0.45 + i * 0.15, 1.2, 22.5)


def ice(m):
    """为当前模型添加冰品和甜点的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key in ("sundae", "halo_halo", "glow_sorbet"):
        m.group = "Glass"
        m.slab("glass", 0, 0, 0, 7, 0.8, 7)
        m.box("glass", 0, 0.8, 0, 3.5, 2, 3.5)
        m.slab("glass", 0, 2.8, 0, 7, 1, 7)
        m.slab("ube" if key == "halo_halo" else "peach" if key == "sundae" else "honey", 0, 3.8, 0, 8, 2, 8)
        m.slab("glass", 0, 5.8, 0, 10, 0.75, 10)
        y = 6.55
    else:
        y = m.bowl(
            "milk" if key != "elote" else "corn",
            "china",
            "jade" if key in ("mint_ice_cream", "elote") else "blue",
            True,
        )
    m.group = "Scoops"
    if key == "berry_yogurt":
        for i, (x, z) in enumerate([(-2.6, -2.3), (0, -1), (2.5, -2), (-2.5, 1), (2, 2), (0, 2.5)]):
            m.box("berry" if i % 2 else "blueberry", x, y, z, 1.9, 1.4 if i % 2 else 1, 1.9, 22.5)
        greens(m, 0, y + 1.4, 0)
        return
    if key == "elote":
        m.slab("corn", 0, y, 0, 8, 1.6, 8, 1.5)
        m.slab("corn", 0, y + 1.6, 0, 6, 1.1, 5)
        m.box("butter", 0, y + 2.7, 0, 3.4, 1, 2.4, 22.5)
        for x in (-3.5, 3.5):
            m.box("cheese", x, y + 1.6, 0, 1, 0.5, 3)
        return
    a, b, c, extra = {
        "berry_ice_cream": ("peach", "milk", "peach", "berry"),
        "chocolate_ice_cream": ("choco", "cream", "choco", "crumb"),
        "mint_ice_cream": ("mint", "choco", "mint", "choco"),
        "glow_sorbet": ("honey", "butter", "melon", "honey"),
        "pineapple_ice_cream": ("butter", "cream", "corn", "lettuce"),
        "halo_halo": ("ube", "milk", "ube", "berry"),
        "sundae": ("choco", "peach", "milk", "berry"),
    }[key]
    for x, z, dy, mat in [(-2.25, -0.6, 0, a), (2.25, 0.6, 0, b), (0, 0, 3, c)]:
        m.slab(mat, x, y + dy, z, 4.5, 2.6, 5.4, 0.85)
        m.box(mat, x, y + dy + 2.6, z, 3.5, 0.9, 3.5)
    if key == "pineapple_ice_cream":
        greens(m, 0, y + 6.5, 0)
    else:
        m.box(extra, 0, y + 6.5, 0, 1.8, 1.5, 1.8, 22.5)
        for x in (-3.3, 3.3):
            m.box(extra, x, y + 3.5, 0, 1.2, 0.6, 1.3)
        if key == "sundae":
            m.box("choco", 0, y + 6.1, -1.8, 2, 0.45, 1.6)
            m.box("choco", 0, y + 4.2, -2.75, 1.1, 2, 0.5)
        if key == "halo_halo":
            m.box("crumb", 3, y + 3.4, 1, 1, 4.7, 1)


def chocolate_dessert(m):
    """为布朗尼和慕斯分别塑造切块蛋糕和碗装奶油顶。

    Args:
        m: 已指定甜品 ID 的空白 Dish 实例，不能为 None。
    """
    # 布朗尼切成四方块，留出窄缝，让切面在远处也可见。
    if m.key == "brownie":
        y = m.plate()
        # 四块蛋糕各用一片巧克力和一粒饼干碎装饰。
        for x, z in ((-2.7, -2.7), (2.7, -2.7), (-2.7, 2.7), (2.7, 2.7)):
            m.box("choco", x, y, z, 5, 2.8, 5)
            m.box("choco", x - 0.6, y + 2.8, z, 2, 0.6, 1.5, 22.5)
            m.box("crumb", x + 1, y + 2.8, z + 1, 1, 0.4, 1)
    else:
        # 慕斯顶层收窄，给奶油与红莓留出高度。
        y = m.bowl("choco", "china", "jade")
        m.slab("choco", 0, y, 0, 8, 1.4, 8, 2)
        m.slab("cream", 0, y + 1.4, 0, 5, 1, 5)
        m.box("berry", 0, y + 2.4, 0, 2, 1.5, 2, 22.5)


def fish(m):
    """为当前模型添加鱼类及炸物的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    y = m.plate("china", "blue" if key in ("sushi", "fugu_roll", "elder_roll", "cod_meuniere") else "jade")
    if key in ("elder_roll", "fugu_roll"):
        for x, z in [(-2.7, -2.4), (2.7, -2.4), (0, 2.4)]:
            m.slab("nori", x, y, z, 4.6, 3.3, 4.6, 0.75)
            m.slab("rice", x, y + 3.3, z, 3.9, 0.22, 3.9, 0.6)
            m.box("ash" if key == "elder_roll" else "salmon", x, y + 3.52, z, 2, 0.45, 2)
            if key == "elder_roll":
                m.box("warped", x, y + 3.97, z, 1, 0.18, 1)
    elif key == "sushi":
        for x in (-2.6, 2.6):
            m.slab("rice", x, y, 0, 4.4, 2.25, 9, 0.8)
            m.slab("salmon", x, y + 2.25, 0, 4.6, 1.4, 9.7, 0.8)
            m.box("nori", x, y + 0.08, 0, 4.85, 3.72, 2.3)
    elif key == "squid_rings":
        for x, z, dy in [(-2.6, -2.3, 0), (2.6, -2.3, 0), (0, 2.5, 0), (0, 0, 1.8)]:
            m.ring("fried", x, y + dy, z, 5, 1.4, 4.6, 1.5, 1.5)
            m.ring("cream", x, y + dy + 1.4, z, 4.6, 0.4, 4.2, 1.1, 1.1)
    elif key == "onion_rings":
        for x, z, dy in [(-2.7, -2.4, 0), (2.7, -2.4, 0), (0, 2.4, 0), (0, 0, 1.45)]:
            m.ring("fried", x, y + dy, z, 5.2, 1.45, 4.8, 1.2, 1.2)
    elif key in ("cod_meuniere", "dragon_steak"):
        dragon = key == "dragon_steak"
        m.slab(
            "dragon" if dragon else "cod",
            -1.5,
            y,
            0,
            6.5,
            2.1,
            10,
            1.25,
            top="dragon" if dragon else "chicken",
        )
        for z in (-2.6, 0, 2.6):
            m.box("choco" if dragon else "roast", -1.5, y + 2.1, z, 5, 0.15, 0.7, 22.5)
        m.box("butter", -1.6, y + 2.25, 0, 2.3, 0.75, 2.3, -22.5)
        if dragon:
            for z in (-3, 0, 3):
                m.slab("fried", 3.5, y, z, 3, 1.65, 2.8, 0.6)
        else:
            greens(m, 3.4, y, 1)
            greens(m, 3.1, y, -2)
    elif key == "fish_and_chips":
        m.slab("fried", -2.5, y, 0, 4.7, 2.3, 10, 1)
        m.slab("fried", -2.5, y + 2.3, -0.5, 3.3, 0.8, 7, 0.5)
        for i in range(4):
            m.box("butter" if i % 2 else "fried", 0.8 + 1.3 * i, y, i % 2 - 0.5, 1, 1.2, 8)
        for z in (-2.6, -0.7, 1.4):
            m.box("fried", 2.8, y + 1.2, z, 5.2, 1, 1, 22.5)
    elif key == "honey_wings":
        for x, z, a in [(-3.65, -0.7, 0), (0, 0, 0), (3.65, 0.7, 0)]:
            m.box("bun", x, y + 0.4, z, 1, 1.25, 8, a)
            m.slab("roast", x, y, z, 3, 2.75, 5.5, 0.75, a)
            m.box("honey", x, y + 2.75, z, 1, 0.3, 3, a)
        m.box("carrot", -1, y, 4.8, 4, 1, 0.9)


def pastries(m):
    """为当前模型添加糕点的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "cedar")
    if m.key == "yorkshire_pudding":
        m.slab("bread", 0, y, 0, 8, 1.8, 8, 1.6, top="toast")
        m.ring("bread", 0, y + 1.8, 0, 10, 2.4, 10, 2, 2)
        m.ring("crumb", 0, y + 4.2, 0, 9.6, 0.65, 9.6, 1.75, 1.75)
    elif m.key == "fried_dumpling":
        for x in (-3.6, 0, 3.6):
            m.slab("fried", x, y, 0, 3.3, 1.6, 8, 0.6)
            m.box("crumb", x, y + 1.6, 0, 2.2, 1.2, 6.5)
            for z in (-2, 0, 2):
                m.box("fried", x, y + 2.8, z, 1.1, 0.6, 1.45, 22.5)
    else:
        cake = m.key == "millet_cake"
        for x, z in [(-2.5, -2.5), (2.5, -2.5), (-2.5, 2.5), (2.5, 2.5)]:
            mat = "corn" if cake else "choco"
            m.box(mat, x, y, z, 4.5, 2.8 if cake else 1.8, 4.5, top="butter" if cake else "choco")
            if cake:
                m.box("corn", x, y + 2.8, z, 2.5, 0.35, 2.5)
            else:
                m.box("choco", x, y + 1.8, z, 3, 0.6, 3, top="mushroom")


def toast(m):
    """为当前模型添加吐司的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate() if m.key == "avocado_toast" else 0
    m.slab("bread", 0, y, 0, 10, 2.1, 11, 1, top="crumb")
    y += 2.1
    if m.key == "avocado_toast":
        m.slab("edamame", 0, y, 0, 8.5, 0.8, 9)
        for i in range(5):
            m.box(
                "melon" if i % 2 else "lettuce",
                i * 1.55 - 3,
                y + 0.8,
                0,
                1.35,
                1 + i * 0.12,
                7 - abs(i - 2),
                0,
            )
    elif m.key == "egg_toast":
        m.slab("lettuce", 0, y, 0, 10.75, 0.9, 11, 2, 22.5)
        m.slab("butter", 0, y + 0.9, 0, 8.8, 1.55, 9, 1.65)
        for x, z in [(-2, -2), (2, 1), (-2, 2), (2, -2)]:
            m.box("milk", x, y + 2.45, z, 2.5, 0.85, 2.3, 22.5)
            m.box("yolk", x, y + 3.3, z, 1.5, 0.35, 1.35)
    else:
        m.slab("cheese", 0, y, 0, 10.5, 1.8, 11.5, 1, 22.5)
        for x, z in [(-2, -5.7), (4.9, -2), (1.7, 5.6)]:
            m.box("cheese", x, y - 1, z, 1.5, 2.3, 1.3)
        m.slab("toast", 0, y + 1.8, 0, 10, 2, 11, 1)
        for x in (-3, 0, 3):
            m.box("bread", x, y + 3.8, 0, 0.8, 0.18, 7, -22.5)


def bagel(m):
    """为当前模型添加贝果的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    for mat, y, w, h, t in [
        ("bread", 0, 10, 1.1, 3),
        ("toast", 1.1, 12, 1.9, 4),
        ("cream", 3, 11.5, 1.2, 3.75),
        ("salmon", 4.2, 12.5, 1.3, 4.25),
        ("pickle", 5.5, 11.5, 0.8, 3.75),
        ("bread", 6.3, 12, 1.5, 4),
        ("toast", 7.8, 10.5, 1.15, 3.25),
    ]:
        m.ring(mat, 0, y, 0, w, h, w, t, 1.5)
    for x, z in [(-3, -3), (2, -3.5), (-3.5, 1), (1, 3.5), (3.5, 0), (-1, -4.5)]:
        m.box("bun", x, 8.95, z, 1.1, 0.2, 0.55, 22.5)


def long_bun(m):
    """为当前模型添加长面包的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    hot = m.key == "mustard_hotdog"
    shell = "bread" if hot else "corn"
    m.slab(shell, 0, 0, 0, 13, 1.6, 7, 1)
    if hot:
        for z in (-2.55, 2.55):
            m.slab("bread", 0, 1.6, z, 13, 3.4, 2.8, 0.8, top="toast")
            m.box("toast", 0, 5, z, 10, 0.6, 1.8)
        m.box("olive", 0, 1.6, 0, 12, 1.4, 2.3)
        m.slab("sausage", 0, 3, 0, 15, 3.35, 2.6, 0.65)
        for i in range(6):
            m.box("yolk", -5.5 + 2.2 * i, 6.35, 0, 2.32, 0.46, 0.72, 45 if i % 2 else -45)
    else:
        for z in (-3, 3):
            m.box("corn", 0, 1.6, z, 13, 3.2, 1.2)
            m.box("corn", 0, 4.8, z, 10, 1.5, 1.2)
            m.box("corn", 0, 6.3, z, 6, 1, 1.2)
        m.box("beef", 0, 1.6, 0, 12.5, 4, 4.8)
        for i in range(5):
            x = i * 2.4 - 4.8
            m.box("lettuce", x, 5.6, 0, 2.25, 1.2 + (i % 2), 4.6)
            m.box("cheese" if i % 2 else "pork", x, 6.8 + (i % 2), 0, 1.55, 1, 2.3, 22.5)


def wraps(m):
    """为当前模型添加卷饼的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key == "chicken_wrap":
        m.slab("bun", 0, 0, 0, 8, 1, 8)
        m.box("crumb", 0, 1, 0, 8, 4, 8)
        m.box("bun", 0, 5, 0, 6, 1, 8)
        m.box("bun", 0, 1.4, -4, 6.5, 3.3, 3)
        m.box("lettuce", 0, 1.6, 4.5, 7, 3.15, 2)
        m.box("basil", 0, 2, 5.8, 6.5, 2.25, 0.85)
        for x in (-1.8, 1.8):
            m.box("chicken", x, 2.1, 6, 2.5, 2.4, 1.85)
        m.box("butter", 0, 4.5, 5.8, 4, 1, 1.6)
    elif key == "egg_roll":
        m.slab("butter", 0, 0, 0, 12, 1, 7)
        m.box("yolk", 0, 1, 0, 12, 3.6, 7)
        m.slab("butter", 0, 4.6, 0, 12, 1, 7)
        for sign in (-1, 1):
            m.box("butter", sign * 6.05, 1.5, 0, 0.15, 2.6, 5)
            m.box("cheese", sign * 6.15, 2.2, 0, 0.15, 1.2, 3.5)
        for x in (-3, 0, 3):
            m.box("leek", x, 5.6, x / 2, 2, 0.45, 0.9, 22.5)
    elif key == "rice_parcel":
        m.slab("kelp", 0, 0, 0, 11, 4, 9, 1.4)
        m.slab("basil", 0, 4, 0, 9, 1.5, 8)
        m.slab("rice", 0, 5.5, 0, 6.5, 1.2, 5.5)
        m.box("chicken", 0, 6.7, 0, 3.5, 1, 3)
        for x in (-3.9, 3.9):
            m.box("olive", x, 0.05, 0, 0.75, 5.75, 9.2)
    elif key == "jerky_rice_ball":
        for y, w, h, d in [(0, 12, 3.5, 7), (3.5, 10, 2.5, 7), (6, 8, 2, 6), (8, 5, 2, 5)]:
            m.slab("rice", 0, y, 0, w, h, d, 1)
        m.box("nori", 0, 0.12, 0, 5.2, 5.18, 7.4)
        m.box("beef", 0, 6.3, -3.1, 2.7, 1.45, 0.65)
    elif key == "stuffed_pepper":
        m.slab("tomato", 0, 0, 0, 8, 2, 8)
        m.slab("tomato", 0, 2, 0, 11, 5, 10, 2)
        m.slab("beef", 0, 7, 0, 9, 1.5, 8, 1.5)
        m.slab("cheese", 0, 8.5, 0, 8, 0.9, 7)
        m.box("cheese", 1, 6.6, -4.4, 2.4, 2.2, 1.5)
        greens(m, 0, 9.4, 0)
    elif key == "chive_dumpling":
        m.slab("bun", 0, 0, 0, 13, 2.75, 7, 1.6)
        m.slab("cream", 0, 2.75, 0, 11, 2.1, 5, 1)
        m.box("bun", 0, 4.85, 0, 10, 1, 2)
        for x in (-4, -2, 0, 2, 4):
            m.box("bun", x, 5.85, 0, 1.4, 1.1, 2.4, -22.5)
        m.box("basil", 0, 3, -2.5, 3, 1, 0.6)
    else:
        mat = "bun" if key == "pork_bun" else "butter"
        m.slab(mat, 0, 0, 0, 9, 1.3, 9, 2)
        m.slab(mat, 0, 1.3, 0, 12, 4.5, 12, 2.5)
        m.slab(mat, 0, 5.8, 0, 10, 1.65, 10, 2)
        if key == "pork_bun":
            for i in range(4):
                a = i * math.pi / 2
                m.box("bun", 2.4 * math.cos(a), 7.45, 2.4 * math.sin(a), 2.4, 1.3, 2, 45)
            m.box("pork", 0, 7.45, 0, 1.4, 0.4, 1.4)
        else:
            m.slab(mat, 0, 7.45, 0, 6, 1, 6)
            m.box("yolk", 0, 8.45, 0, 2.5, 0.5, 2.5)
            m.box("yolk", 0, 4.3, -6, 4, 1.45, 0.6)
            m.box("honey", 0, 2.9, -6, 1.45, 1.4, 0.5)


def skewers(m):
    """为当前模型添加烤串的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    if m.key == "satay":
        y = m.plate("walnut", "cedar")
        for x in (-3.5, 0, 3.5):
            m.box("crumb", x, y + 0.75, 0, 0.8, 0.8, 14)
            for z in (-3.7, -0.6, 2.5):
                m.box("roast", x, y, z, 2.9, 2.35, 2.65, top="mushroom")
                m.box("butter", x, y + 2.35, z, 1.5, 0.25, 0.7, 22.5)
    else:
        veg = m.key == "vegetable_skewer"
        # Lie the skewer across the table rather than balancing it on the stick.
        m.box("cedar", 0, 2.4, 0, 1.15, 1.15, 15)
        for i, t in enumerate(
            ("tomato", "lettuce", "mushroom", "corn", "pickle")
            if veg
            else ("beef", "chili", "pork", "lettuce", "beef")
        ):
            m.slab(t, 0, 0, i * 2 - 2.5, 5 + i % 2, 4.5 + i % 2, 1.9, 0.45)


def fried_food(m):
    """为当前模型添加油炸小食的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key == "spring_roll":
        for z in (-2.3, 2.3):
            m.slab("fried", 0, 0, z, 12, 1, 4.6, 0.6)
            m.box("crumb", 0, 1, z, 12, 2.5, 4.6)
            m.slab("fried", 0, 3.5, z, 12, 1, 4.6, 0.6)
            m.box("lettuce", 6.25, 1, z, 0.5, 2.5, 2.75)
            m.box("carrot", 6.75, 1.5, z, 0.5, 1.5, 1)
    elif key == "french_fries":
        m.slab("cream", 0, 0, 0, 8, 2, 5)
        m.slab("tomato", 0, 2, 0, 10, 4.5, 6)
        m.box("butter", 0, 3, -3, 4, 2.3, 0.4)
        for i, h in enumerate((4, 6, 5, 6.5, 3.5, 5, 4.5, 6)):
            m.box(
                "fried" if i % 2 else "butter",
                i % 4 * 2.2 - 3.3,
                6.5,
                1.3 if i < 4 else -1.3,
                1.8,
                h,
                1.8,
                22.5 if i % 2 else 0,
            )
    elif key == "chicken_nuggets":
        for x, z, y in [(-3, -2.4, 0), (3, -2.4, 0), (0, 2.4, 0), (0, 0, 2.35)]:
            m.slab("fried", x, y, z, 5.75, 2.35, 4.6, 1, 22.5 if y else 0)
    elif key == "fried_chicken":
        m.box("bun", -4, 1.5, 0, 7, 2.3, 2.3)
        for z in (-1, 1):
            m.box("bun", -6.6, 1, z, 2.4, 3, 1.85)
        m.slab("fried", 2, 0, 0, 10, 5, 8, 1.6)
        m.slab("fried", 2.5, 5, 0, 7, 1.8, 6, 1)
        for x in (0, 3.5):
            m.box("roast", x, 2, -4, 1.4, 1.4, 0.6)
    else:
        fish = key == "fried_fish"
        m.slab("fried", 0, 0, 0, 13, 2.6, 7, 1.4)
        m.slab("fried", 0, 2.6, 0, 10, 1.4, 5, 1)
        if fish:
            m.box("cod", 6.4, 0.5, 0, 0.75, 1.7, 4)
            for x in (-3, 0, 3):
                m.box("roast", x, 4, 0, 0.8, 0.25, 3, 22.5)
        else:
            m.box("ube", 5.8, 2.6, 0, 1.6, 0.7, 4)
            m.box("basil", 7.1, 2.6, 0, 1, 0.7, 2)
            for z in (-2, 0, 2):
                m.box("butter", -5, 4, z, 3, 0.3, 0.75)


def bake(m):
    """为当前模型添加烘焙点心的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    key = m.key
    if key.endswith("pancake"):
        n = 2 if key == "pancake" else 3
        for i in range(n):
            m.slab("crumb", 0, 1.6 * i, 0, 12, 1.6, 12, 2.5, top="toast")
        if n == 3:
            mat = "choco" if key.startswith("chocolate") else "honey"
            m.slab(mat, 0, 4.8, 0, 9, 0.45, 8, 1.75)
            m.box(mat, 1, 4.8, -4.95, 2.4, 0.42, 1.9)
            m.box(mat, 1, 2.6, -6.1, 2.3, 2.6, 0.4)
            if mat == "honey":
                m.box("butter", 0, 5.25, 0, 4, 1, 3.5, 22.5)
            else:
                for x, z in [(2, -1), (-2, 1), (-1, -2)]:
                    m.box("choco", x, 5.25, z, 1.7, 0.85, 1.5, 22.5)
    elif key == "raisin_bread":
        m.slab("bread", 0, 0, 0, 13, 4.7, 8, 1)
        m.slab("toast", 0, 4.7, 0, 11, 2, 7, 1)
        for x in (-3, 0, 3):
            m.box("crumb", x, 6.7, 0, 1.1, 0.4, 4, 22.5)
        for x, y in [(-4, 3), (-1, 1.3), (2, 2.6), (4, 1)]:
            m.box("bean", x, y, -4, 1.3, 1.1, 0.45)
    elif key == "cinnamon_roll":
        m.slab("toast", 0, 0, 0, 12, 4.6, 12, 2, top="crumb")
        for x, z, w, d in [
            (0, -4, 7, 1),
            (4, 0, 1, 9),
            (0, 4, 7, 1),
            (-4, 1, 1, 7),
            (-1, -2, 5, 1),
            (2, 0, 1, 5),
            (-0.5, 2, 4, 1),
            (-2, 0.5, 1, 2),
            (0, 0, 3, 1),
        ]:
            m.box("choco", x, 4.6, z, w, 0.35, d)


def garlic_water_spinach(m):
    """为当前模型添加蒜蓉空心菜的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate()
    m.group = "Hollow stems"
    for i, length in enumerate((7, 9, 8, 10, 9, 8, 9, 7)):
        m.box("leek" if i % 3 else "edamame", i * 1.25 - 4.375, y, 0, 1, 0.8, length)
    y += 0.8
    m.group = "Wilted leaves"
    for x in (-3.3, 0, 3.3):
        for z in (-2.2, 2.2):
            m.slab("basil" if x * z <= 0 else "pickle", x, y, z, 3.1, 0.9, 4.3, 0.65)
    y += 0.9
    # Each stalk, its leaf and the mince on it turn about the same centre.
    for i, length in enumerate((6.5, 8.5, 9, 7.5, 6)):
        z = (i - 2) * 1.75
        end = (-1 if i % 2 else 1) * (length / 2 - 1.25)
        m.box("edamame", 0, y, z, length, 0.9, 1, 22.5, "leek")
        m.box("basil", end, y + 0.9, z, 2.5, 0.65, 1.45, 22.5, pivot=(0, z))
        m.box("cream", -end / 2, y + 0.9, z, 0.8, 0.55, 0.8, 22.5, pivot=(0, z))
        if 0 < i < 4:
            m.box("bun", end, y + 1.55, z, 0.7, 0.5, 0.65, 22.5, pivot=(0, z))


def bitter_melon_eggs(m):
    """为当前模型添加苦瓜炒蛋的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "blue")
    m.group = "Egg curds"
    for x, z in [(-2.4, -2.4), (2.4, -2.4), (-2.4, 2.4), (2.4, 2.4)]:
        m.slab("yolk", x, y, z, 4.7, 1.25, 4.6, 0.9, top="butter" if x == z else "yolk")
    y += 1.25
    m.slab("butter", 2.4, y, 2.4, 4, 1.5, 3.6, 0.8, 22.5, "yolk")
    m.box("butter", 3, y + 1.5, 2.8, 2.2, 0.7, 1.3, -22.5)
    m.group = "Ridged melon rings"
    for x, z in [(-2.4, -2.4), (2.4, -2.4), (-2.4, 2.4)]:
        m.ring("pickle", x, y, z, 4.4, 1, 4.4, 1.15, 0.65)
        m.ring("leek", x, y + 1, z, 4, 0.5, 4, 0.95, 0.55)
        for dx in (-0.8, 0.8):
            m.box("edamame", x + dx, y + 1.5, z + (1.65 if z > 0 else -1.65), 0.65, 0.35, 0.6)
    m.slab("yolk", -0.2, y + 1.5, 0.2, 3.8, 1, 2, 0.45, 45, "butter")


def luffa_egg_soup(m):
    """为当前模型添加丝瓜蛋汤的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("broth", "china", "jade", tall=True)
    m.group = "Luffa wedges"
    for x, z, angle, h in [(-2.6, -2.5, 22.5, 1.1), (2.5, 0, -22.5, 1.35), (-2.5, 2, 45, 0.9)]:
        m.slab("pickle", x, y, z, 3.6, h, 2.4, 0.55, angle, "melon")
        for dx in (-0.6, 0.6):
            m.box("bun", x + dx, y + h, z, 0.45, 0.15, 0.8, angle, pivot=(x, z))
    m.group = "Egg ribbons and ginger"
    for x, z, angle in [(2, -3.2, 22.5), (2, 3.2, -22.5)]:
        m.box("butter", x, y, z, 4, 0.6, 1.2, angle)
        m.box("yolk", x, y + 0.6, z, 2.7, 0.4, 0.85, -angle)
    m.box("butter", 0, y, 0, 0.8, 0.65, 3.5)
    m.box("crumb", 0, y + 0.65, 0, 0.5, 0.3, 2.1)


def celery_beef(m):
    """为当前模型添加芹菜牛肉的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate()
    m.slab("stew", 0, y, 0, 10, 0.4, 9, 1.25)
    y += 0.4
    m.group = "Sliced beef"
    for i, x in enumerate((-3.75, -1.25, 1.25, 3.75)):
        m.slab("beef", x, y, (-1) ** i * 0.5, 2.35, 1.25, 7.5, 0.55, top="roast" if i == 1 else "beef")
    y += 1.25
    m.group = "Split celery ribs"
    for z in (-3.6, -1.8, 0, 1.8, 3.6):
        length = 8.5 - abs(z) * 0.75
        m.box("lettuce", 0, y, z, length, 0.6, 1.4, -22.5)
        for dz in (-0.5, 0.5):
            m.box("leek", 0, y + 0.6, z + dz, length, 0.35, 0.4, -22.5, pivot=(0, z))
    for x, z, angle in [(-2.4, -0.6, 22.5), (1.4, 0.5, -22.5)]:
        m.slab("beef", x, y + 0.95, z, 2.3, 0.8, 5, 0.5, angle)
        m.box("cream", x, y + 1.75, z, 0.8, 0.35, 1, -angle)


def garlic_leaf_lettuce(m):
    """为当前模型添加蒜蓉油麦菜的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "blue")
    m.slab("stock", 0, y, 0, 10.5, 0.25, 10, 1.5)
    y += 0.25
    for x in (-3.3, 0, 3.3):
        m.slab("basil", x, y, 0, 3.25, 1, 9.5, 0.8)
    y += 1
    m.group = "Leaf blades and pale ribs"
    for x, sign in [(-3.3, 1), (0, -1), (3.3, 1)]:
        m.slab("pickle", x, y, -sign, 3.2, 1, 7, 0.7, top="lettuce")
        m.box("leek", x, y, sign * 3.6, 1.6, 1, 2.2)
        m.box("leek", x, y + 1, sign, 1.1, 0.45, 6.6)
        for dx in (-1.1, 1.1):
            m.box("edamame", x + dx, y + 1, -sign * 2.3, 0.8, 0.65, 2.7)
        for z, h in [(-1.5, 0.7), (0.1, 1.05), (1.4, 0.6)]:
            m.box("cream" if z < 1 else "bun", x, y + 1.45, z * sign, 1, h, 0.85, 22.5)


def amaranth_soup(m):
    """为当前模型添加苋菜汤的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("broth", "clay", "cedar", tall=True)
    m.group = "Amaranth leaves"
    for x, z, angle in [(-2.6, -2.3, 22.5), (2.6, -2.3, -22.5), (-2.5, 2.3, -22.5)]:
        m.slab("basil", x, y, z, 3.6, 0.75, 3.3, 0.7, angle)
        m.box("chorus", x, y + 0.75, z, 1.7, 0.3, 2.6, angle)
        m.box("crimson", x, y + 1.05, z, 0.5, 0.25, 3.4, angle)
    m.group = "Salted egg and bacon"
    m.slab("milk", 2.5, y, 2.5, 3.6, 0.8, 3.6, 0.8)
    m.slab("yolk", 2.5, y + 0.8, 2.5, 2.1, 0.7, 2.1, 0.4)
    for z in (-2.5, 1.6):
        m.box("ham", 0, y, z, 0.9, 1, 3.5)
        m.box("cream", 0, y + 1, z, 0.65, 0.4, 0.9)


def cowpea_stir_fry(m):
    """为当前模型添加炒豇豆的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "cedar")
    m.group = "Dry fried long beans"
    for i in range(8):
        m.box("pickle" if i % 2 else "basil", i * 1.3 - 4.55, y, 0, 1.1, 1, 9 - i % 3)
    y += 1
    for i, length in enumerate((6, 8, 9, 8, 7, 6)):
        m.box("edamame" if i % 2 else "pickle", 0, y, i * 1.6 - 4, length, 1, 1.25, -22.5)
    y += 1
    for z, length in [(-2.8, 6.5), (-1.4, 7.5), (0, 8), (1.4, 7), (2.8, 5.5)]:
        m.box("basil", 0, y, z, length, 1, 1.1, 22.5, "pickle")
        for dx in (-1.8, 1.8):
            m.box("olive", dx, y + 1, z, 0.5, 0.15, 0.9, 22.5, pivot=(0, z))
    m.group = "Chilli and garlic"
    for z in (-2.8, 0, 2.8):
        m.box("chili", 0, y + 1, z, 2.2, 0.75, 0.9, 22.5)
    for z in (-1.4, 1.4):
        m.box("bun", 0, y + 1, z, 1.1, 0.55, 0.8, 22.5)


def broad_bean_stir_fry(m):
    """为当前模型添加炒蚕豆的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate()
    m.group = "Broad beans"
    for z in (-3.2, 0, 3.2):
        for x in (-3.4, 0, 3.4):
            angle = 22.5 if x * z > 0 else -22.5
            m.slab("edamame", x, y, z, 3, 1.25, 2.25, 0.55, angle, "leek")
            if x and z:
                m.box("olive", x, y + 1.25, z, 1.35, 0.2, 0.45, angle)
    y += 1.25
    for x in (-1.9, 1.9):
        for z in (-1.5, 1.5):
            m.slab("pickle", x, y, z, 3.5, 1.5, 2.7, 0.65, top="edamame")
            m.box("basil", x, y + 1.5, z + 0.65, 1.6, 0.2, 0.45)
            m.ring("leek", x, y + 1.5, z - 0.4, 1.4, 1, 1.4, 0.4, 0.2)


def mung_bean_soup(m):
    """为当前模型添加绿豆汤的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("olive", "china", "jade")
    m.group = "Split mung beans and rice"
    for i, (x, z) in enumerate([(-3.3, -3), (-0.9, -3.6), (2, -3), (3.5, -1), (-2, -1),
                                (0.6, -0.5), (-3.4, 1.2), (-0.8, 1.8), (2.5, 1.3), (-2, 3.5), (2, 3.6)]):
        angle = (22.5, -45, 0)[i % 3]
        h = (0.55, 0.8, 0.4)[i % 3]
        m.slab("pickle", x, y, z, 1.65, h, 1.25, 0.35, angle, "edamame")
        if i % 3:
            m.box("melon", x, y + h, z, 0.85, 0.2, 0.35, angle)
    for x, z in [(-3.9, -0.9), (0.8, -2.1), (0, 3.8), (4, 2.8)]:
        m.box("rice", x, y, z, 0.65, 0.35, 1.15, 22.5)


def creamed_peas(m):
    """为当前模型添加奶油豌豆的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("cream", "china", "blue")
    m.group = "Peas in cream"
    for i, (x, z) in enumerate([(-3.6, -2), (-2, -3.5), (-1.4, -1.5), (0.3, -3.2),
                                (3.4, -3), (3.5, -1), (-3, 0.6), (-1, 0.7), (3.3, 1.3),
                                (-3.7, 3.4), (-1.6, 2.8), (0.4, 3.6), (2.6, 3.3)]):
        h = 0.5 + 0.15 * (i % 3)
        m.slab("edamame", x, y, z, 1.75, h, 1.75, 0.4)
        m.box("leek" if i % 2 else "lettuce", x, y + h, z, 1.1, 0.2, 1.1)
    m.slab("butter", 1.2, y, 0.1, 2, 0.7, 2.5, 0.45, -22.5)


def cassava_fries(m):
    """为当前模型添加炸木薯条的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "blue")
    m.group = "Thick cassava batons"
    for i, x in enumerate((-3.75, -1.25, 1.25, 3.75)):
        m.box("fried", x, y, 0, 2.15, 1.75, 8 + i % 2, top="crumb")
    y += 1.75
    for i, length in enumerate((7, 8.5, 9, 7.5)):
        z = i * 2.5 - 3.75
        m.box("fried", 0, y, z, length, 2, 2.1, 22.5, "butter" if i % 2 else "crumb")
        # Pale broken ends, flush with the fried crust.
        for side in (-1, 1):
            m.box("bun", side * (length / 2 + 0.15), y + 0.25, z, 0.3, 1.5, 1.6, 22.5, pivot=(0, z))


def radish_salad(m):
    """为当前模型添加萝卜沙拉的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("melon", "china", "blue", tall=True)
    m.group = "Shingled red and green radish"
    # The exposed skin forms a narrow rim around each thin cut face.
    for layer, radius in enumerate((2.55, 2.25, 1.95)):
        for x in (-radius, radius):
            for z in (-radius, radius):
                red = (x * z > 0) != (layer == 1)
                skin, flesh = ("berry", "milk") if red else ("pickle", "melon")
                size = 2 * radius - 0.25
                m.slab(skin, x, y, z, size, 0.45, size, 0.9)
                m.slab(flesh, x, y + 0.45, z, size - 0.65, 0.2, size - 0.65, 0.7)
        y += 0.65
    for x, z in [(-2.2, -1.8), (1.5, -1.8), (-1.6, 1.3), (2, 2.5)]:
        m.box("rice", x, y, z, 0.65, 0.55, 0.55, 22.5)


def garland_pork_soup(m):
    """为当前模型添加茼蒿猪肉汤的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("broth", tall=True)
    m.group = "Pork slices"
    for x, z, angle in [(-2.5, -2.95, -22.5), (2.5, 0, 22.5), (-2.5, 2.95, -22.5)]:
        m.slab("pork", x, y, z, 4.2, 0.85, 2.2, 0.5, angle, "ham")
        m.box("bun", x, y + 0.85, z + 0.6, 3.1, 0.25, 0.55, angle, pivot=(x, z))
    m.group = "Garland chrysanthemum sprigs"
    for x, z, sign in [(2.5, -3.1, 1), (-2.5, 0, -1), (2.5, 3.1, 1)]:
        m.box("leek", x, y, z, 4.4, 0.65, 0.6)
        for i, dx in enumerate((-0.8, 0.5, 1.8)):
            m.box("basil" if i != 1 else "lettuce", x + sign * dx, y + 0.65, z,
                  0.9, 0.85 - 0.15 * i, 2.1 - 0.35 * i, 22.5 * sign)


def braised_turnip(m):
    """为当前模型添加红烧芜菁的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate("china", "cedar")
    m.slab("broth", 0, y, 0, 10, 0.35, 10, 1.5)
    y += 0.35
    m.group = "Glazed turnip halves"
    for x, z in [(-2.45, -2.4), (2.45, -2.4), (-2.45, 2.4), (2.45, 2.4)]:
        m.slab("crumb", x, y, z, 4.6, 1.4, 4.5, 1)
        m.slab("bun", x, y + 1.4, z, 3.8, 1, 3.7, 0.8, top="butter")
        if x * z > 0:
            m.slab("butter", x, y + 2.4, z, 2.6, 1, 2.1, 0.35, -22.5)
        else:
            for dx in (-0.8, 0.8):
                m.box("toast", x + dx, y + 2.4, z, 0.5, 0.2, 2, 22.5)


def lentil_stew(m):
    """为当前模型添加炖扁豆的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("stew", "clay", "clay")
    m.group = "Braised meat"
    for x, z, h in [(-2.8, -2.5, 2), (1, -1, 1.65), (2.7, 2.8, 1.45)]:
        m.slab("beef", x, y, z, 3.1, h, 2.8, 0.65, 22.5, "roast")
    m.group = "Flat lentils"
    for i, (x, z) in enumerate([(-4, 0.3), (-2.2, 0), (-3.3, 2), (-3.7, 3.8), (-1.5, 3.1),
                                (-0.4, 1.7), (0.1, 4), (-0.2, -3.8), (1.8, -3.8),
                                (3.8, -3.5), (4, -1.6), (3.9, 0.2)]):
        m.slab("olive" if i % 3 else "mushroom", x, y, z, 1.6, 0.5 + 0.2 * (i % 3), 1.25,
               0.35, 22.5 if i % 2 else -22.5, "olive" if i % 2 else "broth")


def garden_salad(m):
    """为当前模型添加田园沙拉的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("basil", "walnut", "cedar", tall=True)
    m.group = "Curled kale and endive"
    for i, (x, z) in enumerate([(-3.2, -3.2), (0, -3.2), (3.2, -3.2), (-3.2, 0), (0, 0),
                                (3.2, 0), (-3.2, 3.2), (0, 3.2), (3.2, 3.2)]):
        mat = "basil" if i % 2 == 0 else "lettuce"
        m.slab(mat, x, y, z, 3.2, 1.25, 3.2, 0.6)
        if i in (0, 5, 6):
            m.group = "Cherry tomatoes"
            m.slab("tomato", x, y + 1.25, z, 2.65, 1.8, 2.65, 0.65, 22.5)
            m.box("pickle", x, y + 3.05, z, 1.1, 0.45, 0.75, -22.5)
            m.group = "Curled kale and endive"
        else:
            m.box("leek" if i % 2 else "edamame", x, y + 1.25, z, 0.65, 1, 3)
            for side in (-1, 1):
                m.box(mat, x + side, y + 1.25, z, 1.2, 1.5 + side * 0.45, 2.8)
                m.box(mat, x + side, y + 2.75 + side * 0.45, z + side * 0.65, 1.2, 0.3, 1.5)


def garlic_eggplant(m):
    """为当前模型添加蒜蓉茄子的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.plate()
    m.group = "Grilled eggplant rounds"
    for x, z, layer in [(-2.6, -2.6, 0), (2.6, -2.6, 0), (-2.6, 2.6, 0), (2.6, 2.6, 0), (0, 0, 1)]:
        base = y + layer * 1.45
        m.slab("dragon", x, base, z, 5, 1.1, 5, 1)
        m.slab("crumb", x, base + 1.1, z, 4.3, 0.35, 4.3, 0.9, top="butter")
        # Keep the inside corners clear for the fifth slice.
        outside = 1 if x >= 0 else -1
        for dz in (-0.9, 0.9):
            m.box("roast", x + outside * 1.15, base + 1.45, z + dz, 1.4, 0.2, 0.45, 22.5)
        for dz in (-0.7, 0.65):
            m.box("cream", x, base + 1.45, z + dz, 0.8, 0.85, 0.8)
        if layer:
            m.box("basil", -1.3, base + 1.45, 0, 0.75, 0.45, 2, -22.5)


def blueberry_pancakes(m):
    """为当前模型添加蓝莓松饼的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    m.group = "Pancakes"
    for i, size in enumerate((12, 11.4, 11.8, 11.4)):
        y = 1.5 * i
        m.slab("crumb", 0, y, 0, size, 1.15, size, 2.5)
        m.slab("toast", 0, y + 1.15, 0, size - 0.4, 0.35, size - 0.4, 2.4)
    m.group = "Blueberry compote"
    m.slab("blueberry", 0, 6, 0, 8, 0.4, 7, 1.5)
    m.box("blueberry", -1, 6, -4.75, 2.1, 0.4, 2.5)
    m.box("blueberry", -1, 4.5, -5.85, 2.1, 1.5, 0.3)
    for x, z in [(-2.6, -1), (0, -2), (2.4, -0.5), (-1.4, 1.5), (1.2, 1.7)]:
        m.slab("blueberry", x, 6.4, z, 2, 1.4, 2, 0.45)
        m.box("nori", x, 7.8, z, 0.7, 0.2, 0.7, 45)


def raspberry_yogurt(m):
    """为当前模型添加覆盆子酸奶的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    y = m.bowl("milk", "china", "jade", tall=True)
    m.group = "Honey swirl"
    m.slab("cream", 0, y, 0, 9, 0.6, 9, 1.5)
    y += 0.6
    for x, z, w, d in [(0, -3.5, 5.5, 0.7), (3.1, -1.2, 0.7, 5.3),
                       (1.6, 1.1, 2.3, 0.7), (0.1, 2.3, 0.7, 3.1), (-1.1, 3.5, 1.7, 0.7)]:
        m.box("honey", x, y, z, w, 0.35, d)
    m.group = "Raspberries"
    for x, z in [(-2.6, -1.4), (0.6, -1.2), (-2.2, 1.4), (2.3, 2.9)]:
        m.slab("berry", x, y, z, 2.3, 1.15, 2.3, 0.45)
        m.ring("crimson", x, y + 1.15, z, 2, 0.75, 2, 0.65, 0.35)


def blackberry_parfait(m):
    """为当前模型添加黑莓芭菲的造型。

    Args:
        m: 待追加部件的 Dish 实例，按其物品 ID 选择造型，不能为 None。
    """
    m.group = "Stemmed glass"
    m.slab("glass", 0, 0, 0, 7, 0.75, 7, 1.25)
    m.box("glass", 0, 0.75, 0, 2, 3.25, 2)
    m.slab("glass", 0, 4, 0, 6, 1, 6)
    m.group = "Parfait layers"
    for mat, y, size, h in [("dragon", 5, 7, 1.25), ("milk", 6.25, 8, 1.5),
                             ("crumb", 7.75, 8, 0.75), ("blueberry", 8.5, 9, 1.5), ("glass", 10, 10, 0.7)]:
        m.slab(mat, 0, y, 0, size, h, size, 1.5)
    m.group = "Chipped cookie"
    m.box("crumb", 0, 10.7, 3, 4.5, 3.6, 1)
    m.box("toast", 0, 14.3, 3, 3, 0.7, 1)
    for x, y in [(-1.2, 12.5), (0.6, 13.4), (1.4, 11.5)]:
        m.box("choco", x, y, 3.6, 0.7, 0.7, 0.2)
    m.group = "Whipped cream"
    m.slab("cream", 0, 10.7, -1, 8.5, 1.2, 7, 1.25)
    m.slab("milk", 0, 11.9, 0.9, 4, 1.5, 3, 0.7)
    m.slab("cream", -0.4, 13.4, 0.8, 2.5, 1, 2, 0.5)
    m.group = "Blackberries"
    for x, z in [(-2.7, -2.1), (0, -2.1), (2.7, -2.1)]:
        m.slab("dragon", x, 11.9, z, 2.5, 1.5, 2.5, 0.5)
        for dx in (-0.55, 0.55):
            for dz in (-0.55, 0.55):
                m.box("blueberry" if dx == dz else "dragon", x + dx, 13.4, z + dz, 1, 0.85, 1)


# 同一造型函数可服务多道菜，每个注册路径只允许出现一次。
MENUS = {
    garland_pork_soup: "garland_pork_soup",
    braised_turnip: "braised_turnip",
    lentil_stew: "lentil_stew",
    garden_salad: "garden_salad",
    garlic_eggplant: "garlic_eggplant",
    blueberry_pancakes: "blueberry_pancakes",
    raspberry_yogurt: "raspberry_yogurt",
    blackberry_parfait: "blackberry_parfait",
    garlic_water_spinach: "garlic_water_spinach",
    bitter_melon_eggs: "bitter_melon_eggs",
    luffa_egg_soup: "luffa_egg_soup",
    celery_beef: "celery_beef",
    garlic_leaf_lettuce: "garlic_leaf_lettuce",
    amaranth_soup: "amaranth_soup",
    cowpea_stir_fry: "cowpea_stir_fry",
    broad_bean_stir_fry: "broad_bean_stir_fry",
    mung_bean_soup: "mung_bean_soup",
    creamed_peas: "creamed_peas",
    cassava_fries: "cassava_fries",
    radish_salad: "radish_salad",
    lotus: "lotus_pork_soup",
    soup: " ".join(SOUPS),
    stir_fry: " ".join(STIR_FRY),
    main_course: "claypot_rice egg_noodles ghasta_noodles spicy_bean_rice pineapple_fried_rice mushroom_risotto katsu_curry basil_pasta sausage_pasta herb_noodles pesto_pasta",
    chocolate_dessert: "brownie chocolate_mousse",
    ice: "chocolate_ice_cream sundae halo_halo glow_sorbet mint_ice_cream berry_ice_cream pineapple_ice_cream berry_yogurt elote",
    fish: "sushi elder_roll fugu_roll squid_rings onion_rings cod_meuniere dragon_steak fish_and_chips honey_wings",
    salads: "cucumber_salad guacamole braised_sea_pickle honey_kelp nether_salad seagrass_salad",
    pastries: "chocolate_fudge millet_cake fried_dumpling yorkshire_pudding",
    sandwich: "pickle_sandwich luncheon_sandwich",
    bagel: "salmon_bagel",
    long_bun: "mustard_hotdog taco",
    toast: "egg_toast avocado_toast cheese_melt",
    wraps: "chicken_wrap egg_roll rice_parcel jerky_rice_ball stuffed_pepper chive_dumpling pork_bun custard_bun",
    skewers: "lamb_skewer vegetable_skewer satay",
    fried_food: "chicken_nuggets french_fries fried_chicken fried_fish eggplant_tempura spring_roll",
    bake: "pancake honey_pancake chocolate_pancake cinnamon_roll raisin_bread",
}


# 汤品沿用汤底，炒菜沿用主料。其余按可见食材分组，避免餐具占据粒子的主色。
PARTICLES = {
    **{key: recipe[0] for key, recipe in SOUPS.items()},
    **{key: recipe[1] for key, recipe in STIR_FRY.items()},
    **{
        key: material
        for material, dishes in {
            "broth": "garland_pork_soup luffa_egg_soup lotus_pork_soup",
            "crumb": "braised_turnip blueberry_pancakes pancake honey_pancake",
            "stew": "lentil_stew",
            "lettuce": "garden_salad garlic_leaf_lettuce avocado_toast vegetable_skewer",
            "dragon": "garlic_eggplant dragon_steak",
            "milk": "raspberry_yogurt berry_yogurt",
            "blueberry": "blackberry_parfait",
            "edamame": "garlic_water_spinach broad_bean_stir_fry creamed_peas guacamole",
            "yolk": "bitter_melon_eggs egg_roll",
            "beef": "celery_beef lamb_skewer",
            "crimson": "amaranth_soup nether_salad",
            "pickle": "cowpea_stir_fry cucumber_salad",
            "olive": "mung_bean_soup braised_sea_pickle",
            "fried": "cassava_fries squid_rings onion_rings fish_and_chips fried_dumpling chicken_nuggets "
                     "french_fries fried_chicken fried_fish eggplant_tempura spring_roll",
            "melon": "radish_salad",
            "rice": "claypot_rice mushroom_risotto elder_roll fugu_roll rice_parcel jerky_rice_ball",
            "pasta": "egg_noodles ghasta_noodles basil_pasta sausage_pasta herb_noodles",
            "bean": "spicy_bean_rice",
            "butter": "pineapple_fried_rice pineapple_ice_cream custard_bun",
            "curry": "katsu_curry",
            "pesto": "pesto_pasta",
            "peach": "sundae berry_ice_cream",
            "ube": "halo_halo",
            "honey": "glow_sorbet",
            "mint": "mint_ice_cream",
            "corn": "elote millet_cake taco",
            "salmon": "sushi",
            "cod": "cod_meuniere",
            "roast": "honey_wings satay",
            "kelp": "honey_kelp seagrass_salad",
            "choco": "brownie chocolate_mousse chocolate_ice_cream chocolate_fudge chocolate_pancake",
            "bread": "yorkshire_pudding pickle_sandwich luncheon_sandwich salmon_bagel mustard_hotdog "
                     "egg_toast raisin_bread",
            "cheese": "cheese_melt",
            "bun": "chicken_wrap chive_dumpling pork_bun",
            "tomato": "stuffed_pepper",
            "toast": "cinnamon_roll",
        }.items()
        for key in dishes.split()
    },
}


def generate():
    """核对可摆放食物的注册清单，再生成图集和各道菜的模型。

    Raises:
        AssertionError: 菜品重复或模型、粒子与 Java 注册清单不一致时抛出。
    """
    table = {}
    for build, keys in MENUS.items():
        for key in keys.split():
            assert key not in table, key
            table[key] = build
    src = (ROOT / "src/main/java/farmerdelight/core/registry/ModItems.java").read_text("utf8")
    bowls = set(re.findall(r'bowl\("(\w+)"', src))
    snacks = set(re.findall(r'platedSnack\("(\w+)"', src))
    # 这些独立造型随口味循环注册，其余循环口味沿用 template_ice_cream。
    for flavors in re.findall(r'for\s*\(String flavor : List\.of\(([^)]*)\)\)', src):
        bowls.update(flavor + "_ice_cream" for flavor in re.findall(r'"(berry|mint|chocolate)"', flavors))
    # 提拉米苏由独立工程维护，不能用共享图集模型覆盖。
    snacks.discard("tiramisu")
    assert bowls <= table.keys(), bowls - table.keys()
    assert table.keys() == bowls | snacks, table.keys() ^ (bowls | snacks)
    assert table.keys() == PARTICLES.keys(), table.keys() ^ PARTICLES.keys()
    # 全部注册项通过校验后才写图集，避免清单不全时覆盖旧资源。
    bitmap = atlas()
    save_particles(PARTICLES.values())
    for key, build in table.items():
        m = Dish(key)
        build(m)
        m.export(bitmap, PARTICLES[key])
    print(len(bowls), "bowls +", len(table) - len(bowls), "snacks =", len(table), "models")


if __name__ == "__main__":
    generate()
