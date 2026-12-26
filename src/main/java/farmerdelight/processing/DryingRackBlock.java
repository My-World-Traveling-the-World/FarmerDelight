package farmerdelight.processing;

import com.mojang.serialization.MapCodec;
import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** 两层共用一个方块实体。点击哪层就操作哪层，四个位置均可独立风干。 */
public final class DryingRackBlock extends PreservingBlock {
    /** 按方块设置重建风干架的编解码器。 */
    private static final MapCodec<DryingRackBlock> CODEC = createCodec(DryingRackBlock::new);
    /** 同一格内的网面层数，只允许一层或两层。 */
    public static final IntProperty LAYERS = IntProperty.of("layers", 1, 2);
    /** 每层独立加工的槽数，与网面四个象限一一对应。 */
    static final int PER_LAYER = 4;
    /** 下层网面及四角支脚的选框。 */
    private static final VoxelShape SINGLE = VoxelShapes.union(
            createCuboidShape(0, 6.25, 0, 16, 8, 16),
            createCuboidShape(0.5, 0, 0.5, 2, 6.25, 2),
            createCuboidShape(14, 0, 0.5, 15.5, 6.25, 2),
            createCuboidShape(0.5, 0, 14, 2, 6.25, 15.5),
            createCuboidShape(14, 0, 14, 15.5, 6.25, 15.5));
    /** 上层比下层高半格，两层共用一个方块实体。 */
    private static final VoxelShape DOUBLE = VoxelShapes.union(SINGLE, SINGLE.offset(0, 0.5, 0));

    /**
     * 创建可在同一格内叠放两层的风干架。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    public DryingRackBlock(Settings settings) {
        super(Method.DRYING, settings);
        setDefaultState(getDefaultState().with(LAYERS, 1));
    }

    /**
     * 提供方块定义的序列化规则。
     *
     * @return 可重建该方块的映射编解码器
     */
    @Override
    protected MapCodec<DryingRackBlock> getCodec() {
        return CODEC;
    }

    /**
     * 将架面层数加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(LAYERS);
    }

    /**
     * 按网面层数选择外形。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 单层或双层架体的选框
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(LAYERS) == 1 ? SINGLE : DOUBLE;
    }

    /**
     * 限制同格叠放的方向和层数。
     *
     * @param state 当前方块状态，不能为 null
     * @param context 包含目标位置和放置方向的使用上下文，不能为 null
     * @return 是否正用风干架点击单层架顶面
     */
    @Override
    protected boolean canReplace(BlockState state, ItemPlacementContext context) {
        return state.get(LAYERS) == 1 && context.getStack().isOf(asItem()) && context.getSide() == Direction.UP;
    }

    /**
     * 在原架上增加一层并保留加工状态。
     *
     * @param context 包含目标位置和放置方向的使用上下文，不能为 null
     * @return 叠放后的双层状态或新架的单层状态
     */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState current = context.getWorld().getBlockState(context.getBlockPos());
        return current.isOf(this) ? current.with(LAYERS, 2) : getDefaultState();
    }

    /**
     * 按命中高度和象限选择食材槽，叠放交给物品处理。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 叠放时放行，否则确认架面交互
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // 交给原版 BlockItem 处理叠放、碰撞检查和物品消耗。
        if (player.getMainHandStack().isOf(asItem())) return ActionResult.PASS;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity rack) {
            var point = hit.getPos();
            // 中线以上才算上层，留出 0.0001 格容差，避免下层顶面被误判。
            int layer = state.get(LAYERS) == 2 && point.y > pos.getY() + 0.5001 ? 1 : 0;
            // 用低两位分别记录 X、Z 所在半区，与槽位查找及食材渲染保持一致。
            int corner = (point.x > pos.getX() + 0.5 ? 1 : 0) + (point.z > pos.getZ() + 0.5 ? 2 : 0);
            rack.interact(server, Method.DRYING, player, layer * PER_LAYER + corner);
        }
        return ActionResult.success(world.isClient);
    }

    /**
     * 仅在服务端有批次加工时逐刻推进各槽。
     *
     * @param <T> 游戏请求更新的方块实体类型
     * @param world 当前世界或方块视图，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param type 与注册项一致的类型，不能为 null
     * @return 匹配的风干计时器，无需更新或类型不符时为 null
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || state.get(STAGE) != 1) return null;
        return validateTicker(type, ModBlocks.PRESERVING,
                (level, pos, current, rack) -> rack.tickRack((ServerWorld) level));
    }

    /**
     * 忽略旧版单槽架遗留的计划刻，避免重复扣减时间。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param random 游戏提供的随机源，不能为 null
     */
    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 旧存档可能还有单槽方块刻。新架子只使用上面的逐刻计时器。
    }
}
