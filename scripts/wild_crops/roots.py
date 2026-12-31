"""野生根茎作物。保留露土的根肩、鳞茎和珠芽，叶柄从各自的根颈展开。"""

from plant import EAST, NORTH, ROOT, SOUTH, WEST, Plant, lean, offset


def _white_radish(plant: Plant) -> None:
    """让乳白长根露出土面，细横纹留在根侧，上方抽出羽裂长叶。

    Args:
        plant: 待填充的非空白萝卜模型。
    """
    # 以根颈作固定点让长根斜向地下，根尾水平着地，侧面纹路跟随同一转轴。
    shoulder = (0, 5.82, 0)
    tilt = lean(shoulder, EAST, 22.5)
    plant.box((-1.81, 0, 0), 2.54, 2.09, "ivory/matte", 2.51)
    plant.box((0, 0.98, 0), 3.55, 4.22, "ivory", 3.35, rotation=tilt)
    plant.box((0, 5.2, 0), 3.08, 0.62, "ivory/matte", 2.94, top="silver", rotation=tilt)
    # 横纹压进表皮，只露两三段短弧，避免在根身围出整圈条纹。
    plant.box((-0.4, 2.3, 1.67), 1.64, 0.22, "cream/matte", 0.16, rotation=tilt)
    plant.box((1.77, 3.45, -0.12), 0.14, 0.17, "cream/matte", 1.38, rotation=tilt)
    plant.box((-0.74, 4.07, -1.67), 1.13, 0.16, "cream/matte", 0.14, rotation=tilt)
    crown = plant.stem((0, 5.54, 0), 1.63, 1.16, "silver")
    # 外圈叶脉从根肩斜伸，叶尖短促回折，避免正面被大叶遮住根身。
    for direction, reach, length, tip in (
        (EAST, 1.18, 8.16, -45),
        (SOUTH, 0.91, 7.57, -45),
        (WEST, 1.34, 7.6, 0),
        (NORTH, 1.08, 8.09, -22.5),
    ):
        start = offset((0, 5.32, 0), (direction + 1) % 4, -0.69)
        joint = plant.branch(start, direction, reach, 0.57, "spring", 45)
        plant.arch(joint, direction, length, 6.35, "spring/oak", 67.5, tip, mirror=direction in (EAST, NORTH))
    plant.arch((-0.8, 5.79, 0.92), WEST, 7.14, 4.85, "jade/oak", 45, -22.5)
    plant.leaf((0.41, 5.46, 0.79), SOUTH, 6.45, 5.6, "jade/oak", 45)
    # 里层的长叶偏向背面，侧面也能看清叶片之间的空隙。
    plant.arch(crown, NORTH, 8.82, 5.32, "lime/oak", 67.5, 45)
    plant.leaf((-0.5, 6.54, -0.25), WEST, 7.27, 5.1, "spring/oak", 67.5, mirror=True)
    plant.leaf((0.29, 6.86, 0.2), SOUTH, 6.11, 5.64, "lime/oak", 67.5)
    plant.leaf((0.19, 6.63, 0.28), EAST, 7.73, 4.9, "spring/oak", 45, mirror=True)


def _green_radish(plant: Plant) -> None:
    """让浅色根身逐级转青，深绿的直立叶丛偏侧挑出一支白花。

    Args:
        plant: 待填充的非空青萝卜模型。
    """
    plant.box(ROOT, 3.12, 0.72, "ivory/matte", 3.02)
    plant.box((0, 0.72, 0), 3.85, 1.49, "silver", 3.74)
    plant.box((0, 2.21, 0), 4.18, 2.17, "spring/matte", 3.91)
    plant.box((0, 4.38, 0), 3.34, 0.56, "jade/matte", 3.22)
    tip = plant.stem((0, 4.94, 0), 4.85, 1.08, "jade")
    # 下层老叶横向避开花梗，在背光侧留出饱和的冷绿。
    for direction, length, side in (
        (SOUTH, 7.15, 0.39),
        (WEST, 8.85, 0.61),
        (NORTH, 8.2, -0.49),
        (EAST, 7.7, -0.73),
    ):
        point = offset((0, 4.65, 0), (direction + 1) % 4, side)
        plant.arch(point, direction, length, 5.85, "pine/oak", 45, -22.5, mirror=side < 0)
    # 直立叶片在中段收窄，叶尖折向两侧，露出叶腋与花芽。
    plant.arch((0.22, 6.52, -0.35), EAST, 9.42, 5.57, "jade/ribbed", 67.5, 22.5)
    plant.arch((-0.4, 6.11, 0.25), WEST, 8.1, 5.67, "jade/ribbed", 67.5, 0, mirror=True)
    plant.arch((0.49, 6.83, 0.2), SOUTH, 8.06, 5.03, "jade/oak", 67.5, 22.5)
    plant.leaf((0, 7.76, -0.26), NORTH, 7.47, 4.85, "spring/oak", 67.5, mirror=True)
    stalk = plant.branch(tip, WEST, 1.66, 0.47, "stem", 67.5)
    bud = plant.branch(stalk, NORTH, 0.99, 0.32, "stem", 45)
    plant.flower(stalk, "ivory", 0.97)
    plant.box(bud, 0.72, 0.92, "ivory")


def _red_radish(plant: Plant) -> None:
    """用收尖的乳白根尾托起红色短球根，红叶柄顶端的老叶向下折回。

    Args:
        plant: 待填充的非空红萝卜模型。
    """
    plant.box(ROOT, 2.92, 0.55, "ivory", 2.74)
    plant.box((0, 0.55, 0), 3.62, 3.3, "coral/matte", 3.44)
    # 两个正交的红色鼓腹保留圆肩的阶梯，侧面错开高度，避免根顶重叠。
    plant.box((0, 1.12, 0), 5.48, 2.26, "coral", 3.18)
    plant.box((0, 1.02, 0), 3.27, 2.38, "coral", 5.26)
    plant.box((0, 3.85, 0), 2.6, 0.28, "coral/matte", 2.54)
    crown = plant.stem((0, 4.13, 0), 1.69, 0.95, "rose")
    # 叶柄高低随根肩错开，正面一片短叶让出球根，背面长叶抬高轮廓。
    for direction, reach, length, width, angle in (
        (EAST, 0.93, 7.9, 5.65, 45),
        (SOUTH, 0.65, 6.9, 5.85, 22.5),
        (WEST, 0.78, 8.15, 6.2, 22.5),
        (NORTH, 1.12, 7.65, 5.95, 45),
    ):
        start = offset((0, 3.87, 0), (direction + 1) % 4, 0.8)
        petiole = plant.branch(start, direction, reach, 0.59, "rose", 67.5)
        plant.arch(petiole, direction, length, width, "jade/spade", angle, -45, mirror=direction in (NORTH, WEST))
    # 嫩叶尚未下垂，黄绿色叶尖围住中央的浅色芽心。
    plant.arch(crown, NORTH, 6.75, 5.2, "spring/oak", 67.5, 22.5)
    plant.arch((0.15, 5.47, 0.38), EAST, 7.1, 5.3, "spring/oak", 67.5, 22.5)
    plant.arch((-0.34, 5.6, 0.05), WEST, 6.65, 5.1, "spring/oak", 67.5, 0, mirror=True)
    plant.leaf((0.36, 5.55, 0), SOUTH, 5.9, 4.65, "lime/oak", 67.5, mirror=True)


def _turnip(plant: Plant) -> None:
    """把紫白扁根留在低处，厚叶柄顶着四面摊开的宽裂叶。

    Args:
        plant: 待填充的非空芜菁模型。
    """
    plant.box(ROOT, 3.42, 0.59, "ivory/matte", 3.56)
    plant.box((0, 0.59, 0), 4.87, 1.2, "ivory", 4.49)
    plant.box((0, 1.79, 0), 5.14, 1.32, "lilac", 4.8)
    # 紫色表皮沿两侧下探，留住正面白色的根腹，浅色肩部在叶柄周围向上收口。
    plant.box((0, 1.47, 0), 6.39, 1.32, "lilac", 3.54)
    plant.box((0, 1.25, 0), 3.68, 0.78, "ivory", 5.82)
    plant.box((0, 2.03, 0), 3.71, 0.77, "lilac", 5.86)
    plant.box((0, 3.11, 0), 3.91, 0.66, "lilac", 3.72)
    crown = plant.stem((0, 3.77, 0), 1.78, 1.34, "olive")
    # 长叶柄在根肩两侧扇形张开。叶缘钝圆，在较短的根身上方留出一圈空隙。
    for direction, reach, length, slope in (
        (EAST, 1.48, 7.17, 45),
        (SOUTH, 1.31, 6.46, 45),
        (WEST, 1.86, 7.58, 67.5),
        (NORTH, 1.58, 7.21, 67.5),
    ):
        start = offset((0, 3.61, 0), (direction + 1) % 4, 0.76)
        joint = plant.branch(start, direction, reach, 0.83, "olive", 45)
        plant.arch(joint, direction, length, 6.31, "olive/ribbed", slope, -22.5, mirror=direction in (WEST, SOUTH))
    # 内叶朝上卷出，侧面能看见最先长出的两枚幼叶。
    plant.arch(crown, SOUTH, 6.28, 5.11, "lime/ribbed", 67.5, 22.5, mirror=True)
    plant.arch((0.51, 5.15, -0.46), EAST, 7.47, 5.85, "lime/ribbed", 67.5, 45)
    plant.leaf((-0.37, 4.9, 0.19), WEST, 6.81, 5.86, "lime/oak", 67.5)
    plant.leaf((0.16, 5.09, -0.28), NORTH, 5.65, 5.29, "spring/oak", 45, mirror=True)


def _yam(plant: Plant) -> None:
    """沿着绕回株心的细藤分布心形叶，在叶腋下垂出两粒棕色珠芽。

    Args:
        plant: 待填充的非空山药模型。
    """
    plant.box(ROOT, 2.84, 1.21, "wood/spots", 2.53)
    plant.box((-0.16, 1.21, 0.08), 1.71, 0.59, "wood/spots", 1.63, top="cream")
    plant.box((-1.34, 0, 0.46), 1.65, 0.82, "wood/spots", 1.64)
    # 藤蔓围着株心转过四个方向。相邻节段共享端点，无需人为搭架。
    base = plant.stem((0, 1.8, 0), 0.82, 0.92, "stem")
    low = plant.branch(base, EAST, 1.14, 0.84, "stem", 67.5)
    elbow = plant.branch(low, NORTH, 0.98, 0.81, "jade", 67.5)
    high = plant.branch(elbow, WEST, 1.42, 0.74, "jade", 67.5)
    tip = plant.branch(high, SOUTH, 0.87, 0.55, "spring", 67.5)
    # 近地叶色深、跨度大。中层一叶向镜头前方下垂，后方留出透光的缺口。
    side = plant.branch(base, WEST, 1.4, 0.53, "stem", 45)
    plant.arch(side, WEST, 7.02, 6.8, "jade/heart", 45, -22.5)
    plant.leaf(side, NORTH, 5.14, 4.7, "jade/heart", 22.5)
    plant.leaf(side, SOUTH, 5.32, 4.45, "spring/heart", 22.5, mirror=True)
    plant.arch(low, EAST, 7.33, 6.28, "spring/heart", 45, -45, mirror=True)
    front = plant.branch(elbow, SOUTH, 2.03, 0.54, "jade", 22.5)
    plant.arch(front, SOUTH, 6.04, 5.68, "spring/heart", 22.5, -45)
    plant.arch(elbow, NORTH, 6.5, 6.75, "spring/heart", 45, -22.5, mirror=True)
    # 珠芽在枝节的下方，只让一侧露出叶缘，和脚下的块根分开。
    plant.box((1.85, 4.28, 0.19), 1.71, 1.63, "wood/spots", 1.69)
    plant.box((2.27, 7.44, 0.74), 1.46, 1.39, "wood/spots", 1.27)
    plant.arch(high, WEST, 7.04, 6.23, "lime/heart", 45, -22.5, mirror=True)
    plant.arch(high, EAST, 5.92, 5.64, "spring/heart", 45, -22.5)
    plant.leaf(tip, SOUTH, 4.58, 4.81, "lime/heart", 22.5)
    plant.leaf(tip, EAST, 3.68, 3.69, "spring/heart", 45)


def _ube(plant: Plant) -> None:
    """在露土的紫色块根两侧伸出低蔓，心形叶间开出一朵淡紫色漏斗花。

    Args:
        plant: 待填充的非空紫薯模型。
    """
    plant.box((-0.79, 0, 0.09), 4.14, 1.93, "plum", 3.01)
    # 较短的一节斜埋在大薯的侧后方，只让远端根角接近地表。
    tail = (1.66, 0.55, -0.7)
    plant.box(tail, 2.86, 1.43, "aubergine", 2.75, rotation=lean(tail, EAST, 22.5))
    # 两条侧蔓贴着根肩向外铺开，转过一个节再托起叶片。
    origin = (0.19, 1.78, 0.08)
    east = plant.branch(origin, EAST, 3.04, 0.7, "jade", 22.5)
    east_tip = plant.branch(east, SOUTH, 2.05, 0.59, "jade", 22.5)
    west = plant.branch((-0.86, 1.89, 0.42), WEST, 2.12, 0.77, "pine", 45)
    plant.leaf(east, NORTH, 6.12, 5.9, "jade/heart", 45, mirror=True)
    plant.leaf(east_tip, EAST, 4.51, 4.85, "pine/heart", 22.5)
    plant.arch(east_tip, SOUTH, 5.94, 4.96, "jade/heart", 45, -45)
    plant.arch(west, WEST, 5.77, 5.9, "pine/heart", 45, -22.5, mirror=True)
    plant.arch(west, SOUTH, 6.72, 6.41, "jade/heart", 45, -45)
    # 最高的几片叶留在后方，托住花朵的暗面，前方留空以便看见紫色薯皮。
    back = plant.branch(origin, NORTH, 2.18, 0.79, "pine", 67.5)
    plant.arch(back, NORTH, 6.56, 6.14, "jade/heart", 67.5, 0)
    plant.leaf(back, EAST, 5.61, 5.51, "spring/heart", 45)
    plant.leaf(back, WEST, 6.07, 5.76, "jade/heart", 22.5, mirror=True)
    stem = plant.branch(west, NORTH, 2.46, 0.51, "jade", 67.5)
    center = plant.stem(stem, 0.89, 1.08, "wine")
    # 四片喇叭形花瓣底部相接，越过花喉后向外翻，显露玫红色的中心。
    plant.box(center, 1.75, 0.86, "pink", 1.68, top="rose")
    for direction, length in ((EAST, 2.54), (SOUTH, 2.98), (WEST, 2.72), (NORTH, 2.87)):
        start = offset(center, direction, 0.43, 0.16)
        plant.arch(start, direction, length, 3.7, "lilac/petal", 45, 0, mirror=direction in (NORTH, EAST))
    plant.box(offset(center, EAST, 0, 0.86), 0.79, 0.64, "ivory")


def _garlic(plant: Plant) -> None:
    """在蓝绿带叶中间挑出弯曲的蒜薹，根部露出高低不同的乳白蒜瓣。

    Args:
        plant: 待填充的非空大蒜模型。
    """
    plant.box(ROOT, 3.55, 0.59, "cream/matte", 3.61)
    plant.box((0, 0.59, 0), 3.37, 2.58, "ivory", 3.17)
    # 鳞茎周围四瓣向外鼓起，用各自的亮面和凹缝保留蒜瓣轮廓。
    plant.box((1.65, 0.28, 0.14), 1.65, 2.26, "ivory", 2.49)
    plant.box((-1.56, 0.33, -0.06), 1.87, 2.5, "ivory", 2.36)
    plant.box((-0.16, 0.24, 1.53), 2.11, 2.42, "ivory", 1.75)
    plant.box((0.05, 0.38, -1.59), 2.38, 2.31, "ivory", 1.48)
    neck = plant.stem((0, 3.17, 0), 1.68, 1.75, "silver")
    # 外叶在叶鞘两侧低垂，靠近蒜薹的内叶保留更长的直立段。
    for direction, length, bend in (
        (EAST, 10.54, -22.5),
        (SOUTH, 9.7, -45),
        (WEST, 11.74, -45),
        (NORTH, 10.97, -22.5),
    ):
        start = offset((0, 3.75, 0), (direction + 1) % 4, 0.61)
        plant.arch(start, direction, length, 5.15, "blue/agave", 67.5, bend, mirror=direction in (WEST, SOUTH))
    plant.arch((-0.58, 4.18, 0.17), WEST, 12.69, 4.61, "mint/sword", 90, 22.5)
    plant.arch((0.16, 4.34, -0.57), NORTH, 11.82, 4.27, "jade/sword", 90, 0, mirror=True)
    plant.leaf((0.35, 4.55, 0.4), SOUTH, 9.74, 4.13, "mint/sword", 67.5)
    plant.arch((0.44, 4.16, -0.33), EAST, 10.84, 4.71, "jade/sword", 67.5, 22.5, mirror=True)
    plant.leaf((-0.45, 4.37, 0.37), WEST, 7.73, 4.5, "mint/sword", 67.5)
    # 蒜薹先偏向一侧，顶部弯回并垂下一枚尚未张开的浅色花苞。
    rise = plant.stem(neck, 6.1, 0.57, "jade")
    shoulder = plant.branch(rise, EAST, 1.67, 0.55, "jade", 67.5)
    arc = plant.branch(shoulder, EAST, 1.91, 0.52, "spring", 0)
    hook = plant.branch(arc, EAST, 1.12, 0.48, "spring", -45)
    curl = lean(hook, EAST, 22.5)
    plant.box(offset(hook, EAST, 0, -1.48), 1.12, 1.64, "silver", 1.07, top="spring", rotation=curl)
    plant.box(offset(hook, EAST, 0, -2.06), 0.74, 0.58, "ivory", 0.72, rotation=curl)


def _leek(plant: Plant) -> None:
    """一束浅白叶鞘逐层过渡到黄绿的宽叶扇，外层长叶自然弯折。

    Args:
        plant: 待填充的非空韭葱模型。
    """
    plant.box(ROOT, 2.78, 0.77, "ivory/matte", 2.36)
    plant.box((0, 0.77, 0), 2.52, 3.52, "ivory/stalk", 2.07, top="silver")
    plant.box((0, 4.29, 0), 2.83, 2.08, "silver/stalk", 2.13, top="spring")
    # 宽扁叶鞘呈两列交错，叶尖张开，老叶向两旁披垂。
    for direction, side, length, tip in (
        (EAST, 0.52, 10.62, -45),
        (WEST, -0.45, 10.11, -22.5),
    ):
        start = offset((0, 3.88, side), direction, 0.88)
        plant.arch(start, direction, length, 6.44, "jade/agave", 67.5, tip, mirror=direction == WEST)
        # 内侧叶片从与外叶相反的深度展开，打破沿同一条线重叠的扇骨。
        inner = offset((0, 5.47, -side), direction, 0.57)
        plant.arch(inner, direction, length + 0.53, 7.21, "spring/agave", 67.5, 45, mirror=direction == EAST)
    # 侧面补足叶鞘的收口，窄心叶与外扇之间留下透光的折线。
    plant.arch((0.14, 4.19, 0.85), SOUTH, 9.49, 6.05, "jade/agave", 67.5, 0)
    plant.arch((-0.26, 4.04, -0.92), NORTH, 8.86, 5.76, "jade/agave", 67.5, -22.5, mirror=True)
    plant.arch((-0.48, 6.25, 0.28), WEST, 9.47, 5.48, "lime/agave", 90, 45)
    plant.leaf((0.33, 6.22, -0.41), EAST, 9.95, 5.62, "spring/agave", 67.5, mirror=True)
    plant.leaf((0.07, 6.35, 0.52), SOUTH, 8.39, 4.33, "lime/agave", 67.5)


def _ginger(plant: Plant) -> None:
    """姜黄横根的指节抽出三束高低错落的假茎，窄披针叶分列两侧。

    Args:
        plant: 待填充的非空生姜模型。
    """
    # 土面只露出几段肥厚的根茎。每个指节都连向根心，芽点排在朝光的凸起处。
    plant.box(ROOT, 3.57, 1.87, "straw/ribs", 2.52, top="sun")
    plant.box((-2.19, 0, 0.53), 2.07, 1.47, "gold", 2.27, top="sun")
    plant.box((1.96, 0, -0.71), 2.36, 1.52, "gold", 2.33, top="sun")
    plant.box((0.28, 0, 1.36), 1.87, 1.23, "straw/ribs", 1.64, top="sun")
    plant.box((0.27, 1.23, 1.73), 1.02, 0.48, "sun/matte", 0.86)
    # 主轴叶片从左下向右上逐节交替，顶部两片尚未完全张开。
    top = plant.stem((0, 1.87, 0), 9.53, 0.86, "olive")
    plant.leaf((0, 2.67, 0), EAST, 4.75, 5.87, "olive/blade", 45)
    for direction, height, length, bend in (
        (SOUTH, 4.25, 7.68, -22.5),
        (WEST, 5.86, 8.25, 0),
        (NORTH, 7.09, 7.72, 0),
        (EAST, 8.53, 7.4, 22.5),
        (WEST, 10.12, 6.51, 22.5),
    ):
        plant.arch((0, height, 0), direction, length, 5.16, "olive/blade", 45, bend, mirror=direction == WEST)
    plant.leaf(top, NORTH, 4.72, 4.42, "lime/blade", 67.5)
    plant.leaf(top, EAST, 4.84, 4.14, "lime/blade", 45, mirror=True)
    # 侧芽稍向外倾，长叶从不同高度伸向两边，根部留白能看见姜块的分叉。
    left = plant.branch((-2.11, 1.36, 0.55), WEST, 1.51, 0.7, "olive", 67.5)
    plant.leaf(left, WEST, 5.62, 4.94, "spring/blade", 45)
    plant.arch(left, SOUTH, 6.24, 4.85, "spring/blade", 67.5, 22.5, mirror=True)
    plant.leaf(left, NORTH, 5.19, 3.66, "lime/blade", 67.5)
    right = plant.branch((2.07, 1.44, -0.71), EAST, 1.22, 0.76, "olive", 67.5)
    shoot = plant.stem(right, 1.65, 0.63, "spring")
    plant.leaf(right, NORTH, 5.75, 5.17, "spring/blade", 45)
    plant.arch(shoot, EAST, 6.71, 4.99, "spring/blade", 67.5, 45)
    plant.leaf(shoot, SOUTH, 5.05, 4.42, "lime/blade", 45, mirror=True)


def _cassava(plant: Plant) -> None:
    """从赤褐色锥根抽出带节木茎，在长叶柄的末端张开掌状裂叶。

    Args:
        plant: 待填充的非空木薯模型。
    """
    plant.box(ROOT, 2.47, 2.46, "wood/bark", 2.21)
    # 木薯块根围着株心斜伸，细端触地，靠近茎的肩部渐宽。
    for direction, reach, side, height in (
        (WEST, 2.63, -0.41, 0.78),
        (SOUTH, 2.02, -0.32, 0.87),
        (EAST, 2.38, -0.49, 0.82),
    ):
        base = offset(offset(ROOT, direction, reach), (direction + 1) % 4, side)
        plant.box(base, 1.34, height + 0.35, "wood/bark", 1.48)
        plant.branch(offset(base, direction, 0, height), (direction + 2) % 4, reach - 0.38, 1.75, "wood", 45)
    tip = plant.stem((0, 2.46, 0), 8.51, 1.09, "wood")
    plant.box((0, 5.64, 0), 1.33, 0.43, "russet/bark", 1.24)
    plant.box((0, 9.53, 0), 1.32, 0.46, "russet/bark", 1.37)
    # 两片低位小叶从枝节直接张开，衬出下段被光照亮的树皮。
    plant.leaf((-0.25, 5.5, 0.4), SOUTH, 6.3, 6.1, "jade/palm", 22.5)
    plant.leaf((0.4, 6.21, -0.25), NORTH, 6.2, 5.9, "jade/palm", 45)
    # 三个叶柄伸向不同方位，每簇用一片主掌和两片侧掌错开，留出木茎轮廓。
    for direction, height, reach, slope in (
        (WEST, 5.83, 3.08, 22.5),
        (EAST, 7.56, 2.83, 45),
        (NORTH, 9.72, 2.24, 22.5),
    ):
        hand = plant.branch((0, height, 0), direction, reach, 0.64, "russet", slope)
        plant.arch(hand, direction, 5.18, 6.24, "spring/palm", 45, -45)
        plant.leaf(hand, (direction + 1) % 4, 4.22, 4.87, "jade/palm", 22.5)
        plant.leaf(hand, (direction - 1) % 4, 4.97, 4.65, "jade/palm", 45, mirror=True)
    # 株顶是刚舒展的嫩叶，明亮的叶脉与下层冷绿叶缘分开。
    plant.leaf(tip, SOUTH, 6.28, 6.71, "spring/palm", 45)
    plant.leaf(tip, WEST, 5.1, 5.54, "lime/palm", 67.5, mirror=True)
    plant.leaf(tip, EAST, 5.43, 5.95, "spring/palm", 45)


# 按注册词根查找建模函数，单格野生作物共用默认方块状态。
ROOTS = {
    "white_radish": _white_radish,
    "green_radish": _green_radish,
    "red_radish": _red_radish,
    "turnip": _turnip,
    "yam": _yam,
    "ube": _ube,
    "garlic": _garlic,
    "leek": _leek,
    "ginger": _ginger,
    "cassava": _cassava,
}
