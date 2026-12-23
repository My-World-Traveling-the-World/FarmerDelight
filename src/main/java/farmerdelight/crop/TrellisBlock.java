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
    private static final VoxelShape ALONG_X = createCuboidShape(0, 0, 4, 16, 16, 12);
    private static final VoxelShape ALONG_Z = createCuboidShape(4, 0, 0, 12, 16, 16);

    public TrellisBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_AXIS);
    }

    @Override
    protected boolean canPlantOnTop(BlockState ground, BlockView world, BlockPos pos) {
        return ground.isOf(Blocks.FARMLAND);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState state = super.getPlacementState(context);
        if (state == null || !context.getWorld().isAir(context.getBlockPos().up())) return null;
        return state.with(Properties.HORIZONTAL_AXIS, context.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }

    /** 原版双格植物从默认状态创建上半格，藤架必须沿用实际放置的横轴。 */
    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), NOTIFY_ALL);
    }

    /** 旧版本可能把上半架转了 90 度，空手点击即可按下半架校正。 */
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

    static BlockState rotateFrame(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(Properties.HORIZONTAL_AXIS);
            default -> state;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return rotateFrame(state, rotation);
    }

    static VoxelShape frameShape(BlockState state) {
        return state.get(Properties.HORIZONTAL_AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return frameShape(state);
    }

    /** 在任意一半空架上播种。作物沿用搭架时的方向。 */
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

    /** 两种搭架顺序共用同一转换，先换根再换顶，避免中途触发旧空架的拆除掉落。 */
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
