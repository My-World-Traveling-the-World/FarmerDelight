package farmerdelight.crop;

import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/** 裸苗最多长到第 3 阶段。只有消耗了藤架的双格植株可以继续攀爬。 */
public final class TrellisCropBlock extends TallCropBlock {
    TrellisCropBlock(Settings settings) {
        super(settings, true);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_AXIS);
    }

    @Override
    protected int growthLimit(WorldView world, BlockPos pos, BlockState root) {
        if (root.get(PART) == Part.LOWER && world.getBlockState(pos.up()) == root.with(PART, Part.UPPER)) {
            return getMaxAge();
        }
        return TALL_AGE - 1;
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(ModBlocks.TRELLIS.asItem())) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (state.get(PART) != Part.SINGLE || !world.isAir(pos.up())) return ItemActionResult.FAIL;
        Direction.Axis axis = player.getHorizontalFacing().rotateYClockwise().getAxis();
        return TrellisBlock.train(world, pos, state.with(Properties.HORIZONTAL_AXIS, axis), stack, player,
                SoundEvents.BLOCK_WOOD_PLACE);
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return TrellisBlock.rotateFrame(state, rotation);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(PART) == Part.SINGLE) return super.getOutlineShape(state, world, pos, context);
        return TrellisBlock.frameShape(state);
    }
}
