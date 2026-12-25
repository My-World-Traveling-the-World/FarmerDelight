package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** The bottom center owns the batch. Preserve the original 0..8 bottom-layer indices. */
public final class FermentationBarrelPartBlock extends Block {
    public static final net.minecraft.state.property.IntProperty PART =
            net.minecraft.state.property.IntProperty.of("part", 0, 26);
    public static final net.minecraft.state.property.IntProperty STAGE = PreservingBlock.STAGE;
    static final int MASTER = 4;

    // Slice the cask, feet and tap once, in the same 48-unit space as workstations.py.
    private static final VoxelShape[] SHAPES = createShapes();

    private static VoxelShape[] createShapes() {
        VoxelShape barrel = VoxelShapes.union(
                createCuboidShape(14, 3, 6, 34, 48, 47),
                createCuboidShape(10, 6, 6, 38, 46, 47),
                createCuboidShape(7, 9, 6, 41, 43, 47),
                createCuboidShape(4, 13, 6, 44, 39, 47),
                createCuboidShape(1, 18, 6, 47, 34, 47),
                createCuboidShape(4, 0, 12, 44, 4, 17),
                createCuboidShape(4, 0, 36, 44, 4, 41),
                createCuboidShape(19, 12, 0, 29, 23, 6),
                createCuboidShape(16, 27, 4, 32, 37, 6));
        for (int z : new int[]{12, 36}) {
            barrel = VoxelShapes.union(barrel, createCuboidShape(5, 4, z, 12, 10, z + 5),
                    createCuboidShape(36, 4, z, 43, 10, z + 5));
        }
        VoxelShape[] result = new VoxelShape[27];
        for (int i = 0; i < result.length; i++) {
            BlockPos cell = offset(i);
            result[i] = VoxelShapes.combineAndSimplify(
                    barrel.offset(-cell.getX() - 1, -cell.getY(), -cell.getZ() - 1),
                    VoxelShapes.fullCube(), BooleanBiFunction.AND);
        }
        return result;
    }

    static VoxelShape baseShape() {
        return SHAPES[MASTER];
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(PART)];
    }

    public FermentationBarrelPartBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected void appendProperties(net.minecraft.state.StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART, STAGE);
    }

    static BlockPos offset(int index) {
        return new BlockPos(index / 3 % 3 - 1, index / 9, index % 3 - 1);
    }

    private BlockPos master(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state.get(PART)));
    }

    @Override
    public ItemStack getPickStack(net.minecraft.world.WorldView world, BlockPos pos, BlockState state) {
        return ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack();
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                 net.minecraft.util.hit.BlockHitResult hit) {
        BlockPos base = master(state, pos);
        if (!world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) return ActionResult.PASS;
        return ModBlocks.FERMENTATION_BARREL.useForwarded(world, base, player, hit);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        BlockPos base = master(state, pos);
        if (!world.isClient && player.isCreative() && world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) {
            world.breakBlock(base, false, player);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!world.isClient && !next.isOf(this)) {
            BlockPos base = master(state, pos);
            // When the master itself is removed, it is already absent during cleanup.
            if (world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) world.breakBlock(base, true);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
