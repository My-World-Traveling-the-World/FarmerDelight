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
    static final TagKey<Block> WILD_SOILS = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("wild_crop_soils"));

    HarvestKitWildCropBlock(AbstractBlock.Settings settings) {
        super(StatusEffects.SATURATION, 1, settings);
    }

    @Override
    public boolean canPlantOnTop(BlockState ground, BlockView world, BlockPos pos) {
        return ground.isIn(WILD_SOILS) || super.canPlantOnTop(ground, world, pos);
    }
}
