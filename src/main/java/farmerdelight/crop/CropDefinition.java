package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;

/**
 * 关联同一作物的耕地形态、野生形态和物品，供掉落、群系生成和创造栏共用。
 *
 * @param id 作物在 {@code harvestkit} 下的资源 ID，不能为 null
 * @param category 决定生食属性和播种方式的分类，不能为 null
 * @param block 耕地上的作物方块，不能为 null
 * @param seeds 播种物，豆类与收获物为同一物品，不能为 null
 * @param fruit 成熟时的收获物，不能为 null
 * @param wild 可剪取和移植的野生植株，不能为 null
 * @param wildBiomes 允许野生植株自然生成的群系标签，不能为 null
 */
public record CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit,
                             Block wild, TagKey<Biome> wildBiomes) {
    /**
     * 按 {@code has_wild_<作物路径>} 的约定派生群系标签，保留作物 ID 的命名空间。
     *
     * @param id 作物在 {@code harvestkit} 下的资源 ID，不能为 null
     * @param category 决定生食属性和播种方式的分类，不能为 null
     * @param block 耕地上的作物方块，不能为 null
     * @param seeds 播种物，豆类与收获物为同一物品，不能为 null
     * @param fruit 成熟时的收获物，不能为 null
     * @param wild 可剪取和移植的野生植株，不能为 null
     */
    CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit, Block wild) {
        this(id, category, block, seeds, fruit, wild,
                TagKey.of(RegistryKeys.BIOME, id.withPrefixedPath("has_wild_")));
    }
}
