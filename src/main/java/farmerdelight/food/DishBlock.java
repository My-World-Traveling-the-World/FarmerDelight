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
    /** 同时保存餐盘尺寸与方块设置，重建时据此恢复两种朝向的选框。 */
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

    /**
     * 缓存餐盘沿两个水平轴摆放时的选框。
     *
     * @param width 餐盘宽度，单位为 1/16 格，须为正
     * @param height 餐盘高度，单位为 1/16 格，须为正
     * @param depth 餐盘深度，单位为 1/16 格，须为正
     * @param settings 注册时的方块设置，不能为 null
     */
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
        // 以方块中心第 8 个模型单位为轴，保留奇数宽深产生的半单位边界。
        return createCuboidShape(8 - width / 2.0, 0, 8 - depth / 2.0, 8 + width / 2.0, height, 8 + depth / 2.0);
    }

    /**
     * 提供方块定义的序列化规则。
     *
     * @return 可重建该方块的映射编解码器
     */
    @Override
    protected MapCodec<DishBlock> getCodec() {
        return CODEC;
    }

    /**
     * 让摆盘与手持食物共用名称。
     *
     * @return 同路径物品的翻译键
     */
    @Override
    public String getTranslationKey() {
        // BlockItem 默认使用方块翻译，沿用原有食物名称和资源包。
        return Registries.BLOCK.getId(this).toTranslationKey("item");
    }

    /**
     * 将摆盘朝向加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 让摆盘正面朝向放置者。
     *
     * @param context 包含目标位置和放置方向的使用上下文，不能为 null
     * @return 已设置水平朝向的餐盘状态
     */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    /**
     * 随朝向交换非方形餐盘的宽深。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 与摆盘方向一致的选框
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FACING).getAxis() == Direction.Axis.X ? eastWest : northSouth;
    }

    /**
     * 检查餐盘下方是否有完整支撑面。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @return 下方方块的上表面能否托住餐盘
     */
    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }

    /**
     * 支撑消失时交由原版处理餐盘掉落。
     *
     * @param state 当前方块状态，不能为 null
     * @param side 指向发生变化的邻格的方向，不能为 null
     * @param neighbor 更新后的邻格状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param neighborPos 发生变化的邻格坐标，不能为 null
     * @return 失去支撑时为空气，否则沿用父类结果
     */
    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                  WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        // 让原版邻居更新走同一份掉落表，避免失去支撑时额外刷出一份。
        if (side == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        return super.getStateForNeighborUpdate(state, side, neighbor, world, pos, neighborPos);
    }
}
