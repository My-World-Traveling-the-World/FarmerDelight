package farmerdelight.food;

import com.mojang.serialization.MapCodec;
import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import vectorwing.farmersdelight.common.item.KnifeItem;

import java.util.List;

/** 整轮随随机刻熟成，开轮后只记录剩余份数，避免逐格维护计时器。 */
public final class CheeseWheelBlock extends Block {
    /** 由注册设置重建奶酪轮。 */
    private static final MapCodec<CheeseWheelBlock> CODEC = createCodec(CheeseWheelBlock::new);
    /** 最后一级为陈年，达到后停止熟成。 */
    private static final int VINTAGE = 2;
    /** 一轮分成四个象限，与模型的旋转顺序一致。 */
    private static final int PORTIONS = 4;
    /** 0 为鲜轮，1 为熟成，2 为陈年。 */
    public static final IntProperty AGE = IntProperty.of("age", 0, VINTAGE);
    /** 已切出的份数，最后一份取走后直接清空方块。 */
    public static final IntProperty CUTS = IntProperty.of("cuts", 0, PORTIONS - 1);
    /** 兼容以公共标签登记的其他模组刀具。 */
    private static final TagKey<Item> KNIVES = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/knife"));
    /** 亮度上限，调高后更多位置享受地窖加速。 */
    private static final int CELLAR_LIGHT_LIMIT = 7;
    /** 从西北角顺时针切走，每份仅在外角缺一像素。 */
    private static final VoxelShape[] SHAPES = shapes();

    /**
     * 初始化未开轮的鲜奶酪。
     * @param settings 注册设置，不能为 null
     */
    public CheeseWheelBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(AGE, 0).with(CUTS, 0));
    }

    /** @return 用于重建奶酪轮的编解码器 */
    @Override
    protected MapCodec<CheeseWheelBlock> getCodec() {
        return CODEC;
    }

    /**
     * 注册熟成阶段与切口。
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE, CUTS);
    }

    /**
     * 从最后一份向前累加剩余选框。
     * @return 按切口数索引的四个选框，坐标单位为 1/16 格
     */
    private static VoxelShape[] shapes() {
        var shapes = new VoxelShape[PORTIONS];
        var remaining = VoxelShapes.empty();
        // 两条宽 10 像素的长方体交叠，只去掉整轮四角的 1×1 像素。
        var wheel = VoxelShapes.union(createCuboidShape(2, 0, 3, 14, 6, 13),
                createCuboidShape(3, 0, 2, 13, 6, 14));
        // 以模型中心为界，按西南、东南、东北、西北的顺序补回方块。
        for (int index = PORTIONS - 1; index >= 0; index--) {
            int x = index == 1 || index == 2 ? 8 : 2;
            int z = index >= 2 ? 8 : 2;
            remaining = VoxelShapes.union(remaining, createCuboidShape(x, 0, z, x + 6, 6, z + 6));
            shapes[index] = VoxelShapes.combineAndSimplify(remaining, wheel, BooleanBiFunction.AND);
        }
        return shapes;
    }

    /**
     * 原版碰撞检测沿用选框，切掉的部分不再遮挡视线或支撑玩家。
     * @param state 当前奶酪状态，不能为 null
     * @param world 方块视图，不能为 null
     * @param pos 轮心所在格，不能为 null
     * @param context 查询上下文，不能为 null
     * @return 剩余奶酪的选框
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(CUTS)];
    }

    /**
     * 检查承托面。
     * @param state 待放置的状态，不能为 null
     * @param world 世界视图，不能为 null
     * @param pos 放置位置，不能为 null
     * @return 下方是否有完整顶面
     */
    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    /**
     * 失去支撑时交由原版结算剩余份数。
     * @param state 奶酪状态，不能为 null
     * @param side 邻格方向，不能为 null
     * @param neighbor 邻格新状态，不能为 null
     * @param world 可更新的世界，不能为 null
     * @param pos 奶酪位置，不能为 null
     * @param neighborPos 邻格位置，不能为 null
     * @return 无支撑时为空气，否则保留原状态
     */
    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        // 仅下方变化会影响支撑。
        if (side == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        return state;
    }

    /**
     * 开轮后锁定阶段。
     * @param state 当前状态，不能为 null
     * @return 是否仍能熟成
     */
    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(CUTS) == 0 && state.get(AGE) < VINTAGE;
    }

    /**
     * 暗处每次随机刻有一半机会晋级，亮处为四分之一。
     * @param state 当前状态，不能为 null
     * @param world 服务端世界，不能为 null
     * @param pos 奶酪位置，不能为 null
     * @param random 随机刻来源，不能为 null
     */
    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 避免外部强制随机刻令开轮或陈年的奶酪再次变化。
        if (!hasRandomTicks(state)) return;
        // 地窖的平均等待时间减半，露天也能熟成。
        int chanceDenominator = world.getLightLevel(pos) <= CELLAR_LIGHT_LIMIT ? 2 : 4;
        if (random.nextInt(chanceDenominator) == 0) {
            world.setBlockState(pos, state.cycle(AGE), NOTIFY_ALL);
        }
    }

    private static ItemStack portion(BlockState state, int count) {
        // 陈年轮产出独立食材，普通熟成轮沿用发酵桶产物。
        String id = state.get(AGE) == VINTAGE ? "vintage_cheese" : "cheese";
        return new ItemStack(Registries.ITEM.get(ModIdentifier.of(id)), count);
    }

    /**
     * 整轮沿用掉落表保存阶段，残轮只返还尚未切出的份额。
     * @param state 拆除前状态，不能为 null
     * @param builder 掉落上下文，不能为 null
     * @return 通过掉落条件的整轮或剩余奶酪，未通过时为空列表
     */
    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
        var drops = super.getDroppedStacks(state, builder);
        // 遵守爆炸损毁等掉落条件。
        if (drops.isEmpty() || state.get(CUTS) == 0) return drops;
        return List.of(portion(state, PORTIONS - state.get(CUTS)));
    }

    /**
     * 空手查看阶段，持刀按份取走已熟成的奶酪。
     * @param stack 使用的物品，可为空栈，不能为 null
     * @param state 当前状态，不能为 null
     * @param world 交互世界，不能为 null
     * @param pos 奶酪位置，不能为 null
     * @param player 操作者，不能为 null
     * @param hand 交互手，不能为 null
     * @param hit 命中信息，不能为 null
     * @return 查看或切分成功时消耗交互，其他物品交回默认逻辑
     */
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        boolean knife = stack.getItem() instanceof KnifeItem || stack.isIn(KNIVES);
        // 不拦截其他物品的放置与使用。
        if (!knife && !stack.isEmpty()) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // 只在服务端结算产物和耐久。
        if (world.isClient) return ItemActionResult.SUCCESS;
        int remaining = PORTIONS - state.get(CUTS);
        // 鲜轮不能提前切，与空手查看共用阶段显示。
        if (!knife || state.get(AGE) == 0) {
            String key = getTranslationKey() + ".stage." + state.get(AGE);
            player.sendMessage(Text.translatable(key, remaining), true);
            return ItemActionResult.CONSUME;
        }
        // 最后一份直接移除，避免再次触发残轮掉落。
        if (remaining == 1) {
            world.removeBlock(pos, false);
        } else {
            world.setBlockState(pos, state.cycle(CUTS), NOTIFY_ALL);
        }
        player.getInventory().offerOrDrop(portion(state, 1));
        stack.damage(1, player, LivingEntity.getSlotForHand(hand));
        world.playSound(null, pos, SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.BLOCKS, 1.0F, 1.25F);
        return ItemActionResult.CONSUME;
    }
}
