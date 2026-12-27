package farmerdelight.food;

import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.Block;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.world.event.GameEvent;
import vectorwing.farmersdelight.common.item.DrinkableItem;

/** 保留酒桶识别的饮品类型及农夫乐事的饮用行为，只在点击支撑面时摆出杯瓶。 */
public final class PlaceableDrinkItem extends DrinkableItem {
    private final DishBlock block;

    /**
     * 将饮品绑定到同名的摆放方块。
     *
     * @param block 提供朝向和支撑检查的杯瓶方块，不能为 null
     * @param settings 包含食物组件和玻璃瓶余物的设置，不能为 null
     * @param showEffects 是否在提示中显示饮用效果
     */
    public PlaceableDrinkItem(DishBlock block, Settings settings, boolean showEffects) {
        super(settings, showEffects);
        this.block = block;
    }

    /**
     * 按原版放置上下文选择目标格，无法放置时保留普通饮用交互。
     *
     * @param context 点击方块时的手持物与命中位置，不能为 null
     * @return 成功时消耗本次交互，失败时交给后续物品使用逻辑
     */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        var placement = new ItemPlacementContext(context);
        var world = placement.getWorld();
        var pos = placement.getBlockPos();
        var player = placement.getPlayer();
        // 占用格和世界边界外不能摆放，避免替换已有方块。
        if (!placement.canPlace() || !world.getWorldBorder().contains(pos)) return ActionResult.PASS;
        var state = block.getPlacementState(placement);
        // 无玩家的自动化交互使用空碰撞上下文。
        var shape = player == null ? ShapeContext.absent() : ShapeContext.of(player);
        // 只有成功写入且下方有支撑时才能扣除手中饮品。
        if (!state.canPlaceAt(world, pos) || !world.canPlace(state, pos, shape)
                || !world.setBlockState(pos, state, Block.NOTIFY_ALL | Block.REDRAW_ON_MAIN_THREAD)) {
            return ActionResult.PASS;
        }
        var stack = placement.getStack();
        // 进度判定需要扣减前的完整物品堆。
        if (player instanceof ServerPlayerEntity serverPlayer) {
            Criteria.PLACED_BLOCK.trigger(serverPlayer, pos, stack);
        }
        var sounds = state.getSoundGroup();
        world.playSound(player, pos, sounds.getPlaceSound(), SoundCategory.BLOCKS, sounds.getVolume(), sounds.getPitch());
        world.emitGameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Emitter.of(player, state));
        stack.decrementUnlessCreative(1, player);
        return ActionResult.success(world.isClient);
    }
}
