package farmerdelight.processing.drying;

import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.PassiveProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 风干架方块实体：需要露天，按烘干配方计时。
 */
public class DryingRackBlockEntity extends PassiveProcessingBlockEntity {

    public DryingRackBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRYING_RACK, pos, state);
    }

    @Override
    protected boolean requiresSkyOrVentilation() {
        return true;
    }
}
