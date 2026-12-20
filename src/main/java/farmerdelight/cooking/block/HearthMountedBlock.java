package farmerdelight.cooking.block;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.base.HeatProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/**
 * 灶台承载的工作方块：只能放在灶台上，热源也只认下方灶台。
 */
public abstract class HearthMountedBlock extends HeatProcessingBlock {

    protected HearthMountedBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    /**
     * 判断下方是否为灶台。放置只要求灶台存在，是否点燃由加热判定单独处理。
     *
     * @param world 世界，不能为 null
     * @param pos   工作方块位置，不能为 null
     * @return 下方是灶台时返回 true
     */
    public static boolean hasHearthBelow(WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isOf(ModBlocks.HEARTH);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return hasHearthBelow(world, pos);
    }

//    @Override
//    protected BlockState getStateForNeighborUpdate(
//            BlockState state,
//            Direction direction,
//            BlockState neighborState,
//            WorldAccess world,
//            BlockPos pos,
//            BlockPos neighborPos
//    ) {
//        // 灶台被拆掉后，上方工作方块失去支撑，直接掉落
//        if (direction == Direction.DOWN && !canPlaceAt(state, world, pos)) {
//            return Blocks.AIR.getDefaultState();
//        }
//        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
//    }

    @Override
    public boolean isHeatSourceBelow(WorldView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        return below.isOf(ModBlocks.HEARTH) && HearthBlock.isHeating(below);
    }
}
