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
    private static final MapCodec<DryingRackBlock> CODEC = createCodec(DryingRackBlock::new);
    public static final IntProperty LAYERS = IntProperty.of("layers", 1, 2);
    static final int PER_LAYER = 4;
    private static final VoxelShape SINGLE = VoxelShapes.union(
            createCuboidShape(0, 6.25, 0, 16, 8, 16),
            createCuboidShape(0.5, 0, 0.5, 2, 6.25, 2),
            createCuboidShape(14, 0, 0.5, 15.5, 6.25, 2),
            createCuboidShape(0.5, 0, 14, 2, 6.25, 15.5),
            createCuboidShape(14, 0, 14, 15.5, 6.25, 15.5));
    private static final VoxelShape DOUBLE = VoxelShapes.union(SINGLE, SINGLE.offset(0, 0.5, 0));

    public DryingRackBlock(Settings settings) {
        super(Method.DRYING, settings);
        setDefaultState(getDefaultState().with(LAYERS, 1));
    }

    @Override
    protected MapCodec<DryingRackBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(LAYERS);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(LAYERS) == 1 ? SINGLE : DOUBLE;
    }

    @Override
    protected boolean canReplace(BlockState state, ItemPlacementContext context) {
        return state.get(LAYERS) == 1 && context.getStack().isOf(asItem()) && context.getSide() == Direction.UP;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState current = context.getWorld().getBlockState(context.getBlockPos());
        return current.isOf(this) ? current.with(LAYERS, 2) : getDefaultState();
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // 交给原版 BlockItem 处理叠放、碰撞检查和物品消耗。
        if (player.getMainHandStack().isOf(asItem())) return ActionResult.PASS;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity rack) {
            var point = hit.getPos();
            int layer = state.get(LAYERS) == 2 && point.y > pos.getY() + 0.5001 ? 1 : 0;
            int corner = (point.x > pos.getX() + 0.5 ? 1 : 0) + (point.z > pos.getZ() + 0.5 ? 2 : 0);
            rack.interact(server, Method.DRYING, player, layer * PER_LAYER + corner);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || state.get(STAGE) != 1) return null;
        return validateTicker(type, ModBlocks.PRESERVING,
                (level, pos, current, rack) -> rack.tickRack((ServerWorld) level));
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 旧存档可能还有单槽方块刻。新架子只使用上面的逐刻计时器。
    }
}
