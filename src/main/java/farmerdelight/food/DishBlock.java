package farmerdelight.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/** 一格一份的餐食。模型、选取框和掉落均由同名食物决定，无需方块实体。 */
public final class DishBlock extends HorizontalFacingBlock {
    private static final MapCodec<DishBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 16).fieldOf("width").forGetter(block -> block.width),
            Codec.intRange(1, 16).fieldOf("height").forGetter(block -> block.height),
            Codec.intRange(1, 16).fieldOf("depth").forGetter(block -> block.depth),
            DishBlock.<DishBlock>createSettingsCodec()
    ).apply(instance, DishBlock::new));

    private final int width;
    private final int height;
    private final int depth;
    private final VoxelShape northSouth;
    private final VoxelShape eastWest;

    public DishBlock(int width, int height, int depth, Settings settings) {
        super(settings);
        this.width = width;
        this.height = height;
        this.depth = depth;
        northSouth = shape(width, height, depth);
        eastWest = width == depth ? northSouth : shape(depth, height, width);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    private static VoxelShape shape(int width, int height, int depth) {
        return createCuboidShape(8 - width / 2.0, 0, 8 - depth / 2.0, 8 + width / 2.0, height, 8 + depth / 2.0);
    }

    @Override
    protected MapCodec<DishBlock> getCodec() {
        return CODEC;
    }

    @Override
    public String getTranslationKey() {
        // BlockItem 默认使用方块翻译，沿用原有食物名称和资源包。
        return Registries.BLOCK.getId(this).toTranslationKey("item");
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FACING).getAxis() == Direction.Axis.X ? eastWest : northSouth;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                  WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        // 让原版邻居更新走同一份掉落表，避免失去支撑时额外刷出一份。
        if (side == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        return super.getStateForNeighborUpdate(state, side, neighbor, world, pos, neighborPos);
    }
}
