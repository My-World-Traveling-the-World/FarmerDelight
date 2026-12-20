package farmerdelight.processing.base;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;

/**
 * 被动加工方块实体：不需要热源，部分设备可要求露天或通风。
 */
public abstract class PassiveProcessingBlockEntity extends TimedRecipeBlockEntity {

    protected PassiveProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * 是否要求露天或通风。默认不要求。
     *
     * @return 需要露天时返回 true
     */
    protected boolean requiresSkyOrVentilation() {
        return false;
    }

    @Override
    protected boolean canProcess() {
        if (requiresSkyOrVentilation() && world != null && !world.isSkyVisible(pos.up())) {
            return false;
        }
        return super.canProcess();
    }
}
