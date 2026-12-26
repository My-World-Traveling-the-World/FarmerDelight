package farmerdelight.processing;

import com.mojang.serialization.MapCodec;
import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import static farmerdelight.processing.FermentationBarrelPartBlock.MASTER;
import static farmerdelight.processing.FermentationBarrelPartBlock.PART;
import static farmerdelight.processing.FermentationBarrelPartBlock.offset;

/** 底层中心为旋转轴，所有部件的 facing 均指向龙头。 */
public final class FermentationBarrelBlock extends PreservingBlock {
    private static final MapCodec<FermentationBarrelBlock> CODEC = createCodec(FermentationBarrelBlock::new);
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    public FermentationBarrelBlock(Settings settings) {
        super(PreservingRecipe.Method.FERMENTING, settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<FermentationBarrelBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    static int turns(Direction facing) {
        return (facing.getHorizontal() + 2) % 4;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.with(FACING, mirror.apply(state.get(FACING)));
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return FermentationBarrelPartBlock.shape(state, MASTER);
    }

    private BlockState partState(int index, Direction facing) {
        return (index == MASTER ? getDefaultState()
                : ModBlocks.FERMENTATION_BARREL_PART.getDefaultState().with(PART, index)).with(FACING, facing);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        World world = context.getWorld();
        BlockPos base = context.getBlockPos();
        Direction facing = context.getHorizontalPlayerFacing().getOpposite();
        for (int i = 0; i < 27; i++) {
            BlockPos cell = base.add(offset(i, facing));
            if (world.isOutOfHeightLimit(cell) || !world.getWorldBorder().contains(cell)
                    || !world.getBlockState(cell).isAir()
                    || !world.canPlace(partState(i, facing), cell, ShapeContext.absent())) return null;
        }
        return partState(MASTER, facing);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world.isClient) return;
        Direction facing = state.get(FACING);
        for (int i = 0; i < 27; i++) {
            if (i == MASTER) continue;
            BlockPos cell = pos.add(offset(i, facing));
            if (!world.isAir(cell) || !world.setBlockState(cell, partState(i, facing), Block.NOTIFY_ALL)) {
                world.breakBlock(pos, !(placer instanceof PlayerEntity player && player.isCreative()));
                return;
            }
        }
    }

    static void updateParts(World world, BlockPos base, Direction facing, int stage) {
        for (int i = 0; i < 27; i++) {
            if (i == MASTER) continue;
            BlockPos cell = base.add(offset(i, facing));
            BlockState part = world.getBlockState(cell);
            if (part.isOf(ModBlocks.FERMENTATION_BARREL_PART) && part.get(PART) == i && part.get(FACING) == facing) {
                world.setBlockState(cell, stage < 0 ? Blocks.AIR.getDefaultState() : part.with(STAGE, stage),
                        Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity barrel) {
            BlockPos front = pos.offset(state.get(FACING));
            BlockPos cell = hit.getBlockPos();
            boolean legacy = world.isAir(front);
            boolean tap = legacy || cell.equals(front) || (cell.equals(front.up())
                    && hit.getPos().y - pos.getY() <= 23.5 / 16);
            boolean lid = legacy || (cell.getY() == pos.getY() + 2 && hit.getSide() == Direction.UP);
            barrel.useBarrel(server, player, tap, lid);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || state.get(STAGE) == 0) return null;
        return validateTicker(type, ModBlocks.PRESERVING,
                (level, pos, current, barrel) -> barrel.tickPour((ServerWorld) level));
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock()) && !world.isClient) updateParts(world, pos, state.get(FACING), -1);
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
