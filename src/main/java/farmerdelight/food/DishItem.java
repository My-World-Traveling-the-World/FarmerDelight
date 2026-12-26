package farmerdelight.food;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** 对方块使用时按原版 BlockItem 放置，对空气使用时按原食物组件进食。 */
public final class DishItem extends BlockItem {
    /**
     * 将可进食物品关联到对应的摆盘方块。
     *
     * @param block 与餐食同名的摆盘方块，不能为 null
     * @param settings 含食物组件的物品设置，不能为 null
     */
    public DishItem(DishBlock block, Settings settings) {
        super(block, settings);
    }

    /**
     * 吃完一份后按配方返还餐具，仍有食物时另行交给生存玩家。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param user 实际进食的实体，不能为 null
     * @return 剩余食物，吃完最后一份时为餐具或空栈
     */
    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        // 放置不经过这里。只有实际吃掉一份时才返还厨锅配方指定的餐具。
        ItemStack container = stack.getRecipeRemainder();
        ItemStack remaining = super.finishUsing(stack, world, user);
        if (container.isEmpty()) return remaining;
        // 最后一份吃完后直接用餐具替换手中物品，无需占用额外背包格。
        if (remaining.isEmpty()) return container;
        if (!world.isClient && user instanceof PlayerEntity player && !player.isCreative()) {
            player.getInventory().offerOrDrop(container);
        }
        return remaining;
    }
}
