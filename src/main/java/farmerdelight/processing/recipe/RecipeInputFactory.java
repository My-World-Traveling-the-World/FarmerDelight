package farmerdelight.processing.recipe;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 从物品栏构造配方输入快照。
 */
public final class RecipeInputFactory {

    private RecipeInputFactory() {
    }

    /**
     * 复制物品栏全部槽位，避免匹配过程改到真实库存。
     *
     * @param inventory 设备物品栏，不能为 null
     * @return 配方输入快照
     */
    public static HarvestRecipeInput fromInventory(Inventory inventory) {
        List<ItemStack> stacks = new ArrayList<>(inventory.size());
        for (int slot = 0; slot < inventory.size(); slot++) {
            stacks.add(inventory.getStack(slot).copy());
        }
        return new HarvestRecipeInput(stacks);
    }
}
