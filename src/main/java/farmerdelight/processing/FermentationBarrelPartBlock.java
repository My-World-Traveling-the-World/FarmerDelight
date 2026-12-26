package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.math.Direction;
import static farmerdelight.processing.FermentationBarrelBlock.FACING;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** 桶体部件将交互转交给底层中央的主格，保留旧版底层编号 0 到 8。 */
public final class FermentationBarrelPartBlock extends Block {
    /** 以朝北模型为基准的局部格编号，范围为 0 到 26。 */
    public static final net.minecraft.state.property.IntProperty PART =
            net.minecraft.state.property.IntProperty.of("part", 0, 26);
    /** 从主格同步的外观阶段。 */
    public static final net.minecraft.state.property.IntProperty STAGE = PreservingBlock.STAGE;
    /** 底层中心编号，只有该格持有库存。 */
    static final int MASTER = 4;

    /** 按水平旋转次数和局部格编号索引的预计算轮廓。 */
    private static final VoxelShape[][] SHAPES = createShapes();
    /** 位于主格正前方的龙头编号。 */
    private static final int TAP = 3;
    /** 额外的带瓶选框索引，不占用实际方块。 */
    private static final int WITH_BOTTLE = 27;

    /**
     * 按格裁剪完整桶体并预计算四个水平方向的轮廓。
     *
     * @return 第一维为顺时针旋转次数，第二维为部件或带瓶选框编号
     */
    private static VoxelShape[][] createShapes() {
        VoxelShape barrel = VoxelShapes.union(
                createCuboidShape(14, 3, 6, 34, 48, 47),
                createCuboidShape(10, 6, 6, 38, 46, 47),
                createCuboidShape(7, 9, 6, 41, 43, 47),
                createCuboidShape(4, 13, 6, 44, 39, 47),
                createCuboidShape(1, 18, 6, 47, 34, 47),
                createCuboidShape(4, 0, 12, 44, 4, 17),
                createCuboidShape(4, 0, 36, 44, 4, 41),
                createCuboidShape(19, 11.5, 0, 29, 23, 6),
                createCuboidShape(19, 0, 0, 29, 1.16, 6.55),
                createCuboidShape(19, 1, 5, 20, 5.6, 6.5),
                createCuboidShape(28, 1, 5, 29, 5.6, 6.5),
                createCuboidShape(16, 27, 4, 32, 37, 6));
        for (int z : new int[]{12, 36}) {
            barrel = VoxelShapes.union(barrel, createCuboidShape(5, 4, z, 12, 10, z + 5),
                    createCuboidShape(36, 4, z, 43, 10, z + 5));
        }
        // 27 个实际格外再保留一个带瓶选框，运行时切换无需重新切割。
        VoxelShape[] result = new VoxelShape[28];
        for (int i = 0; i < 27; i++) {
            BlockPos cell = offset(i);
            result[i] = VoxelShapes.combineAndSimplify(
                    barrel.offset(-cell.getX() - 1, -cell.getY(), -cell.getZ() - 1),
                    VoxelShapes.fullCube(), BooleanBiFunction.AND);
        }
        result[WITH_BOTTLE] = VoxelShapes.union(result[TAP],
                createCuboidShape(5.2, 1, 0, 10.8, 6.16, 3.5),
                createCuboidShape(6, 6.16, .4, 10, 7, 3.1),
                createCuboidShape(6.32, 7, .63, 9.68, 10.11, 2.87));
        // 部件编号始终使用朝北时的局部坐标，格内轮廓绕各自中心旋转。
        VoxelShape[][] shapes = new VoxelShape[4][];
        shapes[0] = result;
        for (int turns = 1; turns < 4; turns++) {
            shapes[turns] = new VoxelShape[result.length];
            for (int i = 0; i < result.length; i++) {
                VoxelShape rotated = VoxelShapes.empty();
                for (var box : shapes[turns - 1][i].getBoundingBoxes()) {
                    rotated = VoxelShapes.union(rotated, VoxelShapes.cuboid(
                            1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX));
                }
                shapes[turns][i] = rotated;
            }
        }
        return shapes;
    }

    /**
     * 在预计算的轮廓中按朝向定位局部格。
     *
     * @param state 当前方块状态，不能为 null
     * @param part 局部格编号 0 到 26，27 专用于带瓶龙头的轮廓
     * @return 该朝向下指定部件的形状
     */
    static VoxelShape shape(BlockState state, int part) {
        return SHAPES[FermentationBarrelBlock.turns(state.get(FACING))][part];
    }

    /**
     * 让龙头下的瓶子也能被准星选中。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 包含当前瓶子状态的局部选框
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int part = state.get(PART);
        if (part == TAP && world.getBlockEntity(master(state, pos)) instanceof PreservingBlockEntity barrel
                && !barrel.bottle().isEmpty()) return shape(state, WITH_BOTTLE);
        return shape(state, part);
    }

    /**
     * 让瓶子的取放不改变实体通行范围。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 仅含固定桶体的碰撞形状
     */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape(state, state.get(PART));
    }

    /**
     * 创建只保存局部编号、阶段和朝向的桶体部件。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    public FermentationBarrelPartBlock(AbstractBlock.Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    /**
     * 将部件编号、朝向与加工阶段加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(net.minecraft.state.StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART, STAGE, FACING);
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
     * 镜像桶体时调整朝向并交换左右部件。
     *
     * @param state 当前方块状态，不能为 null
     * @param mirror 结构镜像方式，不能为 null
     * @return 镜像后的桶体状态
     */
    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) return state;
        int index = state.get(PART);
        // 镜像时局部 X 列从 0、1、2 变为 2、1、0，每跨一列编号变化 3。
        return state.with(FACING, mirror.apply(state.get(FACING))).with(PART, index + 6 * (1 - index / 3 % 3));
    }

    /**
     * 将局部编号转换为相对主格的世界偏移。
     *
     * @param index 桶内局部格编号，范围为 0 到 26
     * @param facing 龙头所指的水平方向，不能为 null
     * @return 旋转后的方块偏移量，单位为格
     */
    static BlockPos offset(int index, Direction facing) {
        BlockPos local = offset(index);
        return switch (facing) {
            case EAST -> local.rotate(BlockRotation.CLOCKWISE_90);
            case SOUTH -> local.rotate(BlockRotation.CLOCKWISE_180);
            case WEST -> local.rotate(BlockRotation.COUNTERCLOCKWISE_90);
            default -> local;
        };
    }

    /**
     * 将局部编号转换为相对主格的世界偏移。
     *
     * @param index 桶内局部格编号，范围为 0 到 26
     * @return 旋转后的方块偏移量，单位为格
     */
    private static BlockPos offset(int index) {
        // 每层 9 格，Z 变化最快，X 和 Z 各减 1 让底层中心成为原点。
        return new BlockPos(index / 3 % 3 - 1, index / 9, index % 3 - 1);
    }

    private BlockPos master(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state.get(PART), state.get(FACING)));
    }

    /**
     * 从任意部件选取可放置的整桶。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @return 酿酒桶主方块的默认物品堆
     */
    @Override
    public ItemStack getPickStack(net.minecraft.world.WorldView world, BlockPos pos, BlockState state) {
        return ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack();
    }

    /**
     * 保留命中坐标并把操作转交主格。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 主格的处理结果，主格缺失时放行
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                 net.minecraft.util.hit.BlockHitResult hit) {
        BlockPos base = master(state, pos);
        if (!world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) return ActionResult.PASS;
        return ModBlocks.FERMENTATION_BARREL.onUse(world.getBlockState(base), world, base, player, hit);
    }

    /**
     * 创造模式拆除部件时先无掉落地移除主格。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @return 父类处理后的部件状态
     */
    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        BlockPos base = master(state, pos);
        if (!world.isClient && player.isCreative() && world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) {
            world.breakBlock(base, false, player);
        }
        return super.onBreak(world, pos, state, player);
    }

    /**
     * 部件被移除时通知仍存在的主格拆除整桶。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param next 替换后的方块状态，不能为 null
     * @param moved 是否由移动方块触发
     */
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!world.isClient && !next.isOf(this)) {
            BlockPos base = master(state, pos);
            // 从主格发起拆除时，主格已不存在，避免部件清理再次触发掉落。
            if (world.getBlockState(base).isOf(ModBlocks.FERMENTATION_BARREL)) world.breakBlock(base, true);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
