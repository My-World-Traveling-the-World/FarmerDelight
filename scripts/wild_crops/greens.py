"""野生叶菜和香草的株型。根颈贴地，长度以 1/16 格为单位，叶片角度从水平面量起。"""

from plant import DIRECTIONS, EAST, NORTH, ROOT, SOUTH, WEST, Plant, lean, offset


def _rosette(
    plant: Plant,
    height: float,
    material: str,
    lengths: tuple[float, float, float, float],
    width: float,
    slope: float,
    bend: float | None = None,
) -> None:
    """从短茎抽出一轮高低错落的叶，按单株指定四边的展开程度。

    Args:
        plant: 已有短茎或菜心的非空植株。
        height: 第一片叶的着生高度，单位为 1/16 格，非负。
        material: 已登记的非空叶片材质名。
        lengths: 东、南、西、北四叶的正长度，单位为 1/16 格。
        width: 叶面最大宽度，单位为 1/16 格，必须为正。
        slope: 叶片基部仰角，单位为度，取模型允许的倾角。
        bend: 叶尖仰角，单位为度，取模型允许的倾角。None 表示整片不折弯。
    """
    # 叶柄沿短茎螺旋上移，邻叶的叶缘与受光面交替，俯视时能看见内外层的空隙。
    for direction, length in zip(DIRECTIONS, lengths):
        base = offset((0, height, 0), (direction + 1) % 4, 0.26, direction * 0.15)
        reverse = direction in (WEST, NORTH)
        # 有折角的叶子共享一张连续叶纹，直立嫩叶只需一个面。
        if bend is not None:
            plant.arch(base, direction, length, width, material, slope, bend, mirror=reverse)
        else:
            plant.leaf(base, direction, length, width, material, slope, mirror=reverse)


def _side_leaves(plant: Plant, height: float, direction: int, material: str, length: float, color: str) -> None:
    """在主叶之间补一条短枝，让叶片的宽面朝向株丛两边。

    Args:
        plant: 含有主茎的非空植株。
        height: 短枝着生高度，单位为 1/16 格，非负。
        direction: 短枝水平伸出的方向，取 DIRECTIONS 中的值。
        material: 已登记的非空叶片材质。
        length: 较长的那片叶子的正长度，单位为 1/16 格。
        color: 叶柄的非空色阶名。
    """
    # 两片叶都接在同一枝头，一片向上长，另一片斜伸到相邻主叶之间。
    node = plant.branch((0, height, 0), direction, 2.75, 0.53, color, 22.5)
    plant.leaf(node, (direction + 1) % 4, length, 4.4, material, 45)
    plant.leaf(node, (direction - 1) % 4, length * 0.8, 4.15, material, 22.5, mirror=True)


def _spinach(plant: Plant) -> None:
    """在带红褐色根颈的矮株上铺深绿匙叶，留下嫩绿心叶。

    Args:
        plant: 待填充的非空菠菜模型。
    """
    neck = plant.stem(ROOT, 0.7, 1.7, "russet")
    crown = plant.stem(neck, 2.0, 1.4, "jade")
    _rosette(plant, 0.4, "pine/spade", (8.4, 7.7, 8.0, 7.2), 5.6, 45, 0)
    _rosette(plant, 1.45, "jade/spade", (8.0, 6.9, 8.8, 8.2), 6.0, 67.5, 22.5)
    _side_leaves(plant, 0.8, WEST, "jade/spade", 5.35, "jade")
    _side_leaves(plant, 1.55, SOUTH, "spring/spade", 4.8, "jade")
    plant.leaf(crown, SOUTH, 5.6, 3.8, "spring/spade", 67.5)
    plant.leaf(crown, WEST, 6.7, 4.6, "spring/spade", 67.5, mirror=True)


def _lettuce(plant: Plant) -> None:
    """先包住嫩黄菜心，再用外翻的卷叶压低整株重心。

    Args:
        plant: 待填充的非空生菜模型。
    """
    plant.box(ROOT, 3.5, 1.6, "spring/ribs", 3.6)
    plant.box((0, 1.6, 0), 5.0, 3.25, "lime/ribs", 5.1)
    plant.box((0, 4.85, 0), 3.9, 2.15, "light/ribs", 3.85)
    # 地面外叶一侧贴土，另一侧卷起，保留可从顶部看见的深绿长短边。
    plant.arch((0.3, 0.8, -0.7), EAST, 7.2, 7.55, "spring/frill", 45, 0)
    plant.arch((-0.65, 0.6, 0.4), SOUTH, 8.05, 7.2, "jade/curl", 45, -22.5, mirror=True)
    plant.arch((-0.3, 1.3, 0.35), WEST, 7.65, 6.65, "spring/frill", 45, 22.5, mirror=True)
    plant.arch((0.9, 1.1, -0.4), NORTH, 6.6, 7.5, "spring/frill", 67.5, 0)
    plant.arch((1.45, 1.9, 0.95), SOUTH, 6.85, 6.1, "spring/frill", 45, 90)
    plant.arch((-1.35, 1.8, -1.55), WEST, 6.15, 5.7, "spring/curl", 45, 67.5, mirror=True)
    # 四片卷叶先沿着菜心向上，再向内包裹，折角不齐让中央露出弯曲的亮缝。
    for direction, length in zip(DIRECTIONS, (6.6, 7.2, 6.85, 7.55)):
        base = offset((0, 1.45, 0), direction, 0.95, 0.08 * direction)
        plant.leaf(base, direction, length + 0.65, 6.8, "lime/curl", 67.5)
        shoulder = offset((0, 4.05, 0), direction, 2.35, 0.1 * direction)
        plant.arch(
            shoulder, (direction + 2) % 4, length, 6.15, "lime/frill", 67.5, 22.5, mirror=direction in (WEST, SOUTH)
        )
    plant.leaf((0.3, 6.75, 0.65), NORTH, 4.45, 3.8, "light/curl", 45)
    plant.leaf((-0.4, 6.7, -0.5), SOUTH, 3.55, 4.05, "light/frill", 45, mirror=True)


def _leaf_lettuce(plant: Plant) -> None:
    """将长叶集中到一条扁叶鞘上，让两侧老叶自然垂出。

    Args:
        plant: 待填充的非空油麦菜模型。
    """
    tip = plant.stem(ROOT, 2.3, 1.8, "silver")
    _rosette(plant, 0.65, "spring/curl", (10.6, 8.6, 11.0, 9.1), 4.8, 67.5, 22.5)
    # 两排长叶向不同方向斜展，正面形成开口扇，侧面仍可看到成束叶鞘。
    for direction, depth, length in ((EAST, -0.7, 12.8), (WEST, 0.6, 11.9)):
        plant.leaf((0, 1.0, depth), direction, length, 4.7, "lime/ribbed", 67.5)
        # 直立的两片内叶分居叶鞘两侧，底部不在同一竖直平面。
        start = offset((0, 1.3, -depth), direction, 0.45)
        plant.arch(start, direction, length - 1.25, 5.1, "lime/curl", 90, 45, mirror=True)
    plant.leaf(tip, NORTH, 9.6, 4.2, "light/ribbed", 67.5)
    plant.leaf(tip, SOUTH, 8.2, 3.7, "lime/ribbed", 67.5, mirror=True)
    _side_leaves(plant, 1.35, WEST, "spring/curl", 6.5, "silver")


def _chinese_cabbage(plant: Plant) -> None:
    """用乳白粗叶柄承托外层，菜心高而紧实。

    Args:
        plant: 待填充的非空大白菜模型。
    """
    plant.box(ROOT, 3.6, 3.2, "silver/ribs", 3.1)
    plant.box((0, 3.2, 0), 3.9, 6.5, "light/ribs", 3.8)
    # 外叶的白肋从根肩伸出，越靠近顶部越垂直，留出正面的两道白色亮带。
    for direction, length in zip(DIRECTIONS, (7.4, 6.4, 7.0, 7.9)):
        start = offset((0, 0.7, 0), direction, 1.25)
        shoulder = plant.branch(start, direction, 1.56, 1.78, "ivory", 67.5)
        plant.arch(shoulder, direction, length, 6.8, "spring/ribbed", 67.5, 90, mirror=direction in (WEST, NORTH))
        # 两片最外层白肋延伸至叶面中段，露出叶肉与主脉的分界。
        if direction in (NORTH, SOUTH):
            plant.branch(shoulder, direction, 1.2, 0.85, "ivory", 67.5)
    _rosette(plant, 1.7, "lime/ribbed", (10.6, 10.1, 9.9, 11.3), 6.2, 67.5)
    # 下部未包紧的老叶绕过白肋，朝对角展开而不遮挡正面的白色叶柄。
    plant.arch((1.3, 1.35, 1.15), SOUTH, 7.4, 5.2, "spring/curl", 67.5, 22.5)
    plant.arch((-1.5, 1.4, 1.25), WEST, 7.9, 5.4, "spring/curl", 67.5, 45, mirror=True)
    plant.arch((1.3, 1.55, -1.2), EAST, 7.5, 5.35, "spring/curl", 67.5, 22.5, mirror=True)
    plant.arch((0.2, 8.4, -1.8), SOUTH, 5.0, 4.6, "light/curl", 67.5, 22.5)
    plant.arch((-0.6, 8.8, 1.85), NORTH, 4.7, 4.3, "lime/curl", 67.5, 0, mirror=True)


def _kale(plant: Plant) -> None:
    """露出较高的青茎，青蓝色重瓣叶从下往上逐渐立起。

    Args:
        plant: 待填充的非空羽衣甘蓝模型。
    """
    plant.stem(ROOT, 8.0, 1.2, "sage")
    _rosette(plant, 2.4, "blue/frill", (7.3, 7.9, 6.6, 7.2), 6.2, 45, -45)
    _rosette(plant, 5.2, "sage/frill", (8.4, 6.6, 7.6, 8.3), 6.9, 45, 22.5)
    _side_leaves(plant, 3.65, NORTH, "blue/frill", 6.0, "sage")
    _side_leaves(plant, 5.15, EAST, "sage/frill", 5.55, "sage")
    _rosette(plant, 7.45, "jade/curl", (5.6, 5.9, 6.45, 4.65), 4.8, 67.5)


def _endive(plant: Plant) -> None:
    """让狭窄的羽裂叶环绕白色嫩心，外圈边缘垂向地面。

    Args:
        plant: 待填充的非空苦苣模型。
    """
    plant.stem(ROOT, 3.35, 1.9, "silver")
    _rosette(plant, 0.5, "olive/lace", (8.35, 8.1, 8.05, 7.6), 7.2, 45, -22.5)
    _rosette(plant, 1.05, "lime/lace", (9.3, 7.65, 8.7, 8.0), 5.6, 67.5, 22.5)
    _side_leaves(plant, 1.7, EAST, "lime/lace", 6.3, "silver")
    _side_leaves(plant, 2.3, SOUTH, "light/frill", 6.5, "silver")
    _rosette(plant, 2.9, "light/frill", (6.8, 5.45, 6.4, 7.65), 5.3, 67.5)


def _mustard_green(plant: Plant) -> None:
    """将不等高的厚阔叶向外翻，让浅色叶柄在底部连成一束。

    Args:
        plant: 待填充的非空芥菜模型。
    """
    core = plant.stem(ROOT, 3.75, 2.5, "light")
    # 老叶的长柄与幼叶分层，背面高于正面，保留能从斜上方看见的浅色中心。
    for direction, reach, length in ((WEST, 1.6, 7.4), (NORTH, 2.45, 7.1), (EAST, 1.95, 6.1), (SOUTH, 1.2, 6.3)):
        start = offset((0, 0.65, 0), (direction + 1) % 4, 0.4, direction * 0.1)
        shoulder = plant.branch(start, direction, reach, 1.4, "silver", 67.5)
        plant.arch(shoulder, direction, length, 7.4, "olive/ribbed", 67.5, 22.5, mirror=direction in (EAST, NORTH))
    _rosette(plant, 2.75, "lime/ribbed", (9.6, 7.2, 8.3, 8.55), 6.0, 67.5)
    _side_leaves(plant, 1.8, SOUTH, "olive/ribbed", 6.25, "silver")
    _side_leaves(plant, 2.4, WEST, "lime/ribbed", 6.8, "silver")
    plant.leaf(core, WEST, 6.9, 4.5, "light/ribbed", 90)


def _celery(plant: Plant) -> None:
    """从粗白叶鞘向四面分出有棱的淡色长柄，顶部舒展三裂叶。

    Args:
        plant: 待填充的非空芹菜模型。
    """
    foot = plant.stem(ROOT, 1.9, 2.65, "silver")
    crown = plant.stem(foot, 7.7, 1.2, "light")
    # 柄端三片小叶分向外、侧、上方，透过叶丛能够看到白绿色长柄。
    for direction, reach in zip(DIRECTIONS, (2.4, 1.95, 2.95, 2.75)):
        start = offset((0, 1.1, 0), direction, 0.72)
        tip = plant.branch(start, direction, reach, 1.12, "silver", 67.5)
        plant.leaf(tip, direction, 5.1, 4.9, "spring/trefoil", 45)
        plant.leaf(tip, (direction + 1) % 4, 4.65, 4.7, "jade/trefoil", 22.5, mirror=True)
        plant.leaf(tip, (direction - 1) % 4, 4.2, 3.9, "spring/sprig", 67.5)
    plant.leaf(crown, WEST, 5.1, 5.7, "lime/trefoil", 67.5)
    plant.leaf(crown, NORTH, 4.1, 4.0, "spring/trefoil", 45, mirror=True)


def _coriander(plant: Plant) -> None:
    """用稀疏的小扇叶表现轻薄的香菜，留出枝杈间的负形。

    Args:
        plant: 待填充的非空香菜模型。
    """
    plant.stem(ROOT, 1.6, 1.25, "light")
    # 相邻分枝一高一低，叶端保留三片圆瓣，便于和厚密的欧芹区分。
    for direction, reach in zip(DIRECTIONS, (2.85, 1.75, 3.0, 2.35)):
        start = offset((0, 0.7, 0), (direction + 1) % 4, 0.32, direction * 0.14)
        tip = plant.branch(start, direction, reach, 0.48, "olive", 67.5)
        plant.leaf(tip, direction, 4.7, 4.7, "olive/trefoil", 22.5)
        plant.leaf(tip, (direction + 1) % 4, 4.8, 4.5, "lime/trefoil", 45, mirror=True)
        plant.leaf(tip, (direction - 1) % 4, 3.8, 3.9, "olive/sprig", 0)
    shoot = plant.stem((0, 1.6, 0), 5.45, 0.5, "stem")
    plant.leaf(shoot, NORTH, 4.9, 5.2, "lime/trefoil", 67.5)
    plant.leaf(shoot, WEST, 3.7, 4.3, "olive/trefoil", 45, mirror=True)
    _side_leaves(plant, 3.2, EAST, "olive/trefoil", 4.45, "olive")


def _parsley(plant: Plant) -> None:
    """从短柄侧面分出浓绿卷叶束，外层压低，中心抽起细碎新叶。

    Args:
        plant: 待填充的非空欧芹模型。
    """
    plant.stem(ROOT, 4.4, 1.0, "jade")
    # 叶束从四根短柄往两边散开，分层叠成一蓬深绿的碎叶。
    for direction, reach in zip(DIRECTIONS, (2.4, 1.85, 2.65, 2.25)):
        start = offset((0, 0.85, 0), (direction + 1) % 4, 0.19, direction * 0.09)
        tip = plant.branch(start, direction, reach, 0.65, "stem", 67.5)
        plant.arch(tip, direction, 5.45, 5.8, "pine/lace", 22.5, -45)
        plant.leaf(tip, (direction - 1) % 4, 5.6, 5.6, "jade/sprig", 22.5, mirror=True)
        plant.leaf(tip, (direction + 1) % 4, 4.75, 5.5, "spring/lace", 45)
    _rosette(plant, 3.9, "jade/lace", (6.35, 4.8, 5.95, 6.85), 5.1, 67.5)
    _side_leaves(plant, 2.15, SOUTH, "pine/lace", 5.85, "stem")


def _water_spinach(plant: Plant) -> None:
    """沿地面生出侧蔓，让两根错开的空心茎挑起箭形叶。

    Args:
        plant: 待填充的非空空心菜模型。
    """
    fork = plant.stem(ROOT, 4.7, 0.9, "pine")
    runner = plant.branch((0, 0.6, 0), SOUTH, 3.55, 0.74, "jade", 0)
    low = plant.branch(runner, WEST, 2.25, 0.72, "jade", 45)
    plant.leaf(low, WEST, 5.6, 3.3, "pine/arrow", 22.5)
    plant.leaf(low, SOUTH, 5.0, 3.8, "jade/arrow", 45)
    plant.leaf(runner, EAST, 6.65, 3.55, "jade/arrow", 67.5, mirror=True)
    # 匍匐侧蔓在第二个节上重新向上抽枝，交替生出的箭叶填补两根主蔓之间的空隙。
    tendril = plant.stem(low, 2.45, 0.56, "jade")
    plant.arch(tendril, EAST, 6.6, 4.3, "pine/arrow", 45, -22.5)
    plant.leaf(tendril, WEST, 5.3, 4.15, "jade/arrow", 45, mirror=True)
    plant.leaf((0, 3.75, 0), EAST, 6.35, 4.68, "jade/arrow", 22.5)
    _side_leaves(plant, 2.05, NORTH, "jade/arrow", 6.1, "jade")
    # 叶片从两条高茎的节间隔级生出，长的叶尖向下弯，嫩叶伸向上方。
    for direction, reach, length in ((EAST, 3.1, 3.55), (WEST, 2.3, 2.8)):
        start = offset(fork, (direction + 1) % 4, 0.2, -direction * 0.2)
        node = plant.branch(start, direction, reach, 0.74, "pine", 45)
        tip = plant.stem(node, length, 0.7, "jade")
        plant.arch(node, (direction - 1) % 4, 7.1, 4.3, "pine/arrow", 22.5, -45)
        plant.leaf(node, direction, 5.5, 4.7, "jade/arrow", 45)
        plant.leaf(tip, (direction + 1) % 4, 6.35, 4.75, "jade/arrow", 22.5)
        plant.leaf(tip, direction, 4.8, 3.9, "spring/arrow", 67.5, mirror=True)
    plant.leaf(fork, NORTH, 6.5, 4.55, "jade/arrow", 67.5)


def _garland_chrysanthemum(plant: Plant) -> None:
    """用高低两朵白瓣黄心菊和未开的侧蕾标记抽薹的茼蒿。

    Args:
        plant: 待填充的非空茼蒿模型。
    """
    top = plant.stem(ROOT, 13.45, 0.74, "stem")
    _rosette(plant, 1.6, "jade/oak", (8.45, 7.8, 8.2, 7.6), 5.6, 45)
    _rosette(plant, 4.6, "spring/oak", (7.4, 6.55, 7.05, 6.9), 4.9, 45)
    _side_leaves(plant, 3.55, WEST, "jade/oak", 5.65, "stem")
    side = plant.branch((0, 6.35, 0), EAST, 3.9, 0.56, "stem", 45)
    bud = plant.branch((0, 8.1, 0), WEST, 3.1, 0.46, "stem", 45)
    plant.leaf(side, NORTH, 3.85, 3.1, "spring/lace", 22.5)
    plant.leaf((0, 9.55, 0), SOUTH, 4.3, 3.15, "spring/oak", 22.5)
    plant.flower(top, "ivory", 1.28)
    plant.flower(side, "snow", 0.94)
    plant.box(bud, 1.15, 1.3, "lime", top="ivory")


def _fennel(plant: Plant) -> None:
    """在层叠的白色球茎上分出羽状细叶和黄绿伞形花序。

    Args:
        plant: 待填充的非空茴香模型。
    """
    plant.box(ROOT, 2.95, 2.5, "silver/ribs", 2.5)
    plant.box((0.2, 2.5, 0), 2.35, 1.15, "light/ribs", 2.25)
    # 外侧两层白色叶鞘抱住球茎，底宽顶窄，在长叶下方露出两条浅色亮边。
    for direction in (EAST, WEST):
        foot = offset((0, 0.3, 0), direction, 1.8)
        plant.box(foot, 1.05, 2.85, "ivory/stalk", 1.85, rotation=lean(foot, direction, -22.5))
    fork = plant.stem((0.2, 3.65, 0), 6.25, 0.65, "olive")
    # 细丝叶分布在球茎两侧和主轴中段，顶上的三朵小伞不被高叶遮挡。
    for direction, reach in zip(DIRECTIONS, (2.75, 1.6, 2.5, 2.15)):
        start = offset((0, 2.15, 0), (direction + 1) % 4, 0.48)
        tip = plant.branch(start, direction, reach, 0.6, "stem", 67.5)
        plant.leaf(tip, direction, 6.25, 5.1, "olive/feather", 45)
        plant.leaf(tip, (direction + 1) % 4, 5.8, 4.25, "lime/feather", 22.5, mirror=True)
    # 三把小伞的花盘用浅色籽粒纹表现密集花蕾，花心略微突起。
    for direction, reach in ((EAST, 2.85), (NORTH, 2.5), (WEST, 2.75)):
        start = offset(fork, (direction + 1) % 4, 0.23, -0.18)
        stalk = plant.branch(start, direction, reach, 0.47, "olive", 45)
        plant.box(stalk, 1.8, 0.45, "light/ribs", 1.55, top="sun/grain")
        plant.box(offset(stalk, direction, 0.15, 0.45), 0.95, 0.35, "sun/grain", 0.8)


def _chives(plant: Plant) -> None:
    """从深绿拱叶中抽一枝紫色小花球，旁边留一根较低的花蕾。

    Args:
        plant: 待填充的非空韭菜模型。
    """
    scape = plant.stem(ROOT, 12.75, 0.55, "stem")
    # 簇生韭叶从贴地小叶鞘抽出，不同长度的叶尖从底部到花梗上半段错开。
    for direction, length in zip(DIRECTIONS, (10.5, 9.6, 10.7, 9.9)):
        foot = offset(ROOT, direction, 0.86)
        tip = plant.stem(foot, 1.2, 0.74, "jade")
        plant.arch(tip, direction, length, 4.3, "jade/tuft", 90, 22.5)
        plant.leaf(tip, (direction + 1) % 4, length + 1.85, 2.95, "pine/sword", 67.5, mirror=True)
        plant.leaf(tip, (direction - 1) % 4, length * 0.8, 4.35, "jade/tuft", 45)
    stalk = plant.branch((0, 1.2, 0), WEST, 3.8, 0.45, "stem", 67.5)
    plant.box(stalk, 0.95, 1.45, "lilac", top="snow")
    # 花被从花梗顶端向两侧聚成小球，浅色只用于朝上的新花。
    plant.box(scape, 2.85, 1.15, "lilac/grain", 1.72)
    plant.box((0.08, 12.91, -0.15), 1.5, 1.04, "lilac/grain", 2.67)
    plant.box((-0.1, 13.9, 0.12), 2.13, 0.82, "lilac/grain", 1.85)
    plant.box((0.33, 14.72, 0.21), 0.77, 0.43, "snow/matte")


def _lemongrass(plant: Plant) -> None:
    """用浅色粗叶鞘托起密集长叶，外圈深叶弯向地面，中央亮叶直立。

    Args:
        plant: 待填充的非空香茅模型。
    """
    heart = plant.stem(ROOT, 2.7, 1.1, "light")
    # 每根分蘖的外叶下弯，中层斜展，内叶直伸，以弯折程度区分各层。
    for direction, height, reach in ((EAST, 1.8, 10.8), (SOUTH, 1.5, 9.7), (WEST, 2.25, 10.3), (NORTH, 2, 9.4)):
        sheath = plant.stem(offset(ROOT, direction, 1.15), height, 0.95, "light")
        plant.arch(sheath, direction, reach - 1.1, 4.2, "olive/tuft", 67.5, -22.5)
        # 每对叶鞘的中层长叶从外缘抽起，避开穿过根心的两张直立叶面。
        side = (direction + 1) % 4
        plant.arch(offset(sheath, side, 0.3), side, reach + 1.0, 3.6, "lime/blade", 90, 45, mirror=True)
        plant.leaf(sheath, (direction - 1) % 4, reach + 1.6, 3.9, "olive/sword", 67.5)
    plant.leaf(heart, SOUTH, 12.3, 4.6, "lime/tuft", 90)
    plant.leaf(heart, EAST, 11.4, 3.6, "lime/sword", 90, mirror=True)


def _amaranth(plant: Plant) -> None:
    """让红色圆锥花穗高出暗紫叶冠，主穗两侧错开短穗。

    Args:
        plant: 待填充的非空苋菜模型。
    """
    crown = plant.stem(ROOT, 10.3, 0.85, "wine")
    _rosette(plant, 1.2, "wine/spade", (6.9, 7.15, 7.4, 6.2), 5.0, 45, -22.5)
    _side_leaves(plant, 3.0, EAST, "wine/spade", 5.6, "wine")
    _side_leaves(plant, 4.35, NORTH, "rose/spade", 4.7, "wine")
    # 叶片沿红色茎交替伸出，下部深，往上收窄并露出粉红的叶面。
    for direction, height, length in ((EAST, 4, 7.6), (SOUTH, 5.0, 6.4), (WEST, 5.8, 7.2), (NORTH, 6.4, 5.5)):
        plant.leaf((0, height, 0), direction, length, 5.3, "wine/spade", 45)
    plant.leaf((0, 8.45, 0), SOUTH, 4.65, 3.2, "rose/spade", 45)
    plant.leaf((0, 8.8, 0), NORTH, 3.95, 3.35, "rose/spade", 67.5, mirror=True)
    plant.box(crown, 1.9, 3.3, "wine/grain", 1.75)
    plant.box((0, 13.6, 0), 1.2, 1.75, "rose/grain")
    # 两个偏生穗避开正面嫩叶，主穗保持最高。
    for direction, reach in ((EAST, 2.85), (WEST, 2.1)):
        start = offset((0, 7.6, 0), (direction + 1) % 4, 0.2)
        flower = plant.branch(start, direction, reach, 0.47, "wine", 45)
        plant.box(flower, 1.0, reach, "rose/grain", rotation=lean(flower, direction, 22.5))


def _basil(plant: Plant) -> None:
    """在光滑阔叶上方留一穗白色小花，嫩叶在花序下成对伸出。

    Args:
        plant: 待填充的非空罗勒模型。
    """
    plant.stem(ROOT, 13.6, 0.68, "stem")
    _side_leaves(plant, 1.45, SOUTH, "jade/oval", 5.4, "stem")
    # 每层对生叶绕茎转九十度，越接近花穗叶片越小。
    for direction, height, length, width in (
        (EAST, 2.0, 7.45, 5.25),
        (SOUTH, 4.4, 7.65, 5.6),
        (EAST, 6.55, 6.85, 5.4),
        (SOUTH, 8.1, 5.5, 4.3),
    ):
        plant.arch((0, height, 0), direction, length, width, "jade/oval", 45, -22.5)
        plant.arch((0, height + 0.25, 0), direction + 2, length - 0.6, width, "spring/oval", 45, 0, mirror=True)
    plant.leaf((0, 9.75, 0), WEST, 4.4, 3.4, "lime/oval", 22.5)
    plant.leaf((0, 9.55, 0), EAST, 3.9, 3.0, "lime/oval", 45, mirror=True)
    # 轮生小花间留出一截花梗，使花序即使缩小时也能分清层次。
    plant.flower((0.58, 11.45, -0.4), "snow", 0.81, "light")
    plant.flower((-0.47, 12.75, 0.3), "snow", 0.68, "light")
    plant.box((0, 13.6, 0), 0.85, 0.8, "snow/matte")


def _mint(plant: Plant) -> None:
    """让两条高低不同的薄荷枝携带冷绿色齿叶和淡紫色塔状花序。

    Args:
        plant: 待填充的非空薄荷模型。
    """
    branch = plant.stem(ROOT, 2.15, 0.8, "jade")
    _rosette(plant, 0.7, "jade/serrated", (6.1, 6.5, 6.8, 5.8), 4.5, 45)
    # 双枝之间只在上方保留较窄的小叶，避免把两条枝干包成一团。
    for direction, reach, height in ((WEST, 2.9, 6.4), (EAST, 2.35, 4.9)):
        start = offset(branch, (direction + 1) % 4, 0.29, -0.1)
        base = plant.branch(start, direction, reach, 0.65, "jade", 45)
        head = plant.stem(base, height, 0.57, "mint")
        plant.leaf(base, direction, 4.65, 4.5, "mint/serrated", 22.5)
        plant.leaf(base, SOUTH, 5.5, 4.2, "mint/serrated", 22.5, mirror=True)
        plant.leaf(base, NORTH, 5.9, 4.7, "jade/serrated", 45)
        node = offset(base, direction, 0, height * 0.48)
        plant.leaf(node, direction, 4.65, 4.7, "mint/serrated", 45)
        plant.leaf(node, (direction + 2) % 4, 3.4, 3.15, "mint/serrated", 45, mirror=True)
        plant.leaf(head, (direction + 1) % 4, 3.5, 3.4, "mint/serrated", 22.5)
        plant.leaf(head, (direction - 1) % 4, 3.15, 3.1, "mint/serrated", 45)
        plant.box(head, 1.35, 1.65, "lilac/grain")
        plant.box(offset(head, direction, 0, 1.65), 0.84, 0.77, "lilac")


def _perilla(plant: Plant) -> None:
    """紫苏以宽阔的红紫色齿叶为主，顶芽和边角露出偏粉的新叶。

    Args:
        plant: 待填充的非空紫苏模型。
    """
    crown = plant.stem(ROOT, 10.05, 0.86, "wine")
    _side_leaves(plant, 1.2, NORTH, "aubergine/serrated", 5.3, "wine")
    _side_leaves(plant, 4.1, EAST, "wine/serrated", 5.6, "wine")
    # 下面两轮大叶舒展成十字，上面的叶片收窄，保留紫色叶背与红色叶面。
    for direction, height, length in ((WEST, 2.75, 7.65), (EAST, 3.0, 7.4), (SOUTH, 5.05, 7.4), (NORTH, 5.35, 8.0)):
        plant.arch(
            (0, height, 0),
            direction,
            length,
            7.6,
            "aubergine/serrated",
            45,
            -22.5,
            mirror=direction in (EAST, SOUTH),
        )
    plant.arch((0, 7.55, 0), WEST, 7.4, 6.9, "wine/serrated", 45, 0)
    plant.arch((0, 7.85, 0), EAST, 6.6, 6.65, "wine/serrated", 45, -22.5, mirror=True)
    plant.leaf(crown, NORTH, 5.9, 5.5, "wine/serrated", 45)
    plant.leaf(crown, SOUTH, 5.65, 5.35, "rose/serrated", 22.5, mirror=True)
    plant.leaf(crown, WEST, 3.8, 3.45, "rose/serrated", 67.5)


# 按作物注册顺序分派株型，便于生成器对照登记表检查漏项。
GREENS = {
    "spinach": _spinach,
    "lettuce": _lettuce,
    "leaf_lettuce": _leaf_lettuce,
    "chinese_cabbage": _chinese_cabbage,
    "kale": _kale,
    "celery": _celery,
    "coriander": _coriander,
    "chives": _chives,
    "water_spinach": _water_spinach,
    "garland_chrysanthemum": _garland_chrysanthemum,
    "endive": _endive,
    "mustard_green": _mustard_green,
    "amaranth": _amaranth,
    "basil": _basil,
    "mint": _mint,
    "parsley": _parsley,
    "fennel": _fennel,
    "perilla": _perilla,
    "lemongrass": _lemongrass,
}
