package farmerdelight.processing.recipe;

import farmerdelight.core.registry.ModRecipeSerializers;
import farmerdelight.core.registry.ModRecipeTypes;
import farmerdelight.core.util.RecipeMatchUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.world.World;

import java.util.List;

/**
 * 轻量加工配方：烘干、压榨、腌制、酿酒、陈化共用，仅用 kind 区分。
 *
 * @param kind        加工种类
 * @param ingredients 带数量的原料列表
 * @param result      产物
 * @param time        加工时长，单位 tick
 */
public record SimpleProcessingRecipe(
        ProcessingKind kind,
        List<SizedIngredient> ingredients,
        ItemStack result,
        int time
) implements HarvestRecipe {

    @Override
    public boolean matches(HarvestRecipeInput input, World world) {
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
        return ModRecipeSerializers.SIMPLE_PROCESSING;
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SIMPLE_PROCESSING;
    }
}
