package farmerdelight.cooking;

import farmerdelight.core.registry.ModRecipeSerializers;
import farmerdelight.core.registry.ModRecipeTypes;
import farmerdelight.core.util.RecipeMatchUtil;
import farmerdelight.processing.recipe.HarvestRecipe;
import farmerdelight.processing.recipe.HarvestRecipeInput;
import farmerdelight.processing.recipe.SizedIngredient;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.world.World;

import java.util.List;

/**
 * 烹饪配方：五种设备共用，通过 station 过滤。
 *
 * @param station     烹饪站点
 * @param ingredients 主料
 * @param seasonings  调料规则
 * @param result      产物
 * @param container   容器返还，可为空堆叠
 * @param time        烹饪时长，单位 tick
 */
public record CookingRecipe(
        CookingStation station,
        List<SizedIngredient> ingredients,
        List<SeasoningRule> seasonings,
        ItemStack result,
        ItemStack container,
        int time
) implements HarvestRecipe {

    @Override
    public boolean matches(HarvestRecipeInput input, World world) {
        if (input instanceof CookingRecipeInput cookingInput && cookingInput.station() != station) {
            return false;
        }
        return RecipeMatchUtil.matchesUnordered(input.stacks(), ingredients);
    }

    @Override
    public ItemStack resultItem() {
        return result.copy();
    }

    @Override
    public int processingTime() {
        return time;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.COOKING;
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.COOKING;
    }
}
