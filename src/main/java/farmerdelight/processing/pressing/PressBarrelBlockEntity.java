package farmerdelight.processing.pressing;

import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.PassiveProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 压榨桶方块实体。
 */
public class PressBarrelBlockEntity extends PassiveProcessingBlockEntity {

    public PressBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRESS_BARREL, pos, state);
    }
}
