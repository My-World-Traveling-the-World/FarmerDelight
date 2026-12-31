"""按 ModCrops 的登记顺序导出野生方块资源。使用 --check 只核对，不写入资源。"""

import argparse
import json
import math
import re
from itertools import product
from pathlib import Path

from fruit import FRUIT
from greens import GREENS
from legumes import LEGUMES
from palette import Atlas
from PIL import Image
from plant import Plant
from produce import PRODUCE
from roots import ROOTS
from special import SPECIAL

# 从脚本位置定位源码，避免从其他目录启动时生成到错误的资源包。
MAIN = Path(__file__).resolve().parents[2] / "src/main"
ASSETS = MAIN / "resources/assets/harvestkit"
REGISTRY = MAIN / "java/farmerdelight/crop/ModCrops.java"
# 野生植株的材质独立于八阶段耕地模型和物品图标。
ATLAS_PATH = ASSETS / "textures/block/wild_crops.png"
# 四位小数的导出精度会产生微小的旋转误差，单位为 1/16 格。
TOLERANCE = 0.0002


def registered_crops() -> list[str]:
    """从注册调用中提取资源词根，保持每次分配共享图集的顺序一致。

    Returns:
        依登记顺序排列的非空作物 ID 列表，不含 wild_ 前缀。
    Raises:
        ValueError: 注册表为空或作物 ID 重复。
    """
    source = REGISTRY.read_text(encoding="utf-8")
    names = re.findall(r'\bspec\s*\(\s*"([a-z0-9_]+)"\s*,', source)
    # 注册写法改变时提前退出，避免误生成空图集。
    if not names or len(names) != len(set(names)):
        raise ValueError("ModCrops 中缺少有效的作物登记或存在重复 ID")
    return names


def check_icon(name: str) -> str:
    """确认整株物品仍用原来的二维贴图，同图也提供方块破坏粒子。

    Args:
        name: 注册过的非空作物 ID，不含 wild_ 前缀。
    Returns:
        带命名空间的成熟阶段贴图路径。
    Raises:
        ValueError: 物品模型、纹理引用或贴图尺寸不符合约定。
    """
    path = ASSETS / f"models/item/wild_{name}.json"
    item = json.loads(path.read_text(encoding="utf-8"))
    sprite = f"harvestkit:block/{name}_stage7"
    if item.get("parent") != "minecraft:item/generated" or item.get("textures", {}).get("layer0") != sprite:
        raise ValueError(f"{path} 应使用独立物品图标 {sprite}")
    with Image.open(ASSETS / f"textures/block/{name}_stage7.png") as icon:
        if icon.size != (16, 16) or not icon.convert("RGBA").getbbox():
            raise ValueError(f"{sprite} 应是非空的 16×16 贴图")
    return sprite


def check_geometry(name: str, elements: list[dict]) -> None:
    """逐面核对纹理范围，用旋转后的顶点判断模型是否落地且在一格内。

    Args:
        name: 非空作物词根，用于定位问题。
        elements: 按模型顺序排列的方块元素，不能为 None。
    Raises:
        ValueError: 模型悬空、越界或使用无效纹理坐标。
    """
    grounded = False
    for index, element in enumerate(elements):
        label = f"wild_{name} 第 {index + 1} 个元素"
        for face in element["faces"].values():
            u, v, end_u, end_v = face["uv"]
            # 双面叶的背面允许反向取样，但不允许退化到零面积。
            if u == end_u or v == end_v or not all(0 <= value <= 16 for value in face["uv"]):
                raise ValueError(f"{label} 的 UV 无效 {face}")
        turn = element.get("rotation")
        # 转轴之外的两个坐标按右手顺序排列，保持原版旋转角的正负方向。
        if turn:
            a, b = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[turn["axis"]]
            origin = turn["origin"]
            radians = math.radians(turn["angle"])
            cos, sin = math.cos(radians), math.sin(radians)
        for corner in product(*zip(element["from"], element["to"])):
            point = list(corner)
            if turn:
                x, y = point[a] - origin[a], point[b] - origin[b]
                point[a] = origin[a] + x * cos - y * sin
                point[b] = origin[b] + x * sin + y * cos
            if min(point) < -TOLERANCE or max(point) > 16 + TOLERANCE:
                raise ValueError(f"{label} 旋转后越界 {point}")
            grounded |= abs(point[1]) <= TOLERANCE
    if not grounded:
        raise ValueError(f"wild_{name} 缺少贴地的根部")


def model_json(particle: str, elements: list[dict]) -> str:
    """沿用耕地模型的排版，每个元素占一行，便于比较局部调整。

    Args:
        particle: 非空的破坏粒子纹理 ID。
        elements: 已完成裁面的非空元素列表。
    Returns:
        带末尾换行的完整方块模型 JSON 文本。
    """
    header = {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {"particle": particle, "plant": "harvestkit:block/wild_crops"},
    }
    rows = [json.dumps(element, separators=(",", ":"), allow_nan=False) for element in elements]
    prefix = json.dumps(header, indent=2).removesuffix("\n}")
    return prefix + ',\n  "elements": [\n    ' + ",\n    ".join(rows) + "\n  ]\n}\n"


def generate() -> tuple[dict[Path, str], Atlas]:
    """先在内存中生成全部模型，避免某个品种出错时把新旧 UV 混在一起。

    Returns:
        目标路径到 JSON 文本的映射，以及全部野生植株共用的像素图集。
    Raises:
        ValueError: 同一株型重复定义、与注册表不符或模型资源检查失败。
    """
    names = registered_crops()
    builders = {}
    for group in (GREENS, PRODUCE, ROOTS, LEGUMES, FRUIT, SPECIAL):
        if overlap := builders.keys() & group.keys():
            raise ValueError(f"重复的野生模型 {sorted(overlap)}")
        builders.update(group)
    if missing := builders.keys() ^ set(names):
        raise ValueError(f"模型与登记表不一致 {sorted(missing)}")
    atlas = Atlas()
    files = {}
    for name in names:
        sprite = check_icon(name)
        plant = Plant(atlas)
        builders[name](plant)
        plant.trim()
        check_geometry(name, plant.elements)
        block = f"wild_{name}"
        files[ASSETS / f"models/block/{block}.json"] = model_json(sprite, plant.elements)
        # 默认状态使用等权重的四个朝向，由客户端按方块位置选择，不新增存档属性。
        choices = [{"model": f"harvestkit:block/{block}", "y": angle} for angle in (0, 90, 180, 270)]
        files[ASSETS / f"blockstates/{block}.json"] = json.dumps({"variants": {"": choices}}, indent=2) + "\n"
    return files, atlas


def same_pixels(image: Image.Image) -> bool:
    """按 RGBA 像素比较图集，忽略不同 Pillow 版本的压缩差异。

    Args:
        image: 内存中生成的非空 RGBA 图集。
    Returns:
        已存在且大小、像素全部相同返回 True，缺失或损坏返回 False。
    """
    try:
        with Image.open(ATLAS_PATH) as saved:
            return saved.size == image.size and saved.convert("RGBA").tobytes() == image.tobytes()
    except OSError:
        return False


def main() -> None:
    """默认只写入变动的野生方块资源，检查模式列出所有过期文件。

    Raises:
        SystemExit: 检查模式发现资源缺失或与生成结果不同时返回非零退出码。
    """
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="仅检查资源是否与脚本一致")
    args = parser.parse_args()
    files, atlas = generate()
    changes = [
        path for path, data in files.items() if not path.is_file() or path.read_text(encoding="utf-8") != data
    ]
    # 图集可能单独发生配色变化，即使所有模型的 UV 未变也需要重新检查。
    if not same_pixels(atlas.image):
        changes.append(ATLAS_PATH)
    # 核对模式在写入之前统一报告过期路径，便于一次修补整批资源。
    if args.check and changes:
        raise SystemExit("野生资源缺失或过期\n" + "\n".join(str(path.relative_to(ASSETS)) for path in changes))
    # 输出仅限登记过的野生方块模型、状态和共享图集，绝不重写物品及耕地资源。
    for path in changes:
        if path == ATLAS_PATH:
            atlas.image.save(path, optimize=True)
        else:
            path.write_text(files[path], encoding="utf-8", newline="\n")
    print(f"野生作物 {len(files) // 2} 种，图集 {len(atlas.positions)} 个色块，更新 {len(changes)} 个文件。")


if __name__ == "__main__":
    main()
