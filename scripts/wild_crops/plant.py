"""把单格野生作物的茎、叶和果实组装为 Java 版方块元素。坐标单位为 1/16 格。"""

import math

from palette import Atlas

# 在地表中心建模，导出时仅平移 X、Z。泥土上表面对应 y=0。
ROOT = (0, 0, 0)
# 从东向南顺时针编号。加一得到相邻方向，加二得到反方向。
EAST, SOUTH, WEST, NORTH = range(4)
# 从东开始遍历叶轮，顺序与 STEPS 的下标相同。
DIRECTIONS = (EAST, SOUTH, WEST, NORTH)
# 各方向在 XZ 平面上的单位向量。
STEPS = ((1, 0), (0, 1), (-1, 0), (0, -1))
# 相对负、正坐标的面名，供相邻实体裁去内部面。
FACE_PAIRS = (("west", "east"), ("down", "up"), ("north", "south"))
# Java 版单个方块元素绕一条轴旋转的有效角度，单位为度。
ANGLES = (-45, -22.5, 0, 22.5, 45)


def offset(point, direction, reach, rise=0):
    """沿水平指定方向移到下一个节点。

    Args:
        point: 非空的局部三维坐标，单位为 1/16 格。
        direction: 水平朝向，取 DIRECTIONS 中的值。
        reach: 水平距离，单位为 1/16 格，负值表示后退。
        rise: 垂直距离，单位为 1/16 格，负值表示下垂。
    Returns:
        新节点的局部三维坐标。
    """
    x, y, z = point
    dx, dz = STEPS[direction]
    return x + dx * reach, y + rise, z + dz * reach


def xyz(point):
    """将株心坐标转换为模型坐标，保留足以拼合弯叶的精度。

    Args:
        point: 以地表中心为原点的非空局部坐标，单位为 1/16 格。
    Returns:
        以方块西北底角为原点的三维坐标。
    """
    x, y, z = point
    return [round(x + 8, 4), round(y, 4), round(z + 8, 4)]


def lean(point, direction, angle):
    """将竖直部件从固定端向指定方向倾斜，保持接缝位置不动。

    Args:
        point: 非空的局部旋转中心，单位为 1/16 格。
        direction: 水平朝向，取 DIRECTIONS 中的值。
        angle: 绕固定端的倾角，单位为度，取 ANGLES 中的值，正值使上端外倾。
    Returns:
        供 box 使用的旋转中心、轴和有符号角度。
    """
    dx, dz = STEPS[direction]
    # X 方向伸展的部件绕 Z 轴转，Z 方向伸展的部件绕 X 轴转。
    return point, "z" if dx else "x", (dz - dx) * angle


def _face(uv, turns=0):
    """为面绑定共享图集，允许转动有方向的叶纹。

    Args:
        uv: 非空的纹理起止坐标，四个分量均在 0 至 16 范围内。
        turns: 纹理的顺时针转角，单位为度，取 0、90、180 或 270。
    Returns:
        以 plant 为纹理槽的方块面定义。
    """
    face = {"texture": "#plant", "uv": uv}
    # 零角度使用原版默认值，减少同一个模型里重复的字段。
    if turns:
        face["rotation"] = turns
    return face


def _element(low, high, faces, rotation=None):
    """将局部几何变换为方块元素，略去零角旋转。

    Args:
        low: 轮廓的非空最小坐标，单位为 1/16 格。
        high: 轮廓的非空最大坐标，单位为 1/16 格，薄片允许一轴与 low 相等。
        faces: 从朝向到纹理面的非空映射。
        rotation: 旋转中心、坐标轴和角度组成的三元组，None 表示不旋转。
    Returns:
        以方块西北底角为原点的单个模型元素。
    Raises:
        ValueError: 旋转轴或角度超出原版元素支持的范围。
    """
    element = {"from": xyz(low), "to": xyz(high), "faces": faces}
    # 旋转中心需要和顶点使用同一坐标系，斜枝才会在切口处相接。
    if rotation and rotation[2]:
        origin, axis, angle = rotation
        if axis not in ("x", "y", "z") or angle not in ANGLES:
            raise ValueError(f"模型不支持该旋转 {rotation}")
        element["rotation"] = {"origin": xyz(origin), "axis": axis, "angle": angle}
    return element


class Plant:
    """在一张共享图集上组织一株野生植物。实体有体积，叶片用带镂空的双面薄片。"""

    def __init__(self, atlas: Atlas):
        """创建一株空模型。

        Args:
            atlas: 同批次所有植株共用的非空材质图集。
        """
        self.atlas = atlas
        self.elements = []

    def box(self, point, width, height, material, depth=None, *, top=None, rotation=None):
        """加入有厚度的茎秆、根、果实或花心。

        Args:
            point: 底面中心的非空局部坐标，单位为 1/16 格。
            width: X 向宽度，单位为 1/16 格，必须为正。
            height: Y 向高度，单位为 1/16 格，必须为正。
            material: 非空侧面色名或“配色/图案”，省略图案时使用果皮。
            depth: Z 向正深度，单位为 1/16 格，None 表示与宽度相同。
            top: 顶面色名或“配色/图案”，None 表示使用侧面同色的受光面。
            rotation: 非空时为旋转中心、轴和角度三元组，None 保持轴对齐。
        Raises:
            ValueError: 实体尺寸非正，或旋转轴、旋转角不受原版模型支持。
        """
        x, y, z = point
        depth = width if depth is None else depth
        # 薄片必须走双面叶片逻辑，实体不能生成反向或退化的面。
        if min(width, height, depth) <= 0:
            raise ValueError(f"无效的实体尺寸 {width}, {height}, {depth}")
        low = (x - width / 2, y, z - depth / 2)
        high = (x + width / 2, y + height, z + depth / 2)
        color = material.partition("/")[0]
        lid = top or color
        side_u, side_v = self.atlas.tile(material if "/" in material else f"{material}/skin")
        cap_u, cap_v = self.atlas.tile(lid if "/" in lid else f"{lid}/cap")
        side = _face([side_u, side_v, side_u + 1, side_v + 1])
        faces = dict.fromkeys(("north", "south", "west", "east"), side)
        faces["up"] = _face([cap_u, cap_v, cap_u + 1, cap_v + 1])
        # 用侧面下半段的同色暗部作为果底，不让青色果蒂染到底面。
        faces["down"] = _face([side_u, side_v + 0.5, side_u + 1, side_v + 1])
        self.elements.append(_element(low, high, faces, rotation))

    def stem(self, point, height, width=0.8, color="stem", *, capped=True):
        """种下一段竖茎，木质枝干自动使用树皮纹理。

        Args:
            point: 茎基的非空局部坐标，单位为 1/16 格。
            height: 正茎长，单位为 1/16 格。
            width: 正茎宽，单位为 1/16 格。
            color: 非空的色阶名。
            capped: 是否绘制茎顶。顶面被水平叶片完整覆盖时传 False。
        Returns:
            可直接承接叶、花或下一段枝条的茎顶坐标。
        """
        pattern = "bark" if color in ("wood", "russet") else "stalk"
        self.box(point, width, height, f"{color}/{pattern}")
        # 与茎顶齐平的盾状叶已有向上的面，叠加实体端面会造成闪烁。
        if not capped:
            del self.elements[-1]["faces"]["up"]
        return offset(point, EAST, 0, height)

    def branch(self, point, direction, reach, width=0.65, color="stem", slope=45):
        """按水平投影长度接出一段有体积的枝条。

        Args:
            point: 枝条起点的非空局部坐标，单位为 1/16 格。
            direction: 水平朝向，取 DIRECTIONS 中的值。
            reach: 水平投影正长度，单位为 1/16 格。
            width: 枝条正宽度，单位为 1/16 格。
            color: 非空的色阶名。
            slope: 仰角，单位为度，取 -45、-22.5、0、22.5、45 或 67.5。
        Returns:
            旋转后的枝梢局部坐标。
        Raises:
            ValueError: 水平投影长度或枝条宽度非正，或仰角超出支持范围。
        """
        # 接近竖直时由水平距离反推高度不稳定，竖直部件应直接使用 stem。
        if reach <= 0 or slope not in (*ANGLES, 67.5):
            raise ValueError(f"无效的枝条投影长度或仰角 {reach}, {slope}")
        rise = reach * math.tan(math.radians(slope))
        length = math.hypot(reach, rise)
        pattern = "bark" if color in ("wood", "russet") else "stalk"
        # 原版元素最多倾斜 45 度，较平的枝条先横放再抬起。
        if slope >= 45:
            self.box(point, width, length, f"{color}/{pattern}", rotation=lean(point, direction, 90 - slope))
        else:
            center = offset(point, direction, length / 2, -width / 2)
            across_x = direction in (EAST, WEST)
            self.box(
                center,
                length if across_x else width,
                width,
                f"{color}/{pattern}",
                width if across_x else length,
                rotation=lean(point, direction, -slope),
            )
        return offset(point, direction, reach, rise)

    def hang(self, joint, direction, length, width, material, tilt=0, depth=None, *, top=None):
        """将荚、果或穗的一段悬在上端，供下一段从末端接续。

        Args:
            joint: 非空上端中心坐标，单位为 1/16 格。
            direction: 下端偏向的水平方向，取 DIRECTIONS 中的值。
            length: 沿果轴的正长度，单位为 1/16 格。
            width: 正宽度，单位为 1/16 格。
            material: 非空的表皮材质名。
            tilt: 偏离铅垂线的角度，单位为度，取 ANGLES 中的值。
            depth: Z 向正厚度，单位为 1/16 格，None 表示与宽度相同。
            top: 顶面材质名，None 时沿用表皮配色。
        Returns:
            旋转后下端的局部坐标。
        """
        # lean 的正角令上端外倾，悬挂物固定上端，因此取反让下端外倾。
        turn = lean(joint, direction, -tilt)
        self.box(offset(joint, EAST, 0, -length), width, length, material, depth, top=top, rotation=turn)
        radians = math.radians(tilt)
        return offset(joint, direction, length * math.sin(radians), -length * math.cos(radians))

    def leaf(self, point, direction, length, width, material, slope=45, *, mirror=False):
        """从叶柄向外展开一整片有方向的叶子或花瓣。

        Args:
            point: 叶柄的非空局部坐标，单位为 1/16 格。
            direction: 水平朝向，取 DIRECTIONS 中的值。
            length: 叶长，单位为 1/16 格，必须为正。
            width: 叶宽，单位为 1/16 格，必须为正。
            material: 非空的“配色/图案”叶片材质名。
            slope: 仰角，单位为度，从 -45 到 90，步长 22.5。
            mirror: 为真时左右翻转叶脉，保持叶尖朝外。
        Returns:
            叶尖在局部坐标系中的位置。
        """
        return self._blade(point, direction, length, width, material, slope, mirror, 0, 1)

    def arch(self, point, direction, length, width, material, slope=45, bend=-22.5, *, mirror=False):
        """以相接的两片面分摊同一张叶纹，弯折处保留连续的叶脉。

        Args:
            point: 叶柄的非空局部坐标，单位为 1/16 格。
            direction: 水平朝向，取 DIRECTIONS 中的值。
            length: 两段总长，单位为 1/16 格，必须为正。
            width: 折点处的叶面正宽度，单位为 1/16 格。
            material: 非空的“配色/图案”叶片材质名。
            slope: 下半叶仰角，单位为度，从 -45 到 90，步长 22.5。
            bend: 上半叶仰角，单位为度，从 -45 到 90，步长 22.5。
            mirror: 为真时两段同时左右翻转叶脉。
        Returns:
            折弯后的叶尖局部坐标。
        """
        elbow = self._blade(point, direction, length / 2, width, material, slope, mirror, 0.5, 1)
        return self._blade(elbow, direction, length / 2, width, material, bend, mirror, 0, 0.5)

    def _blade(self, point, direction, length, width, material, slope, mirror, first, last):
        """按叶柄所在边选择 UV 方向，让同一叶片两侧的透明孔完全重合。

        Args:
            point: 非空叶段起点，单位为 1/16 格。
            direction: 水平朝向，取 DIRECTIONS 中的值。
            length: 叶段正长度，单位为 1/16 格。
            width: 叶面正宽度，单位为 1/16 格。
            material: 非空叶片材质名。
            slope: 仰角，单位为度，从 -45 到 90，步长 22.5。
            mirror: 是否反转纹理的左右方向。
            first: 叶尖所在的行，按色块高度归一化到 0 至 1。
            last: 叶柄所在的行，须大于 first 且不超过 1。
        Returns:
            叶段旋转后的末端坐标。
        Raises:
            ValueError: 叶段尺寸非正，截取区间无效或仰角不受支持。
        """
        # 禁止退化的叶面、倒置的截取范围和超限仰角，以免叶柄和叶尖互换。
        if min(width, length) <= 0 or not 0 <= first < last <= 1 or slope not in (*ANGLES, 67.5, 90):
            raise ValueError(f"{material} 叶片尺寸、纹理范围或角度无效")
        u, v = self.atlas.tile(material)
        left, right = (u + 1, u) if mirror else (u, u + 1)
        top, bottom = v + first, v + last
        front = [left, top, right, bottom]
        back = [right, top, left, bottom]
        dx, dz = STEPS[direction]
        # 直立的叶片绕叶柄向外倾，背面反转横轴，与水平段的横向坐标一致。
        if slope > 45:
            end = offset(point, direction, 0, length)
            turn = lean(point, direction, 90 - slope)
            if dx:
                faces = {"west": _face(front if dx > 0 else back), "east": _face(back if dx > 0 else front)}
            else:
                faces = {"south": _face(front), "north": _face(back)}
        else:
            # 平放时上下两面的纵轴相反。东、西向先转贴图，再反转背面横轴。
            end = offset(point, direction, length)
            turn = lean(point, direction, -slope)
            if dx:
                turns = 90 if dx > 0 else 270
                faces = {"up": _face(front, turns), "down": _face(back, turns)}
            else:
                reverse = [left, bottom, right, top]
                faces = {"up": _face(reverse if dz > 0 else front), "down": _face(front if dz > 0 else reverse)}
        # 宽度沿与伸展方向垂直的水平轴分布，第三个维度留为零厚度。
        half = (abs(dz) * width / 2, 0, abs(dx) * width / 2)
        low = tuple(min(a, b) - margin for a, b, margin in zip(point, end, half))
        high = tuple(max(a, b) + margin for a, b, margin in zip(point, end, half))
        blade = _element(low, high, faces, turn)
        blade["shade"] = False
        self.elements.append(blade)
        radians = math.radians(slope)
        return offset(point, direction, length * math.cos(radians), length * math.sin(radians))

    def flower(self, point, color="ivory", size=1.0, heart="gold"):
        """在枝头点一朵带有凸起花心的小花。

        Args:
            point: 花托的非空局部坐标，单位为 1/16 格。
            color: 花瓣的非空色阶名。
            size: 正缩放系数，1 对应花径为 3.1/16 格。
            heart: 花心的非空色阶名。
        """
        # 两对花瓣略错开高度，交接面不闪烁。
        self.box(point, 3.1 * size, 0.55 * size, f"{color}/matte", 1.45 * size)
        self.box(offset(point, EAST, 0, 0.09 * size), 1.4 * size, 0.58 * size, f"{color}/matte", 3.05 * size)
        self.box(offset(point, EAST, 0, 0.54 * size), 1.19 * size, 0.68 * size, heart)

    def trim(self):
        """裁去贴地底面及完全被同坐标系实体遮住的面，保留镂空叶的双面。"""
        # 水平荷叶下的茎没有顶面，仍属于实体，按厚度判断以免漏裁根部。
        solids = [e for e in self.elements if all(a < b for a, b in zip(e["from"], e["to"]))]
        for solid in solids:
            low, high, faces = solid["from"], solid["to"], solid["faces"]
            # 斜枝的最低点可能只是一条边，不能据此删除整个底面。
            if "rotation" not in solid and low[1] == 0:
                faces.pop("down", None)
            for other in solids:
                # 同一转轴和角度的相邻果节可以在旋转前裁面，不同转轴的部件则保留。
                if other is solid or other.get("rotation") != solid.get("rotation"):
                    continue
                start, end = other["from"], other["to"]
                for axis, (negative, positive) in enumerate(FACE_PAIRS):
                    # 只有另外两轴都完全覆盖，才不会在接缝处留下孔洞。
                    if any(start[i] > low[i] or end[i] < high[i] for i in range(3) if i != axis):
                        continue
                    # 贴住切面或包进邻件的部分均不可见，外侧留在轮廓上的面继续参与渲染。
                    if start[axis] < low[axis] <= end[axis]:
                        faces.pop(negative, None)
                    if start[axis] <= high[axis] < end[axis]:
                        faces.pop(positive, None)
        self.elements = [element for element in self.elements if element["faces"]]
