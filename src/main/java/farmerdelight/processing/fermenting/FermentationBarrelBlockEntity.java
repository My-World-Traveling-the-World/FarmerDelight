package farmerdelight.processing.fermenting;

import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.PassiveProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 发酵桶方块实体。
 */
public class FermentationBarrelBlockEntity extends PassiveProcessingBlockEntity {

    public FermentationBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FERMENTATION_BARREL, pos, state);
    }
}
