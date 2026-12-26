package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** 空藤架使用原版双格植物的放置和拆除规则。播种后由对应的藤本作物保存架向与生长阶段。 */
public final class TrellisBlock extends TallPlantBlock {
    /** 沿 X 轴延伸的藤架选框。 */
    private static final VoxelShape ALONG_X = createCuboidShape(0, 0, 4, 16, 16, 12);
    /** 沿 Z 轴延伸的藤架选框。 */
    private static final VoxelShape ALONG_Z = createCuboidShape(4, 0, 0, 12, 16, 16);

    /**
     * 创建可从上下两格播种的空藤架。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    public TrellisBlock(Settings settings) {
        super(settings);
    }

    /**
     * 将藤架水平轴加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_AXIS);
    }

    /**
     * 限制空架的支撑面。
     *
     * @param ground 种植位置下方的方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @return 下方是否为耕地
     */
    @Override
    protected boolean canPlantOnTop(BlockState ground, BlockView world, BlockPos pos) {
        return ground.isOf(Blocks.FARMLAND);
    }

    /**
     * 让架面横跨玩家视线，并检查上半格空间。
     *
     * @param context 包含目标位置和放置方向的使用上下文，不能为 null
     * @return 底部状态，无法完整放置时为 null
     */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState state = super.getPlacementState(context);
        if (state == null || !context.getWorld().isAir(context.getBlockPos().up())) return null;
        return state.with(Properties.HORIZONTAL_AXIS, context.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }

    /**
     * 原版双格植物从默认状态创建上半格，藤架必须沿用实际放置的横轴。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param placer 放置者，允许为 null
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     */
    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), NOTIFY_ALL);
    }

    /**
     * 旧版本可能把上半架转了 90 度，空手点击即可按下半架校正。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 修复时确认交互，无需修复时放行
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockPos base = state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        BlockState lower = world.getBlockState(base);
        BlockState upper = world.getBlockState(base.up());
        if (!player.getMainHandStack().isEmpty() || !isFrame(lower, upper)
                || lower.get(Properties.HORIZONTAL_AXIS) == upper.get(Properties.HORIZONTAL_AXIS)
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, base.up())) {
            return ActionResult.PASS;
        }
        if (!world.isClient) world.setBlockState(base.up(), lower.with(HALF, DoubleBlockHalf.UPPER), NOTIFY_ALL);
        return ActionResult.success(world.isClient);
    }

    private boolean isFrame(BlockState lower, BlockState upper) {
        return lower.isOf(this) && lower.get(HALF) == DoubleBlockHalf.LOWER
                && upper.isOf(this) && upper.get(HALF) == DoubleBlockHalf.UPPER;
    }

    /**
     * 让空架和已种植的藤架共用轴向变换。
     *
     * @param state 当前方块状态，不能为 null
     * @param rotation 结构旋转方式，不能为 null
     * @return 旋转后的状态，四分之一圈时交换水平轴
     */
    static BlockState rotateFrame(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(Properties.HORIZONTAL_AXIS);
            default -> state;
        };
    }

    /**
     * 旋转结构时同步调整架面轴向。
     *
     * @param state 当前方块状态，不能为 null
     * @param rotation 结构旋转方式，不能为 null
     * @return 与旋转后结构一致的方块状态
     */
    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return rotateFrame(state, rotation);
    }

    /**
     * 按架面延伸方向选择命中范围。
     *
     * @param state 当前方块状态，不能为 null
     * @return 与当前水平轴一致的架体轮廓
     */
    static VoxelShape frameShape(BlockState state) {
        return state.get(Properties.HORIZONTAL_AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    /**
     * 保持空架上下两格的命中范围一致。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 当前轴向的架体轮廓
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return frameShape(state);
    }

    /**
     * 在任意一半空架上播种。作物沿用搭架时的方向。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hand 持有物品的手，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 无关物品走默认交互，架体不完整时失败，否则为播种结果
     */
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof TrellisCropBlock crop)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos base = state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        BlockState lower = world.getBlockState(base);
        if (!isFrame(lower, world.getBlockState(base.up()))) return ItemActionResult.FAIL;
        BlockState seedling = crop.getDefaultState().with(Properties.HORIZONTAL_AXIS, lower.get(Properties.HORIZONTAL_AXIS));
        return train(world, base, seedling, stack, player, SoundEvents.ITEM_CROP_PLANT);
    }

    /**
     * 两种搭架顺序共用同一转换，先换根再换顶，避免中途触发旧空架的拆除掉落。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param base 底部基准格坐标，不能为 null
     * @param seedling 包含藤架轴向的幼苗状态，不能为 null
     * @param cost 成功后扣除一件的播种物或藤架，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param sound 成功搭架或播种时的音效，不能为 null
     * @return 两格均成功建立时确认交互，否则失败
     */
    static ItemActionResult train(World world, BlockPos base, BlockState seedling, ItemStack cost,
                                  PlayerEntity player, SoundEvent sound) {
        BlockPos above = base.up();
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, base) || !world.canPlayerModifyAt(player, above)
                || world.isOutOfHeightLimit(above) || !seedling.canPlaceAt(world, base)) {
            return ItemActionResult.FAIL;
        }
        if (!world.isClient) {
            BlockState previous = world.getBlockState(base);
            BlockState root = seedling.with(TallCropBlock.PART, TallCropBlock.Part.LOWER);
            if (!world.setBlockState(base, root, NOTIFY_ALL | FORCE_STATE)) return ItemActionResult.FAIL;
            // 顶格写入失败时恢复原根或空架，避免留下半株并误扣物品。
            if (!world.setBlockState(above, root.with(TallCropBlock.PART, TallCropBlock.Part.UPPER), NOTIFY_ALL)) {
                world.setBlockState(base, previous, NOTIFY_ALL | FORCE_STATE);
                return ItemActionResult.FAIL;
            }
            cost.decrementUnlessCreative(1, player);
            world.playSound(null, base, sound, SoundCategory.BLOCKS, 1, 1);
            world.emitGameEvent(GameEvent.BLOCK_PLACE, base, GameEvent.Emitter.of(player, root));
        }
        return ItemActionResult.success(world.isClient);
    }
}
