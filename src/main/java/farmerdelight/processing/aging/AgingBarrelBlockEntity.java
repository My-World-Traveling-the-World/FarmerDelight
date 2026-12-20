package farmerdelight.processing.aging;

import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.PassiveProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 陈化木桶方块实体。
 */
public class AgingBarrelBlockEntity extends PassiveProcessingBlockEntity {

    public AgingBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AGING_BARREL, pos, state);
    }
}
