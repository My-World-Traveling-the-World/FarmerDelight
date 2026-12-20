package farmerdelight.cooking.entity;

import farmerdelight.cooking.CookingStation;
import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.HeatProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 蒸架方块实体。
 */
public class SteamerBlockEntity extends HeatProcessingBlockEntity {

    public SteamerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STEAMER, pos, state);
    }

    /**
     * @return 本设备对应的烹饪站点
     */
    public CookingStation getStation() {
        return CookingStation.STEAMER;
    }
}
