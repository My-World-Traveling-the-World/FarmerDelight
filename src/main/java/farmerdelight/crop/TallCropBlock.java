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
    /** 区分旧版单格植株和双格植株的上下部位。 */
    public static final EnumProperty<Part> PART = EnumProperty.of("part", Part.class);
    /** 双格植株下半部的固定茎秆选框。 */
    private static final VoxelShape STEM = createCuboidShape(2, 0, 2, 14, 16, 14);
    /** 按长高后的年龄依次排列的冠部选框。 */
    private static final VoxelShape[] TOPS = {
            createCuboidShape(1, 0, 1, 15, 5, 15), createCuboidShape(1, 0, 1, 15, 9, 15),
            createCuboidShape(1, 0, 1, 15, 12, 15), createCuboidShape(1, 0, 1, 15, 15, 15)
    };

    /** 植株在世界中占据的部位，名称会写入存档。 */
    public enum Part implements StringIdentifiable {
        /** 幼苗，或尚未再次生长的旧版植株。 */
        SINGLE("single"),
        /** 两格植株的根。 */
        LOWER("lower"),
        /** 随根更新的冠部。 */
        UPPER("upper");

        private final String name;

        /**
         * 绑定存档中的部位名称。
         *
         * @param name 写入方块状态的稳定名称，不能为 null
         */
        Part(String name) {
            this.name = name;
        }

        /**
         * 提供方块状态序列化名称。
         *
         * @return 资源文件与存档共用的部位标识
         */
        @Override
        public String asString() {
            return name;
        }
    }

    private final boolean pickable;

    /**
     * 创建由根部统一管理生长的高秆作物。
     *
     * @param settings 注册时的方块设置，不能为 null
     * @param pickable 是否允许空手留株采摘
     */
    TallCropBlock(Settings settings, boolean pickable) {
        super(settings);
        this.pickable = pickable;
        setDefaultState(getDefaultState().with(PART, Part.SINGLE));
    }

    /**
     * 供种子提示与实际交互共用。
     *
     * @return 成熟后能否空手采摘
     */
    public boolean isPickable() {
        return pickable;
    }

    /**
     * 将植株部位加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PART);
    }

    /**
     * 按部位和成熟度选择命中范围。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 幼苗、茎秆或相应阶段的冠部轮廓
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // 单格沿用原版选框，长高后茎秆固定，冠部从长高阈值开始按年龄索引。
        return switch (state.get(PART)) {
            case SINGLE -> super.getOutlineShape(state, world, pos, context);
            case LOWER -> STEM;
            case UPPER -> TOPS[Math.max(0, getAge(state) - TALL_AGE)];
        };
    }

    /**
     * 检查冠部下方的根或根部下方的耕地。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @return 当前位置能否维持该部位
     */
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

    /**
     * 上下半株必须同种。只从根向上传递年龄和方向，避免循环更新。
     *
     * @param state 当前方块状态，不能为 null
     * @param direction 指向发生变化的邻格的方向，不能为 null
     * @param neighbor 更新后的邻格状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param neighborPos 发生变化的邻格坐标，不能为 null
     * @return 更新后的植株状态，失去支撑时为空气
     */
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

    /**
     * 排除冠部以免双格植株重复生长。
     *
     * @param state 当前方块状态，不能为 null
     * @return 该部位是否仍需随机生长
     */
    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(PART) != Part.UPPER && super.hasRandomTicks(state);
    }

    /**
     * 只允许长进空气或本株已有的顶部，骨粉跳级也不能覆盖其他方块。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param root 根部的方块状态，不能为 null
     * @return 允许达到的最高年龄，受阻时停在单格末期
     */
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

    /**
     * 按原版光照和耕地湿度规则尝试生长一级。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param random 游戏提供的随机源，不能为 null
     */
    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 随机生长要求光照至少为 9，冠部和成熟植株不再单独推进。
        if (!hasRandomTicks(state) || world.getBaseLightLevel(pos, 0) < 9) return;
        // 与原版 CropBlock 使用相同的光照、耕地湿度及密植修正。
        if (random.nextInt((int) (25.0F / getAvailableMoisture(this, world, pos)) + 1) == 0) {
            advance(world, pos, state, 1);
        }
    }

    /**
     * 将点击位置换算到根部后检查剩余生长空间。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @return 施肥能否继续提高年龄
     */
    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        BlockPos base = state.get(PART) == Part.UPPER ? pos.down() : pos;
        BlockState root = world.getBlockState(base);
        return root.isOf(this) && root.get(PART) != Part.UPPER && getAge(root) < growthLimit(world, base, root);
    }

    /**
     * 将骨粉效果施加到根部，允许一次跨过多个阶段。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     */
    @Override
    public void applyGrowth(World world, BlockPos pos, BlockState state) {
        BlockPos base = state.get(PART) == Part.UPPER ? pos.down() : pos;
        BlockState root = world.getBlockState(base);
        if (root.isOf(this) && root.get(PART) != Part.UPPER) {
            advance(world, base, root, getGrowthAmount(world));
        }
    }

    /**
     * 将年龄限制在当前空间允许的范围内，首次长高时补齐冠部。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param base 底部基准格坐标，不能为 null
     * @param root 根部的方块状态，不能为 null
     * @param amount 本次增加的生长阶段数，须为正
     */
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

    /**
     * 空手采摘只给收获物。挖掉整株时仍只结算原有掉落表一次。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 采摘成功时确认交互，否则交由后续逻辑处理
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // 只接管允许留株的成熟作物，手持物品时保留原有使用行为。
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

    /**
     * 由根部统一结算整株掉落。
     *
     * @param state 当前方块状态，不能为 null
     * @param builder 本次破坏的战利品上下文构建器，不能为 null
     * @return 冠部为空列表，其他部位按战利品表结算
     */
    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
        return state.get(PART) == Part.UPPER ? List.of() : super.getDroppedStacks(state, builder);
    }

    /**
     * 从顶部破坏时静默移除根部，让原版按实际工具结算一次。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @return 成功移除根部时为根部状态，否则沿用父类结果
     */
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
