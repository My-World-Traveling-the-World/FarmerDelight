"""野生瓜果和茄果。蔓生品种从地表自己分叉，保留花、卷须和下垂的果实。"""

from plant import EAST, NORTH, ROOT, SOUTH, WEST, Plant, offset


def _truss(plant: Plant, point, direction: int, scale: float) -> None:
    """让三颗番茄沿一条短穗错落着生，留出上方的星形绿蒂。

    Args:
        plant: 非空圣女果植株。
        point: 果梗上端的非空局部坐标，单位为 1/16 格。
        direction: 末端小果偏向的水平方向，取四个正方向之一。
        scale: 正缩放倍数，取 1 时大果约宽 3/16 格。
    """
    plant.hang(point, direction, 3.65 * scale, 0.53, "stem/stalk")
    # 顶部较亮的果子离叶片最近，另一边的红果落到两侧叶片之间。
    for index, (side, drop, diameter, color) in enumerate(
        ((-1.25, 0.04, 2.83, "ruby"), (1.18, 1.13, 2.62, "coral"), (-0.27, 2.99, 2.48, "ruby"))
    ):
        node = offset(point, direction, side * scale, -drop * scale)
        node = offset(node, (direction + 1) % 4, (index - 1) * 0.57 * scale)
        plant.hang(
            node, direction, diameter * 0.92 * scale, diameter * scale, f"{color}/berry", top=f"{color}/calyx"
        )


def cherry_tomato(plant: Plant) -> None:
    """用斜向分叉的细茎挑起两串圣女果，嫩梢顶端另开一朵小黄花。

    Args:
        plant: 使用野生图集的非空植株。
    """
    node = plant.stem(ROOT, 4.05, 1.07, "stem")
    back = plant.branch(node, NORTH, 1.77, 0.98, "stem", 67.5)
    tip = plant.stem(back, 3.35, 0.73, "jade")
    left = plant.branch(node, WEST, 3.72, 0.76)
    right = plant.branch(back, EAST, 3.51, 0.69)
    # 两串果子朝前后两侧垂下，从叶片之间留出通往地面的空隙。
    for joint, direction, reach, scale in ((left, SOUTH, 3.48, 1.0), (right, NORTH, 2.47, 0.9)):
        stalk = plant.branch(joint, direction, reach, 0.59, "stem", 0)
        _truss(plant, stalk, (direction + 1) % 4, scale)
        plant.arch(joint, (direction + 2) % 4, 7.3, 5.5, "spring/oak", 45, -22.5)
        plant.leaf(joint, (direction + 1) % 4, 5.3, 4.95, "jade/oak", 45)
        plant.leaf(joint, direction, 4.45, 4.3, "spring/sprig", 67.5)
    plant.leaf(tip, NORTH, 6.13, 5.35, "spring/oak", 22.5, mirror=True)
    plant.leaf(tip, WEST, 5.5, 5.2, "lime/oak", 45)
    plant.arch(tip, SOUTH, 6.4, 5.9, "jade/oak", 45, 0)
    plant.arch((0, 2.24, 0), EAST, 7.9, 5.25, "jade/oak", 45, -22.5)
    plant.leaf((0, 2.94, 0), SOUTH, 6.43, 5.68, "spring/oak", 45)
    plant.leaf(back, EAST, 6.35, 5.34, "spring/oak", 22.5)
    flower = plant.branch((0, 3.11, 0), SOUTH, 4.44, 0.53, "stem")
    plant.leaf(flower, EAST, 4.85, 4.43, "spring/oak", 22.5)
    plant.flower(flower, "sun", 0.8)


def _gourd(plant: Plant, point, direction: int, name: str, scale: float) -> None:
    """从相同的短瓜柄长出细刺、纵棱或瘤纹不同的三类瓜。

    Args:
        plant: 非空的野生瓜藤。
        point: 瓜柄的非空局部坐标，单位为 1/16 格。
        direction: 果尖偏向的水平方向，取四个正方向之一。
        name: 作物词根，限 cucumber、luffa 或 bitter_melon。
        scale: 正缩放倍数，1 为成熟大果。
    """
    start = plant.hang(point, direction, 0.93, 0.86, "stem/stalk")
    # 黄瓜短刺疏落，果尖尚存一小片花冠；丝瓜上窄下宽；苦瓜两端收尖。
    if name == "cucumber":
        shoulder = plant.hang(start, direction, 0.65 * scale, 1.93 * scale, "skin")
        belly = plant.hang(shoulder, direction, 5.25 * scale, 2.69 * scale, "skin/prickle")
        tip = plant.hang(belly, direction, 0.79 * scale, 1.89 * scale, "skin")
        plant.hang(tip, direction, 0.62 * scale, 0.9 * scale, "sun", 22.5)
    elif name == "luffa":
        neck = plant.hang(start, direction, 2.43 * scale, 1.54 * scale, "jade/ribs", 22.5)
        shoulder = plant.hang(neck, direction, 1.21 * scale, 2.1 * scale, "jade/ribs")
        body = plant.hang(shoulder, direction, 4.18 * scale, 2.85 * scale, "jade/ribs")
        plant.hang(body, direction, 0.84 * scale, 1.88 * scale, "jade/ribs")
    else:
        shoulder = plant.hang(start, direction, 1.21 * scale, 2.21 * scale, "lime/skin")
        belly = plant.hang(shoulder, direction, 4.3 * scale, 3.54 * scale, "lime/wart", depth=3.27 * scale)
        tip = plant.hang(belly, direction, 1.28 * scale, 2.46 * scale, "lime/wart")
        plant.hang(tip, direction, 0.92 * scale, 1.25 * scale, "lime/skin")
        # 主果侧缘多出两道凸起，阴影随视角变化，远看也能分辨瘤纹。
        if scale == 1:
            plant.hang(offset(shoulder, SOUTH, 1.58, -0.46), direction, 3.34, 1.05, "lime/wart", depth=0.84)
            plant.hang(offset(shoulder, WEST, 1.74, -0.91), direction, 2.55, 0.84, "lime/wart", depth=1.07)


def cucumber(plant: Plant) -> None:
    """让黄瓜顺着斜生主蔓向两侧垂落，留一枝黄花和卷须探出叶丛。

    Args:
        plant: 使用野生图集的非空植株。
    """
    root = plant.stem(ROOT, 4.68, 1.12, "jade")
    bent = plant.branch(root, WEST, 2.21, 0.98, "jade", 67.5)
    high = plant.branch(bent, SOUTH, 3.86, 0.77, "stem", 22.5)
    low = plant.branch(root, EAST, 4.0, 0.78, "jade")
    side = plant.branch(low, NORTH, 2.43, 0.65, "stem", 22.5)
    _gourd(plant, high, SOUTH, "cucumber", 1.0)
    _gourd(plant, side, EAST, "cucumber", 0.82)
    # 叶片分居果柄两侧，宽叶从下方托住侧蔓，最细的卷须伸向上方。
    plant.arch(bent, NORTH, 8.5, 6.55, "jade/spade", 45, 0)
    plant.leaf(bent, WEST, 6.5, 5.7, "pine/spade", 45)
    plant.leaf(high, WEST, 5.4, 5.45, "spring/spade", 45, mirror=True)
    plant.leaf(high, EAST, 4.27, 4.15, "lime/coil", 67.5)
    plant.arch(low, SOUTH, 6.98, 5.54, "jade/spade", 45, -22.5)
    plant.leaf(side, NORTH, 6.7, 5.85, "pine/spade", 45)
    plant.leaf(side, WEST, 6.48, 5.85, "spring/spade", 45, mirror=True)
    plant.arch((0, 1.27, 0), WEST, 8.5, 5.65, "jade/spade", 45, -22.5)
    plant.leaf((0, 2.1, 0), NORTH, 6.99, 6.02, "pine/spade", 45)
    plant.flower(plant.branch((0, 3.29, 0), SOUTH, 4.89, 0.62, "stem"), "sun", 1.13)


def luffa(plant: Plant) -> None:
    """较高的丝瓜藤以掌状叶和弯曲的细颈长果为主，卷须朝向侧面。

    Args:
        plant: 使用野生图集的非空植株。
    """
    shoot = plant.stem(ROOT, 7.15, 1.02, "stem")
    elbow = plant.branch(shoot, NORTH, 1.58, 0.86, "jade", 67.5)
    high = plant.branch(elbow, EAST, 3.89, 0.72, "stem", 22.5)
    front = plant.branch((0, 5.26, 0), SOUTH, 3.4, 0.73, "stem")
    low = plant.branch(front, WEST, 3.11, 0.63, "jade", 22.5)
    _gourd(plant, high, SOUTH, "luffa", 1)
    _gourd(plant, low, WEST, "luffa", 0.85)
    plant.arch(elbow, WEST, 8.5, 6.25, "jade/palm", 45, -22.5)
    plant.leaf(elbow, SOUTH, 6.58, 6.2, "spring/palm", 45)
    plant.leaf(elbow, NORTH, 5.73, 5.5, "lime/palm", 45)
    plant.arch(high, NORTH, 6.48, 5.86, "spring/palm", 45, 0)
    plant.leaf(high, EAST, 3.48, 4.15, "stem/coil", 67.5)
    plant.leaf(low, WEST, 5.7, 6.0, "spring/palm", 45)
    plant.leaf(low, NORTH, 6.19, 5.64, "jade/palm", 45, mirror=True)
    plant.leaf(front, SOUTH, 5.4, 4.85, "spring/palm", 45)
    plant.arch((0, 1.58, 0), NORTH, 8.55, 5.88, "pine/vine", 45, -22.5)
    plant.arch((0, 2.4, 0), WEST, 7.35, 5.55, "jade/palm", 45, 0)
    plant.flower(plant.branch(front, EAST, 3.6, 0.54), "sun", 1.25)


def bitter_melon(plant: Plant) -> None:
    """矮蔓横伸，宽肩尖尾的苦瓜在羽裂叶间露出两行亮黄绿色的瘤纹。

    Args:
        plant: 使用野生图集的非空植株。
    """
    crown = plant.stem(ROOT, 10.25, 1.09, "jade")
    left = plant.branch((0, 6.32, 0), WEST, 3.9, 0.83, "stem")
    right = plant.branch((0, 4.7, 0), EAST, 3.76, 0.81, "stem")
    high = plant.branch(left, SOUTH, 2.92, 0.67, "olive", 22.5)
    low = plant.branch(right, NORTH, 3.89, 0.73, "olive", 22.5)
    _gourd(plant, high, WEST, "bitter_melon", 1)
    _gourd(plant, low, NORTH, "bitter_melon", 0.77)
    plant.leaf(crown, NORTH, 7.25, 6.87, "olive/vine", 45)
    plant.arch(crown, SOUTH, 8.15, 6.78, "spring/vine", 45, -22.5)
    plant.leaf(crown, WEST, 5.86, 4.85, "stem/coil", 67.5)
    plant.leaf(left, WEST, 5.37, 5.7, "jade/palm", 45)
    plant.arch(left, NORTH, 7.59, 6.25, "spring/palm", 45, 0)
    plant.leaf(high, SOUTH, 5.22, 5.3, "olive/vine", 45)
    plant.arch(right, SOUTH, 7.32, 5.8, "jade/palm", 45, -22.5)
    plant.leaf(right, EAST, 5.55, 5.83, "olive/vine", 45, mirror=True)
    plant.leaf(low, WEST, 5.84, 5.73, "spring/vine", 45)
    plant.leaf((0, 1.99, 0), NORTH, 6.7, 5.55, "pine/vine", 22.5)
    plant.arch((0, 1.65, 0), SOUTH, 7.55, 5.85, "jade/vine", 45, 0)
    plant.flower(plant.branch(crown, EAST, 4.18, 0.6), "sun", 1.06)


def winter_melon(plant: Plant) -> None:
    """让厚实的冬瓜横卧在藤前，用灰绿蜡粉和贴地的卷须压低轮廓。

    Args:
        plant: 使用野生图集的非空植株。
    """
    stem = plant.stem((0.55, 0, -2.25), 5.6, 1.15, "jade")
    # 低蔓向左绕到瓜蒂，瓜身中段鼓起，两个端面收窄。
    elbow = plant.branch((0.55, 0.75, -2.25), WEST, 6.29, 0.79, "stem", 0)
    plant.branch(elbow, SOUTH, 4.2, 0.69, "stem", 22.5)
    plant.box((0, 0, 2.65), 7.25, 1.07, "wax/rind", 4.3)
    plant.box((0, 1.07, 2.65), 8.24, 3.95, "wax/rind", 6.23, top="wax/spots")
    plant.box((0, 5.02, 2.65), 7.05, 0.87, "wax/spots", 4.75, top="wax/spots")
    plant.box((-4.77, 1.41, 2.65), 1.3, 3.19, "wax/rind", 4.54)
    plant.box((4.72, 1.37, 2.65), 1.2, 3.24, "wax/rind", 4.58)
    plant.box((-5.83, 2.33, 2.65), 1.16, 1.24, "olive/ribs", 1.3)
    plant.box((5.5, 2.65, 2.65), 0.36, 0.86, "wood/bark", 0.83)
    # 高低错落的背叶只搭在瓜尾，保留瓜顶的粉霜和表皮亮面。
    high = plant.branch(stem, WEST, 3.18, 0.76, "jade")
    low = plant.branch((0.55, 2.99, -2.25), EAST, 3.38, 0.74, "jade")
    plant.arch(high, WEST, 5.85, 6.87, "blue/vine", 45, -22.5)
    plant.leaf(high, NORTH, 6.98, 6.65, "jade/vine", 45, mirror=True)
    plant.leaf(high, SOUTH, 5.1, 6.25, "blue/vine", 22.5)
    plant.arch(stem, NORTH, 6.73, 7.45, "pine/lobe", 67.5, 0)
    plant.leaf(stem, EAST, 7.24, 6.63, "spring/lobe", 67.5)
    plant.leaf(low, EAST, 5.22, 6.73, "jade/lobe", 45)
    plant.arch(low, NORTH, 6.06, 5.94, "blue/vine", 45, -22.5)
    plant.leaf(offset(elbow, NORTH, 0.26), NORTH, 6.45, 3.89, "stem/coil", 67.5)
    plant.leaf((0.55, 1.25, -2.25), NORTH, 6.6, 5.68, "jade/vine", 45)
    plant.arch((0.55, 1.91, -2.25), WEST, 7.75, 6.41, "jade/lobe", 45, 0)
    plant.flower(plant.branch(low, SOUTH, 2.07, 0.57, "stem", 67.5), "sun", 1.08)


def zucchini(plant: Plant) -> None:
    """两只长瓜从叶柄下沿地表伸出，花端一朵张开、一朵未开。

    Args:
        plant: 使用野生图集的非空植株。
    """
    base = (0, 0, -2.47)
    heart = plant.stem(base, 4.8, 1.77, "stem")
    # 两个瓜沿不同角度贴地，颈部接侧蔓，保留花朵和末端几粒浅色斑点。
    for direction, length, yaw in ((EAST, 6.04, 0), (WEST, 5.05, -22.5)):
        point = plant.branch((0, 1.28, -2.47), direction, 1.68, 0.87, "stem", 0)
        x = point[0]
        turn = (point, "y", yaw)
        plant.box((x, 0.42, -1.58), 1.78, 1.96, "stem/ribs", 1.96, rotation=turn)
        plant.box((x, 0, length / 2 - 0.6), 3.15, 3.14, "skin/prickle", length, top="skin/spots", rotation=turn)
        plant.box((x, 0.32, length - 0.05), 2.61, 2.56, "skin/rind", 1.1, rotation=turn)
        plant.box((x, 0.85, length + 0.83), 1.37, 1.62, "gold/matte", 0.69, rotation=turn)
    # 近处的花冠从果尖翻起，张开的侧瓣让俯视时也能辨认黄色花萼。
    opening = (1.68, 2.26, 6.7)
    plant.leaf(opening, WEST, 2.52, 2.06, "sun/petal", 45)
    plant.leaf(opening, EAST, 2.73, 1.82, "gold/petal", 45)
    plant.leaf(opening, NORTH, 2.25, 2.19, "sun/petal", 67.5)
    # 粗叶柄在后方形成扇形轮廓，裂叶间留空让较低的瓜藤透出来。
    for direction, reach, blade in ((EAST, 3.81, "jade/palm"), (WEST, 3.18, "spring/lobe")):
        joint = offset(heart, SOUTH, 0.24 if direction == EAST else -0.26)
        tip = plant.branch(joint, direction, reach, 0.86, "jade")
        plant.arch(tip, direction, 4.63, 6.75, blade, 45, -22.5)
        plant.leaf(tip, SOUTH, 6.49, 6.63, "spring/palm", 22.5)
        plant.leaf(tip, NORTH, 5.76, 6.76, "pine/lobe", 45, mirror=True)
    tip = plant.stem(heart, 3.4, 1.03, "jade")
    plant.leaf(tip, NORTH, 7.15, 7.88, "jade/lobe", 45)
    plant.leaf(tip, EAST, 6.7, 6.43, "spring/lobe", 45)
    plant.leaf((0, 1.1, -2.47), WEST, 7.74, 5.72, "jade/palm", 22.5)
    plant.leaf((0, 2.3, -2.47), EAST, 7.62, 6.59, "spring/palm", 22.5)
    plant.arch((0, 3.4, -2.47), SOUTH, 7.89, 6.2, "jade/lobe", 45, -22.5)
    plant.arch((0, 1.7, -2.47), NORTH, 6.18, 6.3, "pine/lobe", 45, -22.5)


def eggplant(plant: Plant) -> None:
    """将长紫茄悬在青萼下，一朵淡紫花从宽叶的缺口中伸出。

    Args:
        plant: 使用野生图集的非空植株。
    """
    crown = plant.stem(ROOT, 10.5, 1.22, "stem")
    # 两条果轴中一条自然下垂，另一条略倾斜，粗果腹在下方。
    for direction, height, reach, tilt in ((WEST, 6.44, 4.25, 0), (EAST, 4.39, 4.05, 22.5)):
        arm = plant.branch((0, height, 0), direction, reach, 0.77, "stem")
        side = (direction + 1) % 4
        stalk = plant.branch(arm, side, 2.38, 0.68, "stem", 0)
        calyx = plant.hang(stalk, side, 0.95, 2.27, "jade/ribs", tilt)
        neck = plant.hang(calyx, side, 1.67, 2.03, "aubergine/skin", tilt)
        shoulder = plant.hang(neck, side, 1.07, 3.04, "aubergine/skin", tilt)
        belly = plant.hang(shoulder, side, 2.48, 3.96, "aubergine/berry", tilt, 3.67)
        plant.hang(belly, side, 0.9, 2.96, "aubergine/skin", tilt)
        plant.leaf(arm, direction, 4.87, 5.85, "jade/spade", 45)
        plant.arch(arm, (side + 2) % 4, 7.72, 6.14, "sage/spade", 45, -22.5)
        plant.leaf(arm, side, 5.6, 5.45, "pine/spade", 67.5)
    plant.arch(crown, NORTH, 8.51, 6.25, "jade/spade", 45, 0)
    plant.leaf(crown, WEST, 6.83, 6.08, "spring/spade", 45)
    plant.leaf(crown, EAST, 6.29, 5.92, "sage/spade", 22.5)
    plant.leaf((0, 1.18, 0), NORTH, 6.71, 5.53, "pine/spade", 22.5)
    plant.arch((0, 1.82, 0), SOUTH, 7.44, 6.35, "jade/spade", 45, -22.5)
    stalk = plant.branch((0, 4.71, 0), SOUTH, 4.82, 0.67)
    plant.leaf(stalk, WEST, 5.63, 4.58, "jade/spade", 22.5)
    plant.flower(stalk, "lilac", 1.3, "sun")


def bell_pepper(plant: Plant) -> None:
    """大红果向下膨成三瓣，橙黄果和青果较小，露出分枝与白花。

    Args:
        plant: 使用野生图集的非空植株。
    """
    crown = plant.stem(ROOT, 10.96, 1.16, "stem")
    for direction, base, reach, color, scale in (
        (SOUTH, 4.68, 4.21, "ruby", 1.0),
        (WEST, 5.96, 4.35, "gold", 0.89),
        (EAST, 3.13, 4.09, "skin", 0.77),
    ):
        arm = plant.branch((0, base, 0), direction, reach, 0.71, "stem")
        plant.leaf(arm, (direction - 1) % 4, 5.3, 4.41, "jade/oval", 45)
        plant.leaf(arm, direction, 4.88, 4.3, "spring/blade", 67.5)
        plant.leaf(arm, (direction + 1) % 4, 5.45, 4.85, "pine/oval", 22.5, mirror=True)
        plant.hang(arm, direction, 1.18, 1.38, "jade/ribs")
        # 三瓣的果肩和底部相互错开，果蒂位于凹陷处，避免同高顶面闪烁。
        for index, (dx, dz) in enumerate(((-0.89, -0.57), (0.91, -0.53), (0.12, 0.86))):
            start = (arm[0] + dx * scale, arm[1] - 0.81 - index * 0.09, arm[2] + dz * scale)
            plant.hang(start, direction, (4.11 - 0.26 * index) * scale, 2.41 * scale, color, depth=2.26 * scale)
    plant.arch(crown, NORTH, 8.34, 5.7, "jade/oval", 45, -22.5)
    plant.leaf(crown, SOUTH, 6.72, 4.8, "spring/oval", 45)
    plant.leaf(crown, EAST, 5.16, 4.7, "jade/oval", 67.5)
    plant.arch((0, 3.0, 0), NORTH, 7.92, 5.26, "pine/oval", 45, 0)
    plant.leaf((0, 1.79, 0), WEST, 6.5, 4.39, "jade/oval", 22.5)
    flower = plant.branch((0, 6.73, 0), NORTH, 4.74, 0.53, "stem")
    plant.flower(flower, "ivory", 0.94)


def chili_pepper(plant: Plant) -> None:
    """细枝上斜挂三只弯尖红椒，顶芽处保留乳白花朵和一颗青椒。

    Args:
        plant: 使用野生图集的非空植株。
    """
    top = plant.stem(ROOT, 11.67, 0.96, "stem")
    # 各枝向不同高度分叉，弧形椒尖逐节向侧面折，果面顺着果轴亮起。
    for direction, height, reach, color, tilt in (
        (WEST, 6.68, 4.09, "ruby", 22.5),
        (EAST, 5.04, 4.35, "ruby", 0),
        (SOUTH, 3.22, 4.47, "ruby", 22.5),
        (NORTH, 4.17, 3.91, "pea", 0),
    ):
        arm = plant.branch((0, height, 0), direction, reach, 0.63, "stem")
        side = (direction + 1) % 4
        plant.leaf(arm, direction, 4.35, 3.79, "olive/blade", 45)
        plant.leaf(arm, side, 5.57, 4.85, "spring/blade", 45)
        plant.leaf(arm, (side + 2) % 4, 4.97, 4.03, "jade/blade", 45, mirror=True)
        stalk = plant.hang(arm, side, 0.76, 1.07, "stem/stalk", tilt)
        belly = plant.hang(stalk, side, 3.11, 1.91, color, tilt, 1.78, top=f"{color}/calyx")
        hook = plant.hang(belly, side, 1.69, 1.26, color, 22.5)
        plant.hang(hook, side, 1.41, 0.77, color, 45)
    plant.leaf(top, NORTH, 5.68, 4.15, "lime/blade", 45)
    plant.leaf(top, EAST, 6.07, 4.33, "spring/blade", 22.5)
    plant.leaf(top, SOUTH, 5.85, 4.1, "olive/blade", 45)
    plant.arch((0, 5.67, 0), NORTH, 7.74, 5.24, "jade/blade", 45, -22.5)
    plant.leaf((0, 3.23, 0), EAST, 5.65, 4.85, "spring/blade", 22.5)
    plant.leaf((0, 1.92, 0), SOUTH, 5.49, 4.05, "spring/blade", 22.5)
    plant.flower(top, "ivory", 0.76, "sun")


# 瓜果和茄果的野生株型。藤蔓在地表生长，没有耕地版本的第二格和支架。
PRODUCE = {
    "cherry_tomato": cherry_tomato,
    "cucumber": cucumber,
    "zucchini": zucchini,
    "winter_melon": winter_melon,
    "luffa": luffa,
    "bitter_melon": bitter_melon,
    "eggplant": eggplant,
    "bell_pepper": bell_pepper,
    "chili_pepper": chili_pepper,
}
