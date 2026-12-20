package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;

/**
 * 作物定义：一种作物的身份信息，是注册、战利品表与创造栏共用的单一数据源。
 *
 * @param id       作物 ID，命名空间为 harvestkit
 * @param category 作物分类，决定生食数值与地图颜色
 * @param block    作物方块
 * @param seeds    播种物，豆类与收获物为同一物品
 * @param fruit    收获物物品
 * @param wild     可剪取、移植的野生植株
 * @param wildBiomes 自然生成的群系标签
 */
public record CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit,
                             Block wild, TagKey<Biome> wildBiomes) {
    CropDefinition(Identifier id, CropCategory category, Block block, Item seeds, Item fruit, Block wild) {
        this(id, category, block, seeds, fruit, wild,
                TagKey.of(RegistryKeys.BIOME, id.withPrefixedPath("has_wild_")));
    }
}
