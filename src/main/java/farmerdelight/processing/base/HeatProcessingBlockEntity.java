package farmerdelight.processing.base;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 加热加工方块实体：没有热源时暂停进度，工作状态写入原版 lit。
 */
public abstract class HeatProcessingBlockEntity extends TimedRecipeBlockEntity {

    protected HeatProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * 判断当前是否具备加热条件。自带热源的设备直接通过；其余设备检查下方热源。
     *
     * @return 可以加热时返回 true
     */
    protected boolean isHeatSourceAvailable() {
        if (world == null) {
            return false;
        }
        if (world.getBlockState(pos).getBlock() instanceof HeatProcessingBlock heatProcessingBlock) {
            if (!heatProcessingBlock.requiresExternalHeat()) {
                return true;
            }
            return heatProcessingBlock.isHeatSourceBelow(world, pos);
        }
        return false;
    }

    /**
     * 按是否正在加工更新 lit 状态。
     *
     * @param world  世界，不能为 null
     * @param pos    位置，不能为 null
     * @param state  当前状态，不能为 null
     * @param active 是否处于加工中
     */
    protected void updateLitBlockState(World world, BlockPos pos, BlockState state, boolean active) {
        if (state.contains(Properties.LIT) && state.get(Properties.LIT) != active) {
            world.setBlockState(pos, state.with(Properties.LIT, active));
        }
    }

    @Override
    protected boolean canProcess() {
        return isHeatSourceAvailable() && super.canProcess();
    }

    @Override
    public void tick(World world, BlockPos pos, BlockState state) {
        boolean processing = canProcess();
        updateLitBlockState(world, pos, state, processing);
        super.tick(world, pos, state);
    }
}
