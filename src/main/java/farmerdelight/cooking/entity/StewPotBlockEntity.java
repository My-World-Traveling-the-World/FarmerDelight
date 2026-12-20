package farmerdelight.cooking.entity;

import farmerdelight.cooking.CookingStation;
import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.processing.base.HeatProcessingBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/**
 * 炖锅方块实体。
 */
public class StewPotBlockEntity extends HeatProcessingBlockEntity {

    public StewPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STEW_POT, pos, state);
    }

    /**
     * @return 本设备对应的烹饪站点
     */
    public CookingStation getStation() {
        return CookingStation.STEW_POT;
    }
}
