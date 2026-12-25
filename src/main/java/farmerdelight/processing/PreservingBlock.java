package farmerdelight.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** 加工设备的外观和交互入口。方块状态只同步显示阶段，材料与进度由 {@link PreservingBlockEntity} 保存。 */
public final class PreservingBlock extends BlockWithEntity {
    /** 模型阶段：0 为空闲，1 为加工中，2 为成品待领取。 */
    static final IntProperty STAGE = IntProperty.of("stage", 0, 2);
    /** 风干架的立柱和横杆轮廓，坐标单位为 1/16 方块，保留框架中间的空隙。 */
    private static final VoxelShape RACK = VoxelShapes.union(
            createCuboidShape(0, 0, 2, 3, 2, 14), createCuboidShape(13, 0, 2, 16, 2, 14),
            createCuboidShape(0, 1, 6, 3, 13, 10), createCuboidShape(13, 1, 6, 16, 13, 10),
            createCuboidShape(0, 13, 6, 16, 15, 10), createCuboidShape(3, 0, 9, 13, 1.5, 11));
    private static final VoxelShape RACK_TARGET = VoxelShapes.union(RACK, createCuboidShape(3, 2, 7, 13, 13, 9));
    /** 蒸笼的笼身和盖钮轮廓，坐标单位为 1/16 方块。 */
    private static final VoxelShape STEAMER = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 10, 15), createCuboidShape(6, 10, 6, 10, 12, 10));
    /** 冰桶的桶身、转轴和摇柄轮廓，坐标单位为 1/16 方块。 */
    private static final VoxelShape CHURN = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 12, 15), createCuboidShape(7, 12, 7, 9, 15, 9),
            createCuboidShape(4, 14, 7, 12, 16, 9));
    /** 榨油机的木槽、压盘、螺杆与横柄。 */
    private static final VoxelShape PRESS = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 9, 15), createCuboidShape(2, 9, 2, 14, 11, 14),
            createCuboidShape(6, 11, 6, 10, 14, 10), createCuboidShape(1, 14, 7, 15, 16, 9));
    /** 按 {@code method} 枚举名和方块设置重建设备，不包含某个位置的批次数据。 */
    private static final MapCodec<PreservingBlock> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Codec.STRING.xmap(Method::valueOf, Method::name)
                            .fieldOf("method").forGetter(block -> block.method),
                    PreservingBlock.<PreservingBlock>createSettingsCodec()
            ).apply(instance, PreservingBlock::new));
    private final Method method;

    /**
     * 创建指定加工方式的设备，初始模型为空闲状态。
     *
     * @param method 与设备方块一致的加工方式，不能为 null
     * @param settings 注册时指定的方块设置，不能为 null
     */
    public PreservingBlock(Method method, Settings settings) {
        super(settings);
        this.method = method;
        setDefaultState(getDefaultState().with(STAGE, 0));
    }

    /**
     * 提供重建设备方块所需的序列化规则。
     *
     * @return 同时记录加工方式和方块设置的编解码器
     */
    @Override
    protected MapCodec<PreservingBlock> getCodec() {
        return CODEC;
    }

    /**
     * 将加工阶段纳入方块状态，使模型随批次切换。
     *
     * @param builder 该方块的状态定义构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    /**
     * 使用资源包中的方块模型展示设备，风干架另行渲染批次物品。
     *
     * @param state 设备当前的方块状态，不能为 null
     * @return 所有阶段均使用模型渲染
     */
    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    /**
     * 按设备外形确定玩家瞄准时的选取轮廓。
     *
     * @param state 设备当前的方块状态，不能为 null
     * @param world 设备所在的方块视图，不能为 null
     * @param pos 设备在世界中的坐标，不能为 null
     * @param context 本次形状查询的上下文，不能为 null
     * @return 与设备模型对应的轮廓，不随加工阶段变化
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // 风干架、蒸笼、冰桶和榨油机的模型未占满整格，分别使用各自的轮廓。
        return switch (method) {
            case DRYING -> RACK_TARGET;
            case STEAMING -> STEAMER;
            case CHURNING -> CHURN;
            case PRESSING -> PRESS;
            case FERMENTING -> FermentationBarrelPartBlock.baseShape();
            default -> VoxelShapes.fullCube();
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return method == Method.DRYING ? RACK : super.getCollisionShape(state, world, pos, context);
    }

    /**
     * 为该位置创建独立的批次存储，后续由世界加载存档数据。
     *
     * @param pos 设备在世界中的坐标，不能为 null
     * @param state 设备当前的方块状态，不能为 null
     * @return 尚未装入原料的设备实体
     */
    @Override
    public PreservingBlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PreservingBlockEntity(pos, state);
    }

    /**
     * 将使用操作交给当前批次处理，由服务端决定投料、取物或展示进度。
     *
     * @param state 设备当前的方块状态，不能为 null
     * @param world 设备所在的世界，不能为 null
     * @param pos 设备在世界中的坐标，不能为 null
     * @param player 操作设备的玩家，不能为 null
     * @param hit 本次交互的方块命中信息，不能为 null
     * @return 客户端确认交互成功，服务端消费本次操作
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        return useForwarded(world, pos, player, hit);
    }

    /** Receives an interaction forwarded from any barrel part. */
    public ActionResult useForwarded(World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // 客户端只反馈交互；仅服务端且实体仍存在时才能改动玩家物品和批次。
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) {
            batch.interact(server, method, player);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        if (method != Method.FERMENTING) return super.getPlacementState(context);
        World world = context.getWorld();
        BlockPos base = context.getBlockPos();
        for (int i = 0; i < 27; i++) {
            BlockPos cell = base.add(FermentationBarrelPartBlock.offset(i));
            BlockState part = i == FermentationBarrelPartBlock.MASTER ? getDefaultState()
                    : ModBlocks.FERMENTATION_BARREL_PART.getDefaultState().with(FermentationBarrelPartBlock.PART, i);
            if (world.isOutOfHeightLimit(cell) || !world.getWorldBorder().contains(cell)
                    || !world.getBlockState(cell).isAir()
                    || !world.canPlace(part, cell, ShapeContext.absent())) return null;
        }
        return getDefaultState();
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, net.minecraft.entity.LivingEntity placer,
                         net.minecraft.item.ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (method != Method.FERMENTING || world.isClient) return;
        for (int i = 0; i < 27; i++) {
            if (i == FermentationBarrelPartBlock.MASTER) continue;
            BlockPos cell = pos.add(FermentationBarrelPartBlock.offset(i));
            if (!world.isAir(cell) || !world.setBlockState(cell, ModBlocks.FERMENTATION_BARREL_PART
                    .getDefaultState().with(FermentationBarrelPartBlock.PART, i), Block.NOTIFY_ALL)) {
                world.breakBlock(pos, !(placer instanceof PlayerEntity player && player.isCreative()));
                return;
            }
        }
    }

    /** Only modify parts pointing to this base, including when loading older single-block barrels. */
    static void updateParts(World world, BlockPos base, int stage) {
        for (int i = 0; i < 27; i++) {
            if (i == FermentationBarrelPartBlock.MASTER) continue;
            BlockPos cell = base.add(FermentationBarrelPartBlock.offset(i));
            BlockState part = world.getBlockState(cell);
            if (part.isOf(ModBlocks.FERMENTATION_BARREL_PART) && part.get(FermentationBarrelPartBlock.PART) == i) {
                world.setBlockState(cell, stage < 0 ? Blocks.AIR.getDefaultState() : part.with(STAGE, stage),
                        Block.NOTIFY_ALL);
            }
        }
    }

    /**
     * 处理计时设备预约的方块刻，由批次决定是否继续调度。
     *
     * @param state 设备当前的方块状态，不能为 null
     * @param world 设备所在的服务端世界，不能为 null
     * @param pos 设备在世界中的坐标，不能为 null
     * @param random 游戏提供的随机源，不能为 null；加工进度不使用随机数
     */
    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 回调到达时设备实体可能已被移除，不为失效的回调重建批次。
        if (world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) batch.advance(world, method);
    }

    /**
     * 在原方块实体被移除前结算可取出的物品。
     *
     * @param state 替换前的设备状态，不能为 null
     * @param world 设备所在的世界，不能为 null
     * @param pos 设备在世界中的坐标，不能为 null
     * @param next 替换后的方块状态，不能为 null
     * @param moved 是否由方块移动触发，原样交给父类处理
     */
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        // 同一设备切换阶段也会更新状态；只有服务端真正换掉方块时才掉落原料或成品。
        if (!state.isOf(next.getBlock()) && !world.isClient && method == Method.FERMENTING) {
            updateParts(world, pos, -1);
        }
        if (!state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) {
            dropStack(world, pos, batch.take());
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
