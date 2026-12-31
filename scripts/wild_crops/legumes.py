"""野生豆科植株。荚从枝节向外生长，株心坐标和部件长度的单位均为 1/16 格。"""

from plant import EAST, NORTH, ROOT, SOUTH, WEST, Plant, lean, offset


def _trio(plant: Plant, joint: tuple, direction: int, length: float, width: float, material: str) -> None:
    """从同一叶柄伸出一枚弯曲的顶生小叶和两枚稍短的侧生小叶。

    Args:
        plant: 待添加复叶的非空植株。
        joint: 非空叶柄末端三维坐标。
        direction: 顶生叶朝向，取四个水平方向之一。
        length: 顶生小叶的正长度，单位为 1/16 格。
        width: 小叶正宽度，单位为 1/16 格。
        material: 已登记的非空叶片材质。
    """
    plant.arch(joint, direction, length, width, material, 45, 0)
    # 左右两叶错开仰角和长度，避免正交侧视时完全重合。
    plant.leaf(joint, (direction + 1) % 4, length * 0.87, width, material, 22.5, mirror=True)
    plant.leaf(joint, (direction - 1) % 4, length * 0.77, width * 0.92, material, 45)


def _beaded_pod(
    plant: Plant,
    joint: tuple,
    direction: int,
    count: int,
    diameter: float,
    tilt: float,
    color: str,
) -> None:
    """在连续荚脊上排布鼓起的豆粒，两粒之间露出一小段较窄的荚皮。

    Args:
        plant: 待添加豆荚的非空植株。
        joint: 非空豆荚着生点坐标。
        direction: 水平偏向，取东、南、西、北之一。
        count: 荚内可见的豆粒数，取 2 到 4。
        diameter: 豆粒的正直径，单位为 1/16 格。
        tilt: 偏离铅垂线的角度，单位为度，可取 0、22.5 或 45。
        color: 豆粒的非空色阶名。
    """
    # 第一个豆节上方留一段窄柄，最后一粒下方留短尖。
    plant.hang(joint, direction, diameter * (count + 0.46), diameter * 0.66, "pea/ribs", tilt)
    turn = lean(joint, direction, -tilt)
    for index in range(count):
        # 尾部豆粒略小，在轮廓上向荚尖收束。
        size = diameter * (1 - index * 0.055)
        base = offset(joint, EAST, 0, -diameter * (index + 1.17))
        plant.box(base, size, diameter * 0.89, color, size * 0.94, rotation=turn)


def _soybean(plant: Plant) -> None:
    """用两层冷绿三出叶托起成簇的黄绿色短荚。

    Args:
        plant: 待填充的大豆植株，非空。
    """
    tip = plant.stem(ROOT, 9.87, 1.12, "jade")
    left = plant.branch((0, 5.53, 0), WEST, 3.25, 0.79, "jade")
    front = plant.branch((0, 6.2, 0), SOUTH, 2.85, 0.7, "jade", 22.5)
    right = plant.branch((0, 7.65, 0), EAST, 3.05, 0.68, "jade", 22.5)
    _beaded_pod(plant, left, WEST, 3, 1.6, 22.5, "light")
    _beaded_pod(plant, offset(left, NORTH, 0.29, -0.15), NORTH, 2, 1.48, 22.5, "olive")
    _beaded_pod(plant, front, SOUTH, 2, 1.67, 22.5, "light")
    _beaded_pod(plant, right, EAST, 3, 1.46, 22.5, "olive")
    _trio(plant, left, WEST, 4.65, 3.6, "pine/oval")
    _trio(plant, right, EAST, 4.86, 3.85, "jade/oval")
    _trio(plant, tip, NORTH, 5.65, 4.55, "jade/oval")
    plant.arch(front, EAST, 5.24, 3.85, "pine/oval", 45, 0)
    plant.leaf((0, 1.36, 0), NORTH, 6.25, 5.1, "jade/trefoil", 45)
    plant.leaf((0, 1.8, 0), EAST, 5.19, 4.9, "pine/oval", 22.5)


def _mung_bean(plant: Plant) -> None:
    """在疏朗的黄绿叶冠上方挑出细直荚束，深色短尖朝上。

    Args:
        plant: 待填充的绿豆植株，非空。
    """
    tip = plant.stem(ROOT, 9.65, 0.94, "olive")
    left = plant.branch((0, 5.2, 0), WEST, 3.35, 0.69, "olive")
    front = plant.branch((0, 4.4, 0), SOUTH, 3.65, 0.68, "olive")
    rear = plant.branch((0, 2.3, 0), NORTH, 3.3, 0.76, "olive")
    # 成对的荚在同一短梗处分叉，远端着深色，凸显直而细的外形。
    for joint, direction, length, angle, material in (
        (left, WEST, 5.7, 22.5, "olive/ribs"),
        (left, NORTH, 4.56, 22.5, "pea/ribs"),
        (tip, EAST, 5.92, 22.5, "pear/ribs"),
        (offset(tip, NORTH, 0.35), NORTH, 4.65, 0, "olive/ribs"),
        (front, SOUTH, 4.56, 22.5, "olive/ribs"),
        (front, EAST, 3.96, 45, "pea/ribs"),
    ):
        turn = lean(joint, direction, angle)
        plant.box(joint, 0.89, length, material, 0.78, rotation=turn)
        plant.box(offset(joint, EAST, 0, length), 0.46, 0.57, "pear", rotation=turn)
    _trio(plant, rear, NORTH, 4.8, 3.6, "olive/spade")
    east = plant.branch((0, 3.1, 0), EAST, 3.13, 0.65, "olive")
    _trio(plant, east, EAST, 4.9, 3.8, "lime/spade")
    plant.arch(offset(left, EAST, 0, -0.29), SOUTH, 4.65, 3.9, "lime/spade", 22.5, -22.5)
    plant.arch(front, WEST, 4.38, 3.52, "olive/spade", 0, -22.5)
    plant.leaf(tip, NORTH, 4.9, 3.8, "lime/spade", 45)
    plant.arch((0, 1.15, 0), WEST, 6.92, 4.52, "olive/spade", 45, 22.5)
    plant.arch((0, 1.64, 0), SOUTH, 5.64, 4.02, "lime/spade", 45, 0)


def _red_bean(plant: Plant) -> None:
    """将胭脂色中长荚挂在深青叶下，弯曲的荚尖错开高度。

    Args:
        plant: 待填充的红豆植株，非空。
    """
    tip = plant.stem(ROOT, 11.12, 0.95, "pine")
    left = plant.branch((0, 6.62, 0), WEST, 3.66, 0.72, "pine")
    front = plant.branch((0, 3.97, 0), SOUTH, 3.73, 0.74, "pine")
    rear = plant.branch((0, 7.68, 0), NORTH, 3.42, 0.72, "pine", 22.5)
    # 先离开枝杈，再向下垂，末节向内回钩。后侧豆荚保留偏深的红色。
    for node, direction, length, color in (
        (left, SOUTH, 3.56, "coral"),
        (front, EAST, 2.68, "coral"),
        (rear, EAST, 3.1, "wine"),
    ):
        neck = plant.hang(offset(node, direction, 0, -0.17), direction, 2.05, 1.21, color, 45)
        lower = plant.hang(neck, direction, length, 1.62, f"{color}/ribs", depth=1.49)
        plant.hang(lower, (direction + 2) % 4, 1.57, 0.92, color, 45)
    _trio(plant, tip, EAST, 5.7, 4.66, "jade/spade")
    _trio(plant, left, WEST, 4.5, 3.66, "pine/spade")
    plant.arch(front, SOUTH, 4.38, 3.89, "pine/spade", 67.5, -22.5)
    plant.leaf(front, WEST, 3.5, 3.62, "jade/spade", 22.5)
    plant.arch(rear, NORTH, 4.64, 4.48, "jade/spade", 45, 0)
    plant.leaf(rear, WEST, 4.61, 3.59, "pine/spade", 22.5)
    side = plant.branch((0, 1.65, 0), EAST, 3.24, 0.82, "pine")
    _trio(plant, side, EAST, 4.75, 4.32, "jade/spade")
    plant.arch((0, 1.1, 0), WEST, 5.75, 4.12, "pine/trefoil", 45, -22.5)


def _broad_bean(plant: Plant) -> None:
    """在粗直茎两侧斜举宽厚的蚕豆荚，顶端留一朵深心白蝶花。

    Args:
        plant: 待填充的蚕豆植株，非空。
    """
    tip = plant.stem(ROOT, 13.21, 1.32, "jade")
    # 各荚基部贴茎，平阔的一面朝向植株外侧，荚尖略收窄。
    for direction, height, length in (
        (WEST, 2.52, 5.34),
        (SOUTH, 4.53, 5.75),
        (EAST, 6.28, 4.65),
    ):
        start = offset((0, height, 0), direction, 0.66)
        turn = lean(start, direction, 45)
        # 南侧荚向前倾，长边沿 X 轴；东西两荚的长边沿 Z 轴。
        width, depth = (2.4, 1.77) if direction == SOUTH else (1.77, 2.4)
        plant.box(start, width * 0.71, 0.97, "spring", depth * 0.77, rotation=turn)
        plant.box(offset(start, EAST, 0, 0.97), width, length - 0.97, "pea/ribs", depth, top="lime", rotation=turn)
        plant.box(offset(start, EAST, 0, length), width * 0.62, 0.78, "lime", depth * 0.64, rotation=turn)
    # 对生叶片分三层转向，宽叶之间露出豆荚和中段茎秆。
    for direction, y, length, color in (
        (NORTH, 2.26, 6.12, "pine"),
        (SOUTH, 2.45, 5.42, "jade"),
        (WEST, 8.54, 6.58, "jade"),
        (EAST, 9.85, 6.15, "jade"),
        (NORTH, 11.25, 5.73, "sage"),
        (SOUTH, 11.48, 4.26, "sage"),
    ):
        plant.arch((0, y, 0), direction, length, 4.8, f"{color}/oval", 45, 0)
    plant.leaf(tip, WEST, 4.41, 3.36, "sage/oval", 22.5)
    plant.leaf(tip, NORTH, 3.52, 3.09, "jade/oval", 45)
    plant.arch((0, 5.38, 0), NORTH, 6.84, 4.56, "jade/oval", 45, -22.5)
    plant.arch((0, 3.46, 0), EAST, 6.51, 4.05, "pine/oval", 22.5, 0)
    flower = plant.branch((0, 11.25, 0), EAST, 2.3, 0.58, "jade")
    plant.leaf(flower, NORTH, 2.34, 2.4, "snow/petal", 67.5)
    plant.leaf(flower, EAST, 2.1, 2.55, "ivory/petal", 22.5)
    plant.leaf(flower, SOUTH, 1.79, 2.45, "snow/petal", 22.5)
    plant.box(flower, 0.93, 1.02, "ink")


def _pea(plant: Plant) -> None:
    """灰青圆叶从节间错开，明亮的鼓粒长荚和卷须分别向两侧伸展。

    Args:
        plant: 待填充的豌豆植株，非空。
    """
    tip = plant.stem(ROOT, 12.91, 0.9, "sage")
    left = plant.branch((0, 8.52, 0), WEST, 2.16, 0.61, "sage")
    right = plant.branch((0, 4.83, 0), EAST, 3.37, 0.62, "sage")
    _beaded_pod(plant, left, WEST, 4, 1.55, 45, "light")
    _beaded_pod(plant, right, SOUTH, 3, 1.6, 22.5, "pea")
    # 野外没有藤架，卷须在顶节向前绕回，弯钩与枝叶间留出可见空隙。
    bend = plant.branch(tip, EAST, 2.63, 0.49, "sage")
    curl = plant.branch(bend, SOUTH, 3.08, 0.45, "sage", 0)
    plant.branch(curl, WEST, 1.67, 0.4, "sage", -22.5)
    # 四片较暗的圆叶错开高度，给荚上的黄绿色豆粒留出空隙。
    for direction, height, length in (
        (WEST, 1.5, 5.74),
        (SOUTH, 1.76, 6.35),
        (NORTH, 4.8, 5.65),
        (SOUTH, 8.24, 6.89),
    ):
        plant.arch((0, height, 0), direction, length, 4.68, "blue/round", 45, 0)
    plant.arch(left, WEST, 3.87, 3.86, "sage/round", 67.5, 22.5)
    plant.leaf(left, NORTH, 4.86, 4.19, "blue/round", 22.5)
    plant.arch(right, EAST, 4.7, 4.67, "sage/round", 45, 0)
    plant.leaf(right, NORTH, 4.31, 4.14, "blue/round", 22.5)
    plant.arch((0, 11.34, 0), NORTH, 5.33, 4.91, "sage/round", 45, 0)
    plant.leaf((0, 11.66, 0), WEST, 4.7, 4.25, "sage/round", 22.5, mirror=True)
    plant.arch((0, 4.16, 0), NORTH, 6.65, 4.9, "sage/round", 22.5, -22.5)


def _cowpea(plant: Plant) -> None:
    """挑出高低不同的紫红长荚，末梢转弯，黄绿尖叶留在上层。

    Args:
        plant: 待填充的豇豆植株，非空。
    """
    base = plant.stem(ROOT, 8.85, 0.86, "stem")
    elbow = plant.branch(base, NORTH, 1.5, 0.88, "stem")
    crown = plant.stem(elbow, 2.12, 0.76, "stem")
    left = plant.branch((0, 7.68, 0), WEST, 3.78, 0.66, "stem")
    right = plant.branch(elbow, EAST, 3.55, 0.69, "stem", 22.5)
    front = plant.branch((0, 6.69, 0), SOUTH, 3.46, 0.64, "stem")
    # 长荚的棱线顺着重力向下，末段改变偏转轴，避免从侧面看成一根直棍。
    for joint, direction, reach, color in (
        (left, SOUTH, 6.1, "wine"),
        (front, EAST, 5.7, "wine"),
        (right, NORTH, 6.66, "rose"),
    ):
        start = plant.hang(joint, direction, 2.24, 1.05, color, 22.5)
        end = plant.hang(start, direction, reach, 1.14, f"{color}/ribs", depth=1.29)
        plant.hang(end, (direction + 1) % 4, 1.87, 0.7, color, 22.5)
    _trio(plant, left, WEST, 4.32, 3.78, "spring/spade")
    _trio(plant, right, EAST, 4.59, 4.2, "lime/spade")
    plant.arch(front, WEST, 4.96, 3.78, "spring/spade", 45, -22.5)
    plant.arch(offset(crown, NORTH, 0, -0.61), NORTH, 5.68, 4.52, "lime/spade", 45, 0)
    plant.leaf(crown, WEST, 4.69, 3.76, "lime/spade", 22.5)
    plant.arch((0, 2.26, 0), NORTH, 6.65, 4.8, "spring/trefoil", 45, 22.5)
    plant.leaf((0, 2.52, 0), EAST, 5.45, 3.88, "spring/spade", 45)
    knot = plant.branch(crown, SOUTH, 2.94, 0.42, "stem")
    hook = plant.branch(knot, EAST, 1.89, 0.42, "stem", 0)
    plant.branch(hook, NORTH, 0.89, 0.36, "stem", -45)


def _lentil(plant: Plant) -> None:
    """让橘褐色短扁荚从细密的对生羽叶之间露出来。

    Args:
        plant: 待填充的扁豆植株，非空。
    """
    tip = plant.stem(ROOT, 9.28, 0.78, "jade")
    left = plant.branch((0, 3.85, 0), WEST, 3.79, 0.63, "jade")
    right = plant.branch((0, 4.84, 0), EAST, 3.53, 0.6, "jade")
    front = plant.branch((0, 2.72, 0), SOUTH, 3.68, 0.64, "jade")
    # 每对荚一长一短，宽面分别朝向南北和东西，侧看仍能看见橘色果实。
    for joint, outward, length in ((left, WEST, 2.47), (right, EAST, 2.73), (front, SOUTH, 2.29)):
        other = (outward + 1) % 4
        narrow = plant.hang(offset(joint, outward, 0, -0.18), outward, 0.74, 0.78, "straw", 45)
        pod = plant.hang(narrow, outward, length, 1.88, "gold", 22.5, 0.93)
        plant.hang(pod, outward, 0.48, 1.06, "straw", depth=0.69)
        plant.hang(joint, other, length * 0.89, 1.24, "gold", 45, 1.87)
        plant.arch(joint, outward, 4.26, 4.66, "jade/sprig", 45, 0)
        plant.leaf(joint, other, 4.87, 4.6, "pine/trefoil", 22.5)
    plant.arch(tip, NORTH, 6.68, 5.8, "jade/sprig", 45, 0)
    plant.leaf(tip, SOUTH, 5.74, 4.95, "jade/sprig", 45)
    plant.leaf(tip, EAST, 5.29, 5.02, "jade/sprig", 45, mirror=True)
    plant.leaf(tip, WEST, 4.85, 4.86, "jade/sprig", 22.5)
    plant.arch((0, 1.28, 0), NORTH, 6.91, 4.72, "pine/sprig", 45, 22.5)
    plant.leaf((0, 2.45, 0), EAST, 5.42, 4.72, "jade/trefoil", 22.5)
    plant.leaf((0, 2.08, 0), WEST, 5.16, 4.72, "pine/trefoil", 22.5)


def _peanut(plant: Plant) -> None:
    """从低卧的茎上展开四小叶，花生壳沿土面露出一大一小两个鼓节。

    Args:
        plant: 待填充的花生植株，非空。
    """
    crown = plant.stem(ROOT, 4.92, 1.05, "skin")
    # 壳的两节在中间收腰，露出的半截仍有一面着地。
    plant.box((-1.41, 0, 1.42), 2.36, 1.55, "straw/ribs", 1.98, top="cream")
    plant.box((0.15, 0, 1.19), 1.02, 1.09, "straw", 1.38)
    plant.box((1.34, 0, 1.08), 1.96, 1.31, "straw/ribs", 1.69, top="cream")
    # 复叶具有两对椭圆小叶。叶轴末端稍微抬起，前一对平展，后一对折向外侧。
    for direction, height, reach, color in (
        (WEST, 1.17, 4.56, "skin"),
        (EAST, 1.55, 4.49, "spring"),
        (NORTH, 1.9, 4.64, "jade"),
    ):
        # 错开两侧叶轴与主茎的接点，防止相向枝条在根部共面。
        base = offset((0, height, 0), direction, 0.26)
        tip = plant.branch(base, direction, reach, 0.61, "skin", 22.5)
        # 第一对叶着生于叶轴略过半处，按同一比例插值水平距离和升高量。
        middle = offset(base, direction, reach * 0.54, (tip[1] - height) * 0.54)
        for side in ((direction + 1) % 4, (direction + 3) % 4):
            plant.leaf(middle, side, 3.53, 2.88, f"{color}/round", 45, mirror=True)
            plant.arch(tip, side, 4.09, 3.78, f"{color}/round", 45, 0)
    plant.leaf(crown, SOUTH, 3.67, 3.38, "skin/round", 22.5, mirror=True)
    # 花梗从贴地茎向上挑出，让金黄小花高过外侧叶缘。
    left = plant.branch((0, 3.31, 0), WEST, 2.82, 0.51, "skin")
    right = plant.branch((0, 2.45, 0), EAST, 3.41, 0.55, "skin")
    plant.flower(left, "sun", 0.74, "gold")
    plant.flower(right, "sun", 0.88, "gold")


# 与注册表的资源词根对应，花生虽在登记表中靠后，也使用同一套野生建模入口。
LEGUMES = {
    "soybean": _soybean,
    "mung_bean": _mung_bean,
    "red_bean": _red_bean,
    "broad_bean": _broad_bean,
    "pea": _pea,
    "cowpea": _cowpea,
    "lentil": _lentil,
    "peanut": _peanut,
}
