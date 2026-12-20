package farmerdelight.core.util;

import farmerdelight.processing.recipe.SizedIngredient;
import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * 配方匹配辅助：按数量与 Ingredient 判断一组输入是否满足配方。
 */
public final class RecipeMatchUtil {

    private RecipeMatchUtil() {
    }

    /**
     * 判断输入列表是否覆盖全部带数量原料。顺序无关。
     *
     * @param inputs      当前输入，不能为 null
     * @param ingredients 配方原料，不能为 null
     * @return 全部原料都能被满足时返回 true
     */
    public static boolean matchesUnordered(List<ItemStack> inputs, List<SizedIngredient> ingredients) {
        boolean[] used = new boolean[inputs.size()];
        // 逐条原料寻找尚未占用且数量足够的输入堆叠
        for (SizedIngredient ingredient : ingredients) {
            boolean found = false;
            for (int index = 0; index < inputs.size(); index++) {
                if (used[index]) {
                    continue;
                }
                ItemStack stack = inputs.get(index);
                if (ingredient.matches(stack)) {
                    used[index] = true;
                    found = true;
                    break;
                }
            }
            // 任一原料找不到匹配输入，整份配方失败
            if (!found) {
                return false;
            }
        }
        return true;
    }
}
