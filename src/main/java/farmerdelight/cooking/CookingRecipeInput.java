package farmerdelight.cooking;

import farmerdelight.processing.recipe.HarvestRecipeInput;
import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * 烹饪配方输入：在通用加工输入上附带当前站点。
 */
public final class CookingRecipeInput extends HarvestRecipeInput {

    private final CookingStation station;

    /**
     * @param stacks  输入槽快照，不能为 null
     * @param station 当前烹饪站点，不能为 null
     */
    public CookingRecipeInput(List<ItemStack> stacks, CookingStation station) {
        super(stacks);
        this.station = station;
    }

    /**
     * @return 当前烹饪站点
     */
    public CookingStation station() {
        return station;
    }
}
