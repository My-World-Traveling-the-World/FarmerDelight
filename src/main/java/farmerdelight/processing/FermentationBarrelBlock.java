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
    /** 按方块设置重建酿酒桶主格的编解码器。 */
    private static final MapCodec<FermentationBarrelBlock> CODEC = createCodec(FermentationBarrelBlock::new);
    /** 龙头朝向，也是部件偏移和渲染旋转的基准。 */
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    /**
     * 创建以底层中央格为主方块的酿酒桶。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    public FermentationBarrelBlock(Settings settings) {
        super(PreservingRecipe.Method.BREWING, settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    /**
     * 提供方块定义的序列化规则。
     *
     * @return 可重建该方块的映射编解码器
     */
    @Override
    protected MapCodec<FermentationBarrelBlock> getCodec() {
        return CODEC;
    }

    /**
     * 将龙头朝向加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    /**
     * 将水平朝向换算为模型旋转量。
     *
     * @param facing 龙头所指的水平方向，不能为 null
     * @return 自北向顺时针旋转的四分之一圈数，范围为 0 到 3
     */
    static int turns(Direction facing) {
        // 水平编号以南为零，平移半圈后以北为零，供模型和选框共用。
        return (facing.getHorizontal() + 2) % 4;
    }

    /**
     * 旋转结构时同步调整龙头朝向。
     *
     * @param state 当前方块状态，不能为 null
     * @param rotation 结构旋转方式，不能为 null
     * @return 与旋转后结构一致的方块状态
     */
    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    /**
     * 镜像桶体时调整朝向。
     *
     * @param state 当前方块状态，不能为 null
     * @param mirror 结构镜像方式，不能为 null
     * @return 镜像后的桶体状态
     */
    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.with(FACING, mirror.apply(state.get(FACING)));
    }

    /**
     * 在主格使用完整桶模型对应的局部轮廓。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 底层中央格的选框
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return FermentationBarrelPartBlock.shape(state, MASTER);
    }

    private BlockState partState(int index, Direction facing) {
        return (index == MASTER ? getDefaultState()
                : ModBlocks.FERMENTATION_BARREL_PART.getDefaultState().with(PART, index)).with(FACING, facing);
    }

    /**
     * 预检整个桶体占用的空间，让龙头朝向玩家。
     *
     * @param context 包含目标位置和放置方向的使用上下文，不能为 null
     * @return 主格状态，任一格越界、受阻或碰撞时为 null
     */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        World world = context.getWorld();
        BlockPos base = context.getBlockPos();
        Direction facing = context.getHorizontalPlayerFacing().getOpposite();
        // 预检全部 3×3×3 格，任一位置受阻就拒绝放置，避免留下残缺桶体。
        for (int i = 0; i < 27; i++) {
            BlockPos cell = base.add(offset(i, facing));
            if (world.isOutOfHeightLimit(cell) || !world.getWorldBorder().contains(cell)
                    || !world.getBlockState(cell).isAir()
                    || !world.canPlace(partState(i, facing), cell, ShapeContext.absent())) return null;
        }
        return partState(MASTER, facing);
    }

    /**
     * 在服务端补齐桶体，任一部件放置失败时拆除主格。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param placer 放置者，允许为 null
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     */
    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world.isClient) return;
        Direction facing = state.get(FACING);
        for (int i = 0; i < 27; i++) {
            // 主格由原版放置和替换流程维护，这里只处理其余 26 格。
            if (i == MASTER) continue;
            BlockPos cell = pos.add(offset(i, facing));
            // 预检后空间仍可能变化，放置中断时拆主格以清理已放部件。
            if (!world.isAir(cell) || !world.setBlockState(cell, partState(i, facing), Block.NOTIFY_ALL)) {
                world.breakBlock(pos, !(placer instanceof PlayerEntity player && player.isCreative()));
                return;
            }
        }
    }

    /**
     * 仅更新编号与朝向均匹配的部件，拆除时清空这些格子。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param base 底部基准格坐标，不能为 null
     * @param facing 龙头所指的水平方向，不能为 null
     * @param stage 外观阶段，0 为空闲，1 为加工中，2 为有成品，负数表示拆除
     */
    static void updateParts(World world, BlockPos base, Direction facing, int stage) {
        for (int i = 0; i < 27; i++) {
            // 主格由原版放置和替换流程维护，这里只处理其余 26 格。
            if (i == MASTER) continue;
            BlockPos cell = base.add(offset(i, facing));
            BlockState part = world.getBlockState(cell);
            // 核对编号和朝向，避免拆除时误删邻桶部件。
            if (part.isOf(ModBlocks.FERMENTATION_BARREL_PART) && part.get(PART) == i && part.get(FACING) == facing) {
                world.setBlockState(cell, stage < 0 ? Blocks.AIR.getDefaultState() : part.with(STAGE, stage),
                        Block.NOTIFY_ALL);
            }
        }
    }

    /**
     * 按原始命中位置区分取酒、投料和打开菜单。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 确认桶体交互
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity barrel) {
            BlockPos front = pos.offset(state.get(FACING));
            BlockPos cell = hit.getBlockPos();
            boolean legacy = world.isAir(front);
            // 龙头跨入第二层，按距底部 23.5 个模型单位划分命中范围，旧单格桶共用入口。
            boolean tap = legacy || cell.equals(front) || (cell.equals(front.up())
                    && hit.getPos().y - pos.getY() <= 23.5 / 16);
            boolean lid = legacy || (cell.getY() == pos.getY() + 2 && hit.getSide() == Direction.UP);
            barrel.useBarrel(server, player, tap, lid);
        }
        return ActionResult.success(world.isClient);
    }

    /**
     * 让有内容的桶在服务端检查灌装截止时间。
     *
     * @param <T> 游戏请求更新的方块实体类型
     * @param world 当前世界或方块视图，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param type 与注册项一致的类型，不能为 null
     * @return 匹配的灌装计时器，空闲、客户端或类型不符时为 null
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || state.get(STAGE) == 0) return null;
        return validateTicker(type, ModBlocks.PRESERVING,
                (level, pos, current, barrel) -> barrel.tickPour((ServerWorld) level));
    }

    /**
     * 主格被其他方块替换时清理所属部件，再由父类处理库存。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param next 替换后的方块状态，不能为 null
     * @param moved 是否由移动方块触发
     */
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock()) && !world.isClient) updateParts(world, pos, state.get(FACING), -1);
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
