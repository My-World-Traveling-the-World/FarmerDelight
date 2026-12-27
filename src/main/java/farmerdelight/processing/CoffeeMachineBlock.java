package farmerdelight.processing;

import com.mojang.serialization.MapCodec;
import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.ItemScatterer;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** 老式咖啡机将炉火保存在方块状态中，方块实体在菜单关闭后继续萃取。 */
public final class CoffeeMachineBlock extends BlockWithEntity {
    /** 铜炉与上方锅体的选取范围，单位为十六分之一格。 */
    private static final VoxelShape SHAPE = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 5, 15), createCuboidShape(2, 5, 2, 14, 14, 14),
            createCuboidShape(5, 14, 5, 11, 16, 11), createCuboidShape(0, 8, 2, 16, 10, 14));

    /**
     * 初次放置必须手动点火。
     * @param settings 已配置光照的方块属性，不能为 null
     */
    public CoffeeMachineBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.LIT, false).with(Properties.HORIZONTAL_FACING, Direction.NORTH));
    }

    /** @return 从方块属性重建咖啡机的编解码器 */
    @Override protected MapCodec<CoffeeMachineBlock> getCodec() { return createCodec(CoffeeMachineBlock::new); }

    /**
     * 同步出杯方向与底火。
     * @param builder 当前方块状态构建器，不能为 null
     */
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING, Properties.LIT);
    }

    /**
     * 出杯口朝向放置者。
     * @param context 本次放置上下文，不能为 null
     * @return 未点火的朝向状态
     */
    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    /**
     * 让选框贴合底座与锅盖。
     * @param state 当前状态，不能为 null
     * @param world 方块视图，不能为 null
     * @param pos 设备坐标，不能为 null
     * @param context 查询上下文，不能为 null
     * @return 组合轮廓
     */
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    /**
     * 火源只点燃内置炉膛，铲子可熄火并使已打开的菜单失效。
     * @param stack 手持物，不能为 null
     * @param state 当前状态，不能为 null
     * @param world 交互世界，不能为 null
     * @param pos 设备坐标，不能为 null
     * @param player 操作者，不能为 null
     * @param hand 交互手，不能为 null
     * @param hit 命中位置，不能为 null
     * @return 工具处理结果，普通物品转交默认交互
     */
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                              PlayerEntity player, Hand hand, BlockHitResult hit) {
        boolean ignite = stack.isOf(Items.FLINT_AND_STEEL) || stack.isOf(Items.FIRE_CHARGE);
        // 只接管能改变炉火的操作，避免反复消耗耐久。
        if (state.get(Properties.LIT) ? !stack.isIn(ItemTags.SHOVELS) : !ignite) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // 仅由服务端扣除工具消耗并广播声光变化。
        if (!world.isClient) {
            world.setBlockState(pos, state.with(Properties.LIT, ignite));
            world.playSound(null, pos, ignite ? SoundEvents.ITEM_FLINTANDSTEEL_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS, 1, 1);
            // 火焰弹按个消耗，其余工具只损耗一点耐久。
            if (stack.isOf(Items.FIRE_CHARGE)) stack.decrementUnlessCreative(1, player);
            else stack.damage(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemActionResult.success(world.isClient);
    }

    /**
     * 冷炉只提示点火方式。
     * @param state 当前状态，不能为 null
     * @param world 交互世界，不能为 null
     * @param pos 设备坐标，不能为 null
     * @param player 使用者，不能为 null
     * @param hit 命中位置，不能为 null
     * @return 已处理的交互结果
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // 服务端决定能否打开菜单，客户端等待同步。
        if (!world.isClient) {
            if (state.get(Properties.LIT) && world.getBlockEntity(pos) instanceof CoffeeMachineBlockEntity machine) {
                player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, inventory, user) ->
                        new CoffeeMachineScreenHandler(id, inventory, machine), getName()));
            } else {
                player.sendMessage(Text.translatable("coffee_machine.harvestkit.ignite"), true);
            }
        }
        return ActionResult.success(world.isClient);
    }

    /**
     * 沿用铜制分面模型。
     * @param state 当前状态，不能为 null
     * @return 模型渲染模式
     */
    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

    /**
     * 为每台设备创建独立库存。
     * @param pos 设备位置，不能为 null
     * @param state 当前状态，不能为 null
     * @return 新咖啡机实体
     */
    @Override public CoffeeMachineBlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CoffeeMachineBlockEntity(pos, state);
    }

    /**
     * 只在服务端点火时推进萃取。
     * @param world 当前世界，不能为 null
     * @param state 当前状态，不能为 null
     * @param type 待更新的实体类型，不能为 null
     * @param <T> 方块实体类型
     * @return 匹配的更新器，冷炉或客户端返回 null
     */
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state,
                                                                            BlockEntityType<T> type) {
        if (world.isClient || !state.get(Properties.LIT)) return null;
        return validateTicker(type, ModBlocks.COFFEE_MACHINE_ENTITY, CoffeeMachineBlockEntity::tick);
    }

    /**
     * 真正拆机时返还库存，点火和熄火不掉落。
     * @param state 旧状态，不能为 null
     * @param world 设备世界，不能为 null
     * @param pos 设备位置，不能为 null
     * @param next 新状态，不能为 null
     * @param moved 是否由移动触发
     */
    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!world.isClient && !next.isOf(this) && world.getBlockEntity(pos) instanceof CoffeeMachineBlockEntity machine) {
            ItemScatterer.spawn(world, pos, machine.inventory);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
