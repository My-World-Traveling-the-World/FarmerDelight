package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;

/**
 * 作物定义：一种作物的身份信息，是注册、战利品表与创造栏共用的单一数据源。
 *
 * @param id       作物 ID，命名空间为 harvestkit
 * @param category 作物分类，决定生食数值与地图颜色
 * @param block    作物方块
 * @param seeds    种子物品
 * @param fruit    收获物物品
 */
public record CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit) {
}
