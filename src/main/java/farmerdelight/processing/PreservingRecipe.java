package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.AbstractCookingRecipe;
import net.minecraft.recipe.CookingRecipeSerializer;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.book.CookingRecipeCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Single-ingredient preservation uses vanilla matching, JSON and packet codecs. */
public final class PreservingRecipe extends AbstractCookingRecipe {
    public enum Method {
        DRYING("drying", 600), FERMENTING("fermenting", 1200);

        private final Identifier id;
        final RecipeType<PreservingRecipe> type = new RecipeType<>() {
            @Override public String toString() { return id.toString(); }
        };
        private final CookingRecipeSerializer<PreservingRecipe> serializer;

        Method(String path, int ticks) {
            id = ModIdentifier.of(path);
            serializer = new CookingRecipeSerializer<>((group, category, input, result, xp, time) ->
                    new PreservingRecipe(this, group, category, input, result, xp, time), ticks);
        }
    }

    private final Method method;

    private PreservingRecipe(Method method, String group, CookingRecipeCategory category,
                             Ingredient input, ItemStack result, float experience, int ticks) {
        super(method.type, group, category, input, result, experience, Math.max(1, ticks));
        this.method = method;
    }

    public static void register() {
        for (Method method : Method.values()) {
            Registry.register(Registries.RECIPE_TYPE, method.id, method.type);
            Registry.register(Registries.RECIPE_SERIALIZER, method.id, method.serializer);
        }
    }

    @Override public RecipeSerializer<?> getSerializer() { return method.serializer; }
    @Override public boolean isIgnoredInRecipeBook() { return true; }
}
