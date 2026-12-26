package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import vectorwing.farmersdelight.common.block.WildCropBlock;

/** 沿用农夫乐事的移植与扩散，允许数据包补充可支撑野生作物的地表土壤。 */
final class HarvestKitWildCropBlock extends WildCropBlock {
    /** 野生植株可额外扎根的地表标签。 */
    static final TagKey<Block> WILD_SOILS = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("wild_crop_soils"));

    /**
     * 创建可在野外生成和移植的作物。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    HarvestKitWildCropBlock(AbstractBlock.Settings settings) {
        super(StatusEffects.SATURATION, 1, settings);
    }

    /**
     * 检查野生植株的基底。
     *
     * @param ground 种植位置下方的方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @return 该地表是否允许种植
     */
    @Override
    public boolean canPlantOnTop(BlockState ground, BlockView world, BlockPos pos) {
        return ground.isIn(WILD_SOILS) || super.canPlantOnTop(ground, world, pos);
    }
}
