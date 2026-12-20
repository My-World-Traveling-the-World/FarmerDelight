package farmerdelight.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class PreservingBlock extends BlockWithEntity {
    static final IntProperty STAGE = IntProperty.of("stage", 0, 2);
    private static final VoxelShape RACK = VoxelShapes.union(
            createCuboidShape(0, 0, 5, 2, 15, 11), createCuboidShape(14, 0, 5, 16, 15, 11),
            createCuboidShape(0, 13, 6, 16, 16, 10), createCuboidShape(0, 3, 7, 16, 5, 9));
    private static final VoxelShape STEAMER = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 10, 15), createCuboidShape(6, 10, 6, 10, 12, 10));
    private static final VoxelShape CHURN = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 12, 15), createCuboidShape(7, 12, 7, 9, 15, 9),
            createCuboidShape(4, 14, 7, 12, 16, 9));
    private static final MapCodec<PreservingBlock> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Codec.STRING.xmap(Method::valueOf, Method::name)
                            .fieldOf("method").forGetter(block -> block.method),
                    PreservingBlock.<PreservingBlock>createSettingsCodec()
            ).apply(instance, PreservingBlock::new));
    private final Method method;

    public PreservingBlock(Method method, Settings settings) {
        super(settings);
        this.method = method;
        setDefaultState(getDefaultState().with(STAGE, 0));
    }

    @Override
    protected MapCodec<PreservingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (method) {
            case DRYING -> RACK;
            case STEAMING -> STEAMER;
            case CHURNING -> CHURN;
            default -> VoxelShapes.fullCube();
        };
    }

    @Override
    public PreservingBlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PreservingBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) {
            batch.interact(server, method, player);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) batch.advance(world, method);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof PreservingBlockEntity batch) {
            dropStack(world, pos, batch.take());
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
