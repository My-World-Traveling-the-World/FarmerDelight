"""为野外采集的花、谷穗、香料和棉铃分别安排枝叶与采收部位。"""

import math

from plant import DIRECTIONS, EAST, NORTH, ROOT, SOUTH, WEST, Plant, lean, offset


def lotus_root(plant: Plant) -> None:
    """细梗托起带缺口的荷叶，盛开的粉莲高于叶面，侧边露出一枚花苞。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    flower = plant.stem(ROOT, 9.6, 0.77, "jade")
    # 叶柄接在叶面中心。从中心反推靠内的叶缘，保证倾斜的叶面也贴在柄上。
    for direction, reach, spread, radius, height, color, tilt in (
        (SOUTH, 3.65, -0.45, 4.08, 1.2, "blue", 0),
        (WEST, 3.36, -0.36, 4.3, 3.82, "mint", 22.5),
        (EAST, 3.88, 1.3, 3.76, 5.45, "sage", 0),
        (NORTH, 3.78, -0.95, 3.86, 6.74, "jade", 22.5),
        (EAST, 4.45, -3.15, 3.3, 2.43, "mint", 22.5),
        (WEST, 3.53, 3.29, 3.67, 1.78, "jade", 0),
    ):
        base = offset(offset(ROOT, direction, reach), (direction + 1) % 4, spread)
        # 水平叶片遮住柄顶，裁掉同一平面的端面，防止远看时闪烁。
        center = plant.stem(base, height, 0.6, "jade", capped=tilt != 0)
        angle = math.radians(tilt)
        edge = offset(center, direction, -radius * math.cos(angle), -radius * math.sin(angle))
        plant.leaf(edge, direction, 2 * radius, 1.96 * radius, f"{color}/pad", tilt)
    plant.box(flower, 2.42, 1.26, "pink/skin", top="sun")
    plant.box((0, 10.86, 0), 2.08, 1.65, "sun/grain")
    # 下层花瓣向外舒展，上层向内围起金色莲蓬。花瓣从花托下缘错开长出。
    for direction in DIRECTIONS:
        foot = offset(flower, (direction + 1) % 4, 0.4, 0.06 * direction)
        plant.arch(foot, direction, 5.25, 5.6, "pink/petal", 45, 22.5)
        inner = offset(flower, (direction + 1) % 4, -0.35, 0.33 + 0.07 * direction)
        plant.leaf(inner, direction, 3.56, 4.1, "blush/petal", 67.5)
    bud = plant.stem((-3.45, 0, 3.78), 6.94, 0.55, "stem")
    plant.box(bud, 1.82, 0.94, "jade/ribs")
    plant.box(offset(bud, WEST, 0, 0.94), 1.57, 1.74, "pink/skin", top="blush")
    plant.box(offset(bud, WEST, 0, 2.68), 0.88, 0.78, "blush/matte")


def corn(plant: Plant) -> None:
    """在高直分节秆上斜生半剥开的玉米棒，顶端留一束雄花。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    tip = plant.stem(ROOT, 13.46, 1.22, "stem")
    # 茎节比主茎略宽，带叶下部上举，末端折回地面。
    for direction, level, length, color, slope in (
        (WEST, 1.65, 9.18, "pine", 45),
        (EAST, 2.85, 8.66, "jade", 45),
        (SOUTH, 4.4, 8.51, "spring", 45),
        (NORTH, 6.78, 9.19, "jade", 67.5),
        (WEST, 9.27, 8.9, "spring", 45),
        (SOUTH, 11.75, 6.34, "lime", 45),
    ):
        plant.box((0, level - 0.27, 0), 1.39, 0.52, "spring/ribs")
        plant.arch((0, level, 0), direction, length, 4.72, f"{color}/agave", slope, -22.5)
    # 整个果穗绕苞叶根部转动，穗尖的花丝与果身沿同一斜轴排列。
    joint = plant.branch((0, 5.33, 0), EAST, 1.63, 1.02, "stem")
    turn = lean(joint, EAST, 22.5)
    plant.box(joint, 2.41, 1.38, "spring/ribs", rotation=turn)
    plant.box(offset(joint, EAST, 0, 1.38), 2.78, 4.25, "sun/grain", 2.65, rotation=turn)
    plant.box(offset(joint, EAST, 0, 5.63), 1.82, 0.89, "gold/grain", rotation=turn)
    plant.box(offset(joint, EAST, 0, 6.52), 0.98, 0.84, "wood/bark", rotation=turn)
    plant.arch(joint, EAST, 5.73, 3.83, "lime/agave", 45, 22.5)
    plant.leaf(offset(joint, EAST, 0.76), SOUTH, 4.85, 4.25, "spring/agave", 67.5)
    plant.leaf(offset(joint, EAST, 0.62), NORTH, 5.02, 4.13, "jade/agave", 67.5)
    plant.arch((0, 6.16, 0), WEST, 8.73, 5.45, "jade/agave", 45, -45)
    plant.arch((0, 2.17, 0), NORTH, 8.95, 5.39, "pine/agave", 45, -22.5)
    plant.arch((0, 10.57, 0), NORTH, 6.52, 3.9, "spring/agave", 67.5, 22.5)
    plant.leaf(tip, EAST, 2.66, 3.85, "straw/plume", 67.5)
    plant.leaf(tip, WEST, 2.89, 3.4, "straw/plume", 45)
    plant.leaf(tip, NORTH, 2.5, 4.43, "cream/plume", 67.5)


def millet(plant: Plant) -> None:
    """让三根抽穗细秆高低错落，沉甸甸的金穗折向三个方向。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    # 分蘖各自扎根。穗颈先斜向上弯，再接一粗一细两节谷粒。
    for base, direction, height, size, color in (
        ((-0.36, 0, -1.84), NORTH, 13.35, 1.0, "gold"),
        ((-1.7, 0, 1.26), WEST, 11.1, 0.89, "straw"),
        ((1.35, 0, 0.56), EAST, 12.34, 0.94, "sun"),
    ):
        side = (direction + 1) % 4
        tip = plant.stem(base, height, 0.67, "olive")
        curve = plant.branch(tip, direction, size * 1.64, 0.56, "straw")
        start = plant.branch(curve, direction, size * 1.35, 0.65, "straw", -22.5)
        middle = plant.hang(start, direction, 3.15 * size, 1.86 * size, f"{color}/grain", 22.5)
        end = plant.hang(middle, direction, 1.79 * size, 1.32 * size, f"{color}/grain")
        plant.hang(end, direction, 0.93, 0.78, "straw/ribs", -22.5)
        # 留出谷穗下方的负空间，侧向叶片在穗秆背面展开。
        plant.arch(offset(base, side, 0, height * 0.26), direction, 7.62, 5.7, "olive/blade", 45, -45)
        plant.arch(offset(base, side, 0, height * 0.51), side, 7.35, 4.05, "spring/sword", 45, -22.5)
        plant.arch(offset(base, side, 0, height * 0.78), (side + 2) % 4, 6.33, 3.8, "lime/sword", 67.5, -22.5)
    plant.arch((-1.7, 2.1, 1.26), SOUTH, 7.75, 4.86, "jade/blade", 45, -22.5)
    plant.leaf((1.35, 0.9, 0.56), SOUTH, 8.07, 5.28, "lime/sword", 45)
    plant.arch((-0.36, 1.4, -1.84), WEST, 8.57, 5.78, "jade/blade", 45, -22.5)


def coffee(plant: Plant) -> None:
    """水平分枝上对生深绿色的厚叶，叶腋间紧贴几簇深浅不同的咖啡樱桃。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    crown = plant.stem(ROOT, 11.55, 1.03, "wood")
    # 节间的红果紧贴木质枝，近株心的一粒仍呈橙红色。对生叶片弯向侧下方。
    for direction, level, reach in ((EAST, 3.55, 4.37), (WEST, 5.26, 4.53), (SOUTH, 7.35, 3.85)):
        side = (direction + 1) % 4
        branch = plant.branch((0, level, 0), direction, reach, 0.78, "wood", 22.5)
        plant.arch(branch, side, 6.19, 5.72, "pine/oval", 45, -45)
        plant.arch(branch, (side + 2) % 4, 5.69, 5.35, "jade/oval", 45, -22.5, mirror=True)
        plant.leaf(branch, direction, 4.41, 5.22, "pine/oval", 45)
        for along, across, y, size, color in (
            (-2.65, 0.76, -1.77, 1.61, "ruby"),
            (-1.09, 1.04, -1.28, 1.67, "coral"),
            (-1.63, -0.77, -1.45, 1.81, "ruby"),
            (-0.13, -0.23, -2.17, 1.68, "ruby"),
        ):
            joint = offset(branch, direction, along, y)
            plant.box(offset(joint, side, across), size, size * 1.09, f"{color}/berry")
    back = plant.branch((0, 6.14, 0), NORTH, 3.87, 0.69, "stem")
    plant.arch(back, WEST, 7.45, 6.06, "pine/oval", 45, -22.5)
    plant.arch(back, EAST, 7.75, 5.85, "jade/oval", 45, -45)
    plant.leaf(back, NORTH, 4.55, 4.7, "spring/oval", 45)
    plant.arch(crown, EAST, 7.6, 5.78, "jade/oval", 45, -22.5)
    plant.arch(crown, WEST, 7.04, 6.1, "pine/oval", 45, -22.5)
    plant.leaf(crown, SOUTH, 5.45, 5.28, "spring/oval", 45)
    plant.leaf(crown, NORTH, 4.5, 4.35, "lime/oval", 67.5)


def tea(plant: Plant) -> None:
    """野茶树的深绿叶幕托着一芽两叶，细锯齿的叶腋夹有白花。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    top = plant.stem(ROOT, 8.63, 1.27, "wood")
    # 外层老叶横展成矮灌丛，让新梢在投影上始终高出树冠。
    for direction, height, spread in (
        (WEST, 2.92, 3.98),
        (SOUTH, 1.84, 3.62),
        (NORTH, 3.82, 4.1),
        (EAST, 3.39, 3.77),
    ):
        end = plant.branch((0, height, 0), direction, spread, 0.76 if direction == EAST else 0.72, "wood")
        side = (direction + 1) % 4
        plant.arch(end, side, 6.63, 5.33, "pine/serrated", 22.5, -45, mirror=True)
        plant.leaf(end, direction, 5.16, 4.8, "jade/serrated", 45)
        plant.leaf(end, (side + 2) % 4, 5.62, 4.96, "pine/serrated", 22.5)
        # 前枝开花，后侧与右侧保留提亮叶丛边缘的嫩叶。
        if direction == SOUTH:
            bud = plant.branch(end, WEST, 2.26, 0.5, "stem", 45)
            plant.flower(offset(bud, SOUTH, 0.47), "ivory", 1.45)
        else:
            plant.leaf(end, side, 5.82, 4.55, "spring/serrated", 45)
    plant.arch(top, SOUTH, 7.14, 5.28, "jade/serrated", 45, -22.5)
    plant.arch(top, NORTH, 6.92, 4.7, "jade/serrated", 45, -22.5)
    shoot = plant.stem(top, 2.12, 0.71, "spring")
    plant.leaf(shoot, EAST, 5.37, 4.4, "lime/serrated", 45)
    plant.leaf(shoot, WEST, 5.46, 4.15, "spring/serrated", 45)
    plant.leaf(shoot, NORTH, 4.91, 3.5, "light/agave", 67.5)
    plant.leaf((0, 3.29, 0), WEST, 6.1, 5.35, "pine/serrated", 22.5)
    plant.leaf((0, 2.32, 0), EAST, 6.9, 4.95, "jade/serrated", 22.5)


def cinnamon(plant: Plant) -> None:
    """突出带纵纹的红棕树皮，宽披针叶有三条叶脉，铜红色嫩梢直立。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    fork = plant.stem(ROOT, 5.22, 2.0, "russet")
    shaft = plant.branch(fork, WEST, 1.43, 1.72, "wood", 67.5)
    top = plant.stem(shaft, 3.17, 1.26, "russet")
    # 左右枝从树弯两侧长出，高度错开，保留能辨认树皮的正面。
    for start, direction, reach in (((0, 3.27, 0), SOUTH, 3.86), (fork, EAST, 3.74), (shaft, WEST, 2.83)):
        elbow = plant.branch(start, direction, reach, 0.98, "russet", 45 if direction != WEST else 22.5)
        side = (direction + 1) % 4
        plant.arch(elbow, side, 6.94, 4.67, "pine/veins", 22.5, -22.5, mirror=True)
        plant.arch(elbow, (side + 2) % 4, 7.63, 4.51, "jade/veins", 45, -22.5)
        plant.leaf(elbow, direction, 4.64, 4.87, "spring/veins", 45)
        plant.leaf(elbow, side, 5.15, 4.1, "jade/veins", 45)
    plant.arch(top, WEST, 6.9, 4.6, "jade/veins", 45, 0)
    plant.arch(top, NORTH, 7.64, 4.75, "spring/veins", 45, -22.5)
    plant.arch(top, EAST, 7.34, 4.46, "jade/veins", 22.5, -22.5)
    plant.leaf(top, SOUTH, 4.33, 4.1, "russet/veins", 67.5)
    plant.leaf(top, EAST, 5.31, 4.4, "russet/veins", 45)
    knot = plant.branch((0, 2.24, 0), NORTH, 4.29, 1.1, "wood")
    plant.leaf(knot, WEST, 6.35, 4.64, "pine/veins", 22.5)
    plant.leaf(knot, EAST, 5.78, 4.8, "jade/veins", 45)
    plant.leaf(knot, NORTH, 4.43, 4.15, "spring/veins", 45)


def hibiscus(plant: Plant) -> None:
    """用五片向外翻卷的大花瓣围住深色花喉，金色蕊柱斜伸出花冠。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    shoulder = plant.stem(ROOT, 8.79, 1.11, "wood")
    throat = plant.branch(shoulder, SOUTH, 1.86, 1.02, "stem")
    plant.box(offset(throat, NORTH, 0, -0.36), 2.79, 1.41, "wine/skin", 2.57)
    # 上方两瓣分向左右卷曲，错开叶柄和仰角，让交叠处也能看见深色花喉。
    for side, height, tilt in ((EAST, 0.05, 67.5), (WEST, 0.31, 90)):
        base = offset(throat, side, 1.23, height)
        plant.arch(base, NORTH, 5.44, 5.25, "coral/petal", tilt, 45, mirror=side == EAST)
        edge = offset(throat, side, 0.48, height + 0.13)
        plant.arch(edge, side, 5.25, 6.32, "pink/petal", 22.5, -22.5)
    plant.arch(throat, SOUTH, 5.91, 6.74, "coral/petal", 0, -45)
    stamen = plant.branch(offset(throat, SOUTH, 0, 0.49), SOUTH, 3.32, 0.64, "gold", 45)
    plant.box(offset(stamen, SOUTH, 0, -0.35), 1.47, 1.46, "sun/grain", 1.33)
    plant.box(offset(stamen, EAST, 0.48, -0.83), 1.44, 0.75, "gold/grain", 0.94)
    # 低处保留一枚未开的尖花蕾，另一面用较暗的锯齿叶填满灌丛。
    for direction, level, reach in ((EAST, 2.29, 3.94), (WEST, 3.91, 4.31), (NORTH, 4.38, 3.74)):
        tip = plant.branch((0, level, 0), direction, reach, 0.77, "stem")
        side = (direction + 1) % 4
        plant.arch(tip, side, 6.47, 5.3, "pine/serrated", 22.5, -22.5)
        plant.leaf(tip, direction, 4.83, 4.54, "spring/serrated", 45)
        plant.leaf(tip, (side + 2) % 4, 6.23, 5.13, "jade/serrated", 45)
        if direction == EAST:
            bud = plant.branch(tip, NORTH, 2.95, 0.61, "stem", 22.5)
            plant.box(bud, 1.81, 0.94, "jade/ribs")
            plant.box(offset(bud, NORTH, 0, 0.94), 1.69, 2.14, "coral/ribs")
            plant.box(offset(bud, NORTH, 0, 3.08), 1.01, 0.8, "pink/skin", top="coral")
    plant.arch((0, 2.16, 0), SOUTH, 8.39, 5.3, "jade/serrated", 45, -22.5)
    plant.leaf((0, 1.38, 0), NORTH, 6.34, 5.1, "pine/serrated", 22.5)


def _boll(plant: Plant, base, size: float, direction: int) -> None:
    """从裂开的褐色外壳里挤出四团白色棉絮。

    Args:
        plant: 使用野生材质图集的非空植株。
        base: 棉铃下方的非空花托位置，单位为 1/16 格。
        size: 正缩放系数，1 对应棉铃约 4/16 格宽。
        direction: 朝向枝条外侧的方向，取 DIRECTIONS 中的值。
    """
    plant.box(base, 2.85 * size, 1.16 * size, "wood/matte", 2.48 * size)
    # 侧瓣围绕托座错开。顶部棉絮较亮，蓬松边缘下露出两片棉壳。
    for side in ((direction + 1) % 4, (direction - 1) % 4):
        plant.leaf(base, side, 3.22 * size, 2.47 * size, "wood/agave", 45)
    for across, along, y, width, height in (
        (-1.08, -0.36, 0.95, 2.33, 2.21),
        (0.97, -0.23, 0.62, 2.48, 2.43),
        (0.21, 1.05, 0.89, 2.35, 2.22),
        (-0.05, 0.14, 2.18, 2.44, 1.89),
    ):
        center = offset(offset(base, direction, along * size, y * size), (direction + 1) % 4, across * size)
        plant.box(center, width * size, height * size, "snow/fuzz")


def cotton(plant: Plant) -> None:
    """三枚错落的白色棉铃从分叉短枝和掌状裂叶之间露出。

    Args:
        plant: 使用野生材质图集的非空植株。
    """
    crown = plant.stem(ROOT, 10.98, 1.18, "wood")
    _boll(plant, crown, 1.1, NORTH)
    # 两侧棉铃的着生高度不同，从侧面望去也能看见三枚棉铃。
    for direction, level, reach, size in ((EAST, 2.12, 4.78, 0.94), (WEST, 4.4, 4.15, 1.01)):
        joint = plant.branch((0, level, 0), direction, reach, 0.82, "wood")
        _boll(plant, joint, size, direction)
        side = (direction + 1) % 4
        plant.arch(joint, side, 7.33, 5.94, "jade/lobe", 22.5, -45)
        plant.leaf(joint, (side + 2) % 4, 6.07, 5.64, "spring/lobe", 22.5)
    plant.arch((0, 6.61, 0), NORTH, 8.81, 6.34, "spring/lobe", 45, 0)
    plant.arch((0, 8.45, 0), SOUTH, 7.68, 5.67, "jade/lobe", 45, -22.5)
    plant.arch((0, 3.33, 0), SOUTH, 8.15, 5.95, "spring/lobe", 45, -22.5)
    plant.leaf((0, 1.45, 0), WEST, 6.8, 5.65, "pine/lobe", 22.5)
    plant.leaf((0, 1.89, 0), NORTH, 7.49, 6.15, "jade/lobe", 22.5)
    plant.leaf((0, 2.09, 0), EAST, 6.39, 5.76, "spring/lobe", 22.5)


# 以注册表中可收获部分的词根映射到整株模型。
SPECIAL = {
    "lotus_root": lotus_root,
    "corn": corn,
    "coffee": coffee,
    "tea": tea,
    "cinnamon": cinnamon,
    "hibiscus": hibiscus,
    "millet": millet,
    "cotton": cotton,
}
