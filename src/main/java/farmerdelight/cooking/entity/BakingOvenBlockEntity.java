package farmerdelight.cooking.entity;

import farmerdelight.cooking.CookingStation;
import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.HeatProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 烘焙炉方块实体。
 */
public class BakingOvenBlockEntity extends HeatProcessingBlockEntity {

    public BakingOvenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BAKING_OVEN, pos, state);
    }

    /**
     * @return 本设备对应的烹饪站点
     */
    public CookingStation getStation() {
        return CookingStation.BAKING_OVEN;
    }
}
