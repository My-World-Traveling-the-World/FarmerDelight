package farmerdelight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import farmerdelight.pouch.SeedPouchItem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 仅替换地面拾取的入包步骤，保留原版拾取延迟、归属校验、动画、统计和进度。 */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    /**
     * 在原版向背包插入前尝试自动收种。
     * @param inventory 拾取玩家的背包，不能为 null
     * @param stack 地面物品的实际堆栈，不能为 null
     * @param original 原版或其他模组包装后的插入操作，不能为 null
     * @return 袋子或原背包成功接收物品时为真
     */
    @WrapOperation(method = "onPlayerCollision", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerInventory;insertStack(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean harvestkit$collectSeeds(PlayerInventory inventory, ItemStack stack, Operation<Boolean> original) {
        int before = stack.getCount();
        // 袋子只收下一部分时，仍要把余量交给原版背包。背包已满也要记录已入袋的拾取。
        if (SeedPouchItem.collect(inventory, stack)) return true;
        return original.call(inventory, stack) || stack.getCount() < before;
    }
}
