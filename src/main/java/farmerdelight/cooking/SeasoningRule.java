package farmerdelight.cooking;

import net.minecraft.recipe.Ingredient;

/**
 * 调料规则：可选调料缺失时仍能产出基础菜品。
 *
 * @param ingredient 调料匹配条件，不能为 null
 * @param optional   是否可选
 */
public record SeasoningRule(
        Ingredient ingredient,
        boolean optional
) {
}
