package farmerdelight.processing.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.input.RecipeInput;

import java.util.ArrayList;
import java.util.List;

/**
 * 加工配方输入：把设备物品栏快照成只读槽位列表。
 */
public class HarvestRecipeInput implements RecipeInput {

    private final List<ItemStack> stacks;

    /**
     * @param stacks 输入槽快照，不能为 null
     */
    public HarvestRecipeInput(List<ItemStack> stacks) {
        this.stacks = new ArrayList<>(stacks);
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return stacks.get(slot);
    }

    @Override
    public int getSize() {
        return stacks.size();
    }

    /**
     * @return 输入槽快照的副本列表
     */
    public List<ItemStack> stacks() {
        return List.copyOf(stacks);
    }
}
