package farmerdelight.processing.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;

/**
 * 带数量的原料：补足原版 Ingredient 不能表达个数的缺口。
 *
 * @param ingredient 物品匹配条件，不能为 null
 * @param count      所需数量，必须大于 0
 */
public record SizedIngredient(
        Ingredient ingredient,
        int count
) {

    /**
     * 判断堆叠是否匹配该原料且数量足够。
     *
     * @param stack 待检测物品，不能为 null
     * @return 匹配且数量足够时返回 true
     */
    public boolean matches(ItemStack stack) {
        return !stack.isEmpty() && ingredient.test(stack) && stack.getCount() >= count;
    }
}
