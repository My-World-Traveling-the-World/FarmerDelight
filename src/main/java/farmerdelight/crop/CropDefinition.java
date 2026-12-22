package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;

/**
 * 关联同一作物的耕地形态、野生形态和物品，供掉落、世界生成和创造栏共用。
 *
 * @param id 作物在 {@code harvestkit} 下的资源 ID
 * @param category 决定生食属性和播种方式的分类
 * @param block 耕地上的作物方块
 * @param seeds 播种物，豆类与收获物为同一物品
 * @param fruit 成熟时的收获物
 * @param wild 可剪取和移植的野生植株
 * @param habitat 野生植株对气候和地表环境的适应条件
 */
public record CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit,
                             Block wild, WildHabitat habitat) {
}
