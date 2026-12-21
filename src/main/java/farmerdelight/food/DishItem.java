package farmerdelight.food;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** 对方块使用时按原版 BlockItem 放置，对空气使用时按原食物组件进食。 */
public final class DishItem extends BlockItem {
    public DishItem(DishBlock block, Settings settings) {
        super(block, settings);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        // 放置不经过这里。只有实际吃掉一份时才返还厨锅配方指定的餐具。
        ItemStack container = stack.getRecipeRemainder();
        ItemStack remaining = super.finishUsing(stack, world, user);
        if (container.isEmpty()) return remaining;
        if (remaining.isEmpty()) return container;
        if (!world.isClient && user instanceof PlayerEntity player && !player.isCreative()) {
            player.getInventory().offerOrDrop(container);
        }
        return remaining;
    }
}
