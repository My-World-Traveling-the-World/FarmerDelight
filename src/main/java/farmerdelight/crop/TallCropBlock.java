package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

import java.util.List;

/** 根部负责生长和掉落，顶部随根部更新。旧存档中只有 age 的植株仍按单格读取。 */
public class TallCropBlock extends HarvestKitCropBlock {
    /** 从这一阶段起需要上方空间，留株采摘后也回到这一阶段。 */
    protected static final int TALL_AGE = 4;
    public static final EnumProperty<Part> PART = EnumProperty.of("part", Part.class);
    private static final VoxelShape STEM = createCuboidShape(2, 0, 2, 14, 16, 14);
    private static final VoxelShape[] TOPS = {
            createCuboidShape(1, 0, 1, 15, 5, 15), createCuboidShape(1, 0, 1, 15, 9, 15),
            createCuboidShape(1, 0, 1, 15, 12, 15), createCuboidShape(1, 0, 1, 15, 15, 15)
    };

    public enum Part implements StringIdentifiable {
        /** 幼苗，或尚未再次生长的旧版植株。 */
        SINGLE("single"),
        /** 两格植株的根。 */
        LOWER("lower"),
        /** 随根更新的冠部。 */
        UPPER("upper");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }

    private final boolean pickable;

    TallCropBlock(Settings settings, boolean pickable) {
        super(settings);
        this.pickable = pickable;
        setDefaultState(getDefaultState().with(PART, Part.SINGLE));
    }

    /** 供种子提示与实际交互共用。 */
    public boolean isPickable() {
        return pickable;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PART);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(PART)) {
            case SINGLE -> super.getOutlineShape(state, world, pos, context);
            case LOWER -> STEM;
            case UPPER -> TOPS[Math.max(0, getAge(state) - TALL_AGE)];
        };
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        if (state.get(PART) == Part.UPPER) {
            return isRoot(world.getBlockState(pos.down()));
        }
        return super.canPlaceAt(state, world, pos);
    }

    private boolean isRoot(BlockState state) {
        return state.isOf(this) && state.get(PART) == Part.LOWER;
    }

    /** 上下半株必须同种。只从根向上传递年龄和方向，避免循环更新。 */
    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                  WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(PART) == Part.UPPER && direction == Direction.DOWN) {
            return isRoot(neighbor) ? neighbor.with(PART, Part.UPPER) : Blocks.AIR.getDefaultState();
        }
        if (isRoot(state) && direction == Direction.UP
                && !(neighbor.isOf(this) && neighbor.get(PART) == Part.UPPER)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(PART) != Part.UPPER && super.hasRandomTicks(state);
    }

    /** 只允许长进空气或本株已有的顶部，骨粉跳级也不能覆盖其他方块。 */
    protected int growthLimit(WorldView world, BlockPos pos, BlockState root) {
        BlockPos above = pos.up();
        if (!world.isOutOfHeightLimit(above)) {
            BlockState top = world.getBlockState(above);
            if (top.isAir() || (isRoot(root) && top.isOf(this) && top.get(PART) == Part.UPPER)) {
                return getMaxAge();
            }
        }
        return TALL_AGE - 1;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!hasRandomTicks(state) || world.getBaseLightLevel(pos, 0) < 9) return;
        // 与原版 CropBlock 使用相同的光照、耕地湿度及密植修正。
        if (random.nextInt((int) (25.0F / getAvailableMoisture(this, world, pos)) + 1) == 0) {
            advance(world, pos, state, 1);
        }
    }

    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        BlockPos base = state.get(PART) == Part.UPPER ? pos.down() : pos;
        BlockState root = world.getBlockState(base);
        return root.isOf(this) && root.get(PART) != Part.UPPER && getAge(root) < growthLimit(world, base, root);
    }

    @Override
    public void applyGrowth(World world, BlockPos pos, BlockState state) {
        BlockPos base = state.get(PART) == Part.UPPER ? pos.down() : pos;
        BlockState root = world.getBlockState(base);
        if (root.isOf(this) && root.get(PART) != Part.UPPER) {
            advance(world, base, root, getGrowthAmount(world));
        }
    }

    private void advance(World world, BlockPos base, BlockState root, int amount) {
        int age = Math.min(getAge(root) + amount, growthLimit(world, base, root));
        if (age <= getAge(root)) return;
        // 已经搭架的幼苗从播种时就占两格，长高前也要保留架子。
        BlockState next = root.with(AGE, age);
        if (age >= TALL_AGE) next = next.with(PART, Part.LOWER);
        // 初次长高才放置顶部，此后由根部的邻居更新同步。
        if (world.setBlockState(base, next, NOTIFY_LISTENERS) && age >= TALL_AGE && !isRoot(root)) {
            world.setBlockState(base.up(), next.with(PART, Part.UPPER), NOTIFY_ALL);
        }
    }

    /** 空手采摘只给收获物。挖掉整株时仍只结算原有掉落表一次。 */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!pickable || !isMature(state) || !player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        BlockPos base = state.get(PART) == Part.UPPER ? pos.down() : pos;
        BlockState root = world.getBlockState(base);
        if (!root.isOf(this) || !isMature(root)) return ActionResult.PASS;
        if (!world.isClient) {
            // 旧版单格植株采完先回到幼苗末期，下次生长时再检查上方空间。
            BlockState picked = root.with(AGE, isRoot(root) ? TALL_AGE : TALL_AGE - 1);
            world.setBlockState(base, picked, NOTIFY_ALL);
            // 所有收获物与耕地作物同 ID，豆类额外留一粒供播种。
            var fruit = Registries.ITEM.get(Registries.BLOCK.getId(this));
            dropStack(world, pos, new ItemStack(fruit, fruit == asItem() ? 2 : 1));
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1, 1);
            world.emitGameEvent(GameEvent.BLOCK_CHANGE, base, GameEvent.Emitter.of(player, picked));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
        return state.get(PART) == Part.UPPER ? List.of() : super.getDroppedStacks(state, builder);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        BlockState broken = super.onBreak(world, pos, state, player);
        if (!world.isClient && state.get(PART) == Part.UPPER) {
            // 先静默移除根，保留玩家正在挖的顶部。原版用返回的根状态和实际工具
            // 结算 afterBreak，这样时运仍然生效，创造模式也不会触发邻居掉落。
            BlockState root = world.getBlockState(pos.down());
            if (isRoot(root) && world.setBlockState(pos.down(), Blocks.AIR.getDefaultState(),
                    NOTIFY_ALL | FORCE_STATE | SKIP_DROPS)) {
                return root;
            }
        }
        return broken;
    }
}
