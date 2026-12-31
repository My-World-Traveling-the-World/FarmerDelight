"""野生果实和浆果的造型。果梗留在叶层下缘，允许在不同朝向看到成熟的果实。"""

from plant import DIRECTIONS, EAST, NORTH, ROOT, SOUTH, WEST, Plant, offset


def pineapple(plant: Plant) -> None:
    """以外展剑叶、错列的金色果眼和短叶冠表现野菠萝。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    plant.stem(ROOT, 4.25, 2.1, "jade")
    # 外圈叶向上折后向地面回落，内圈偏向一侧，显出果实下方的短梗。
    for direction, length in zip(DIRECTIONS, (8.6, 7.75, 9.0, 8.3)):
        side = (direction + 1) % 4
        outer = offset((0, 0.4, 0), side, 0.4, 0.09 * direction)
        plant.arch(outer, direction, length, 5.25, "pine/agave", 45, -22.5, mirror=direction % 2 == 1)
        inner = offset((0, 0.72, 0), side, -0.93, 0.1 * direction)
        plant.arch(inner, direction, length + 0.5, 4.95, "jade/agave", 45, 67.5)
        plant.leaf(
            offset((0, 1.35, 0), side, 1.02, direction * 0.11), direction, length - 1, 4.5, "spring/sword", 22.5
        )
    plant.box((0, 4.25, 0), 4.6, 0.9, "gold/matte", 4.4)
    plant.box((0, 5.15, 0), 5.65, 4.9, "gold/eyes", 5.4)
    plant.box((0, 10.05, 0), 4.75, 1.17, "gold/matte", 4.55, top="sun")
    # 顶部短剑叶用浅绿照亮叶脉，四枚外叶在果肩展开。
    for direction, length in zip(DIRECTIONS, (3.7, 3.2, 3.9, 3.5)):
        start = offset((0, 11.0, 0), direction, 0.28, direction * 0.06)
        plant.leaf(start, direction, length + 0.45, 3.35, "jade/agave", 45)
    plant.leaf((0, 11.2, -0.25), NORTH, 4.95, 2.8, "spring/agave", 67.5)
    plant.leaf((0.2, 11.2, 0.1), EAST, 4.35, 3.0, "lime/agave", 67.5)
    plant.leaf((-0.22, 11.2, 0.3), WEST, 4.2, 3.05, "spring/agave", 67.5, mirror=True)


def strawberry(plant: Plant) -> None:
    """贴地的草莓露出带籽的红果、一个浅果和一朵黄心小白花。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    crown = plant.stem(ROOT, 3.25, 1.25, "stem")
    # 一个叶柄长出三枚锯齿小叶，较高的一簇在果实背后展开。
    for direction, base, reach in ((NORTH, 2.85, 2.8), (EAST, 1.65, 2.5), (WEST, 1.0, 2.34)):
        tip = plant.branch((0, base, 0), direction, reach, 0.58, "jade")
        plant.leaf(tip, direction, 5.15, 4.7, "spring/serrated", 45)
        plant.leaf(tip, (direction + 1) % 4, 4.9, 4.5, "jade/serrated", 22.5, mirror=True)
        plant.leaf(tip, (direction - 1) % 4, 4.65, 4.3, "spring/serrated", 45)
    # 果实下半截逐渐收窄，四面都能看到零星的黄籽和顶部的绿色萼片。
    for direction, base, reach, size, color in (
        (SOUTH, 0.8, 4.55, 1.0, "ruby"),
        (WEST, 2.3, 4.1, 0.86, "coral"),
        (EAST, 2.9, 4.45, 0.73, "ruby"),
    ):
        node = plant.branch((0, base, 0), direction, reach, 0.5)
        fruit = offset(node, direction, 0.43, -2.52 * size)
        plant.box(fruit, 3.0 * size, 2.55 * size, f"{color}/seeds", 2.75 * size, top=f"{color}/calyx")
        plant.box(offset(fruit, direction, 0.13, -1.12 * size), 1.83 * size, 1.12 * size, color, 1.7 * size)
        plant.box(node, 1.52 * size, 0.49 * size, "jade/ribs", 1.4 * size)
    plant.leaf(crown, SOUTH, 5.8, 4.35, "spring/serrated", 67.5)
    plant.arch((0, 1.4, 0), NORTH, 7.55, 5.55, "pine/serrated", 45, -22.5)
    plant.leaf((0, 0.7, 0), EAST, 6.0, 4.05, "jade/serrated", 22.5, mirror=True)
    bud = plant.branch(crown, WEST, 1.95, 0.47, "stem", 67.5)
    plant.flower(bud, "snow", 1.09, "sun")


def blueberry(plant: Plant) -> None:
    """用短木枝、青蓝卵叶和带深色萼痕的蓝果组成低灌丛。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    top = plant.stem(ROOT, 9.3, 1.08, "wood")
    # 蓝莓从短梢向两边聚成小串，果顶有星形凹痕，大小和成熟度各异。
    for direction, y, reach in ((WEST, 3.1, 4.1), (SOUTH, 4.65, 3.75), (EAST, 5.7, 4.2)):
        branch = plant.branch((0, y, 0), direction, reach, 0.68, "wood")
        side = (direction + 1) % 4
        plant.leaf(branch, direction, 3.94, 4.28, "blue/oval", 67.5)
        plant.arch(branch, side, 5.6, 4.2, "jade/oval", 45, 0)
        plant.leaf(branch, (direction - 1) % 4, 4.35, 3.8, "sage/oval", 45, mirror=True)
        for spread, drop, scale in ((-0.73, 1.75, 1.92), (0.82, 2.21, 2.15), (0, 3.45, 1.87)):
            # 最低一枚蓝莓略向外探，和压在它上面的两枚错开高光。
            stem = offset(branch, side, spread, -drop)
            berry = offset(stem, direction, 1.63 if spread == 0 else 0.44)
            plant.box(berry, scale, scale * 0.92, "indigo/berry", top="indigo/navel")
    plant.arch((0, 2.9, 0), NORTH, 7.15, 4.6, "blue/oval", 45, -22.5)
    plant.leaf((0, 3.25, 0), SOUTH, 5.5, 4.1, "pine/oval", 22.5)
    shoot = plant.branch((0, 1.44, 0), NORTH, 3.6, 0.64, "wood")
    plant.leaf(shoot, WEST, 6.4, 4.9, "jade/oval", 22.5)
    plant.leaf(shoot, EAST, 6.2, 4.65, "blue/oval", 45)
    plant.leaf(shoot, NORTH, 4.85, 3.85, "spring/oval", 45)
    plant.leaf(top, WEST, 5.0, 4.6, "jade/oval", 67.5)
    plant.leaf(top, NORTH, 5.6, 4.5, "sage/oval", 45)
    plant.leaf(top, SOUTH, 3.8, 3.8, "jade/oval", 67.5, mirror=True)


def _bramble(plant: Plant, node, direction: int, color: str, length: float) -> None:
    """在弯枝末端挂一枚小核果聚成的莓果。

    Args:
        plant: 非空莓丛。
        node: 非空果托坐标，单位为 1/16 格。
        direction: 果尖偏向的水平方向，取 DIRECTIONS 中的值。
        color: 成熟或转色期的非空色阶名。
        length: 上段正长度，单位为 1/16 格。
    """
    # 偏枝的果实稍向外坠，株心前侧的一枚保持竖直，避免所有果轴平行。
    tilt = 0 if direction == SOUTH else 22.5
    shoulder = plant.hang(node, direction, length, 2.85, f"{color}/drupes", tilt, 2.68, top=f"{color}/calyx")
    plant.hang(shoulder, direction, 1.31, 2.0, f"{color}/drupes", tilt, 1.9)
    plant.leaf(node, (direction + 1) % 4, 2.35, 2.64, "jade/vine", 67.5)


def raspberry(plant: Plant) -> None:
    """从老枝伸出一高一低两根果枝，暖黄绿小叶之间垂下珊瑚红的短锥果。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    main = plant.stem(ROOT, 10.45, 0.98, "russet")
    # 叶片聚在分叉处，果托从叶前探出。靠后的花枝保留浅色花心。
    for direction, y, reach in ((EAST, 5.8, 3.4), (WEST, 3.4, 3.85), (SOUTH, 2.02, 3.35)):
        arm = plant.branch((0, y, 0), direction, reach, 0.68, "stem")
        plant.leaf(arm, direction, 4.5, 4.7, "spring/serrated", 67.5)
        plant.leaf(arm, (direction + 1) % 4, 4.9, 4.65, "jade/serrated", 22.5)
        plant.leaf(arm, (direction - 1) % 4, 4.2, 4.3, "lime/serrated", 45, mirror=True)
        pedicel = plant.branch(arm, direction, 1.42, 0.48, "stem", 0)
        _bramble(plant, pedicel, direction, "coral", 2.32)
    plant.leaf(main, NORTH, 6.4, 5.1, "spring/serrated", 45)
    plant.arch(main, WEST, 6.9, 5.35, "spring/serrated", 45, -22.5)
    plant.leaf(main, SOUTH, 4.35, 4.5, "lime/serrated", 22.5)
    plant.arch((0, 1.67, 0), NORTH, 8.0, 5.8, "jade/serrated", 45, -22.5)
    plant.leaf((0, 2.93, 0), EAST, 6.9, 5.6, "spring/serrated", 22.5)
    plant.flower(plant.branch((0, 6.7, 0), NORTH, 4.45, 0.58), "snow", 0.87)


def blackberry(plant: Plant) -> None:
    """以外弯的棘藤、深裂叶、长果和一枚半熟果呈现野生黑莓。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    neck = plant.stem(ROOT, 5.0, 1.04, "wood")
    # 两根长枝先斜上再朝侧面折下，深色果实落在叶幕以外。
    for direction, y, span, side in ((WEST, 4.95, 3.16, SOUTH), (EAST, 2.25, 3.55, NORTH)):
        cane = plant.branch((0, y, 0), direction, span, 0.77, "russet", 67.5)
        tip = plant.branch(cane, side, 4.1, 0.56, "stem", -22.5)
        plant.leaf(cane, direction, 4.5, 5.35, "pine/vine", 22.5)
        plant.arch(cane, (side + 2) % 4, 6.3, 5.25, "jade/lobe", 45, -22.5)
        plant.leaf(cane, (direction + 2) % 4, 4.15, 4.25, "spring/vine", 45, mirror=True)
        plant.leaf(tip, direction, 4.15, 4.6, "jade/serrated", 22.5, mirror=True)
        plant.leaf(tip, (side + 2) % 4, 4.45, 4.3, "pine/lobe", 45)
        _bramble(plant, tip, side, "ink", 3.03)
    low = plant.branch(neck, SOUTH, 3.05, 0.73, "stem")
    _bramble(plant, low, SOUTH, "wine", 2.09)
    plant.leaf(low, EAST, 5.24, 4.5, "pine/vine", 45)
    plant.arch((0, 2.6, 0), NORTH, 7.4, 5.4, "jade/lobe", 45, -22.5)
    plant.leaf((0, 1.63, 0), SOUTH, 5.2, 4.95, "pine/serrated", 22.5)
    plant.arch((0, 1.75, 0), WEST, 8.23, 5.85, "jade/vine", 45, 0)
    plant.leaf((0, 3.35, 0), EAST, 6.9, 5.55, "pine/lobe", 22.5)


def _bunch(plant: Plant, stem, size: float) -> None:
    """以两层交替的果粒和一颗果尖收出葡萄串的轮廓。

    Args:
        plant: 非空的葡萄植株。
        stem: 果梗顶端的非空局部坐标，单位为 1/16 格。
        size: 正缩放系数，1 对应一串约 6/16 格长的葡萄。
    """
    x, y, z = stem
    # 果串肩宽尖窄，向阳果粒比背面亮一阶。错开的坐标防止接触面闪动。
    for dx, drop, dz, diameter, color in (
        (-1, 1.94, 0.02, 2.17, "plum"),
        (0.96, 2.24, -0.2, 2.24, "aubergine"),
        (0.05, 2.79, 1.03, 2.06, "plum"),
        (-0.09, 3.02, -1.11, 1.92, "plum"),
        (-0.67, 4.04, -0.25, 1.91, "aubergine"),
        (0.85, 4.28, 0.28, 1.84, "plum"),
        (0.14, 5.7, 0, 1.72, "plum"),
    ):
        base = x + dx * size, y - drop * size, z + dz * size
        plant.box(base, diameter * size, diameter * size, f"{color}/berry")


def grape(plant: Plant) -> None:
    """矮木藤分出两条侧梢，从叶缘外垂下长短两串葡萄。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    foot = plant.stem(ROOT, 3.6, 1.32, "wood")
    crook = plant.branch(foot, NORTH, 2.3, 1.03, "wood")
    top = plant.stem(crook, 5.8, 0.92, "wood")
    # 果梗从弯曲的木藤两侧错位伸出，正面能看见两串，侧面能看到卷须。
    for direction, origin, span, reach, size in ((EAST, foot, 3.95, 3.18, 0.88), (WEST, crook, 3.6, 4.66, 1)):
        knot = plant.branch(origin, direction, span, 0.84, "wood")
        end = plant.branch(knot, SOUTH, reach, 0.62, "stem", 22.5)
        plant.leaf(knot, NORTH, 5.75, 5.95, "pine/lobe", 22.5)
        plant.leaf(knot, direction, 4.65, 5.8, "jade/lobe", 45, mirror=True)
        plant.arch(knot, (direction + 2) % 4, 5.9, 5.6, "jade/lobe", 67.5, -22.5)
        plant.leaf(end, direction, 4.62, 4.9, "spring/vine", 45)
        _bunch(plant, end, size)
    plant.leaf(top, NORTH, 5.9, 5.7, "jade/lobe", 22.5)
    plant.arch(top, EAST, 7.6, 6.3, "spring/lobe", 45, 0)
    plant.leaf(top, SOUTH, 5.72, 5.85, "pine/vine", 45)
    plant.leaf(top, WEST, 4.44, 4.82, "stem/coil", 67.5)
    plant.leaf((0, 2.1, 0), SOUTH, 6.25, 4.85, "jade/lobe", 22.5)
    plant.arch((0, 2.82, 0), NORTH, 8.55, 6.15, "pine/lobe", 45, -22.5)
    plant.leaf((0, 3.55, 0), WEST, 6.5, 4.8, "jade/lobe", 45, mirror=True)


def kiwi(plant: Plant) -> None:
    """盘曲的木质藤上长出圆叶，卵形果的绒皮和脐点露在叶下。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    foot = plant.stem(ROOT, 4.55, 1.3, "wood")
    neck = plant.branch(foot, EAST, 1.8, 1.06, "wood", 67.5)
    hook = plant.branch(neck, NORTH, 3.45, 0.75, "stem", 45)
    plant.arch(hook, WEST, 7.5, 6.1, "jade/round", 45, -22.5)
    plant.leaf(hook, EAST, 5.4, 5.7, "spring/round", 22.5)
    plant.leaf(hook, NORTH, 3.85, 4.2, "stem/coil", 67.5)
    # 一枚在长枝末端，一枚贴近主藤。浅褐毛斑和深脐点集中在果面与果底。
    for origin, direction, side, span, reach in ((foot, WEST, NORTH, 4.15, 1.97), (neck, SOUTH, EAST, 4.02, 1.88)):
        arm = plant.branch(origin, direction, span, 0.8, "wood", 22.5 if direction == SOUTH else 45)
        pedicel = plant.branch(arm, side, reach, 0.57, "stem", 0)
        plant.arch(arm, (side + 2) % 4, 6.1, 5.9, "pine/round", 45, -22.5)
        plant.leaf(arm, direction, 4.68, 5.5, "spring/round", 45, mirror=True)
        plant.leaf(arm, side, 4.66, 5.22, "jade/round", 67.5)
        tilt = 22.5 if side == EAST else 0
        shoulder = plant.hang(pedicel, side, 0.8, 2.51, "wood/matte", tilt)
        belly = plant.hang(shoulder, side, 3.55, 3.56, "wood/fuzz", tilt, 3.38)
        tip = plant.hang(belly, side, 0.71, 2.43, "wood/fuzz", tilt, 2.38)
        plant.hang(tip, side, 0.23, 1.06, "russet/bark", tilt)
    plant.leaf((0, 1.7, 0), NORTH, 5.6, 4.82, "pine/round", 45)
    side = plant.branch((0, 2.85, 0), SOUTH, 4.12, 0.66)
    plant.leaf(side, WEST, 5.7, 4.86, "jade/round", 22.5)
    plant.flower(side, "ivory", 1.03)


def avocado(plant: Plant) -> None:
    """矮树干顶着一簇厚叶，两个倒梨形果实从不同高度的侧枝垂下。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    top = plant.stem(ROOT, 11.25, 1.54, "wood")
    for direction, y, reach in ((EAST, 6.8, 4.35), (WEST, 4.6, 4.04)):
        bough = plant.branch((0, y, 0), direction, reach, 0.97, "wood")
        side = (direction + 1) % 4
        node = plant.branch(bough, side, 2.7, 0.68, "stem", 0)
        plant.arch(bough, (side + 2) % 4, 7.0, 5.36, "pine/oval", 45, -45)
        plant.leaf(node, direction, 4.25, 4.6, "spring/oval", 45)
        plant.arch(bough, side, 5.25, 4.7, "jade/oval", 67.5, -22.5)
        # 果颈窄而偏向树干，宽果腹和小果底的墨绿斑点保留在叶层以外。
        neck = plant.hang(node, side, 1.84, 1.74, "pear/skin", 22.5)
        shoulder = plant.hang(neck, side, 1.21, 2.94, "pear/spots", 22.5)
        belly = plant.hang(
            offset(shoulder, side, 0.12, 0.53), side, 3.17, 4.06, "skin/spots", depth=3.7, top="pear"
        )
        plant.hang(belly, side, 0.88, 3.04, "skin", depth=2.74)
    plant.arch(top, NORTH, 7.8, 5.65, "jade/oval", 45, 0)
    plant.arch(top, SOUTH, 7.16, 5.16, "pine/oval", 22.5, -22.5)
    plant.leaf(top, WEST, 6.2, 5.08, "spring/oval", 45)
    plant.leaf(top, EAST, 5.88, 4.65, "lime/oval", 45, mirror=True)
    plant.leaf((0, 5.1, 0), SOUTH, 6.4, 4.5, "pine/oval", 22.5)
    plant.leaf((0, 6.3, 0), NORTH, 6.85, 5.11, "jade/oval", 45)


# 与注册表中八种浆果和水果的资源词根对应。
FRUIT = {
    "blueberry": blueberry,
    "raspberry": raspberry,
    "blackberry": blackberry,
    "strawberry": strawberry,
    "grape": grape,
    "kiwi": kiwi,
    "pineapple": pineapple,
    "avocado": avocado,
}
