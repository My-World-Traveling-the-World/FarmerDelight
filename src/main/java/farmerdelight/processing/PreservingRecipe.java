package farmerdelight.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import farmerdelight.core.registry.ModBlocks;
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

/** Single-ingredient preservation uses vanilla matching and network packets with counted batches. */
public final class PreservingRecipe extends AbstractCookingRecipe {
    public enum Method {
        DRYING("drying", 600), FERMENTING("fermenting", 1200),
        STEAMING("steaming", 400), SMOKE_CURING("smoke_curing", 600), CHURNING("churning", 100);

        private final Identifier id;
        private final RecipeType<PreservingRecipe> type = new RecipeType<>() {
            @Override public String toString() { return id.toString(); }
        };
        private final CookingRecipeSerializer<PreservingRecipe> serializer;

        public RecipeType<PreservingRecipe> type() {
            return type;
        }

        public PreservingBlock station() {
            return switch (this) {
                case DRYING -> ModBlocks.DRYING_RACK;
                case FERMENTING -> ModBlocks.FERMENTATION_BARREL;
                case STEAMING -> ModBlocks.BAMBOO_STEAMER;
                case SMOKE_CURING -> ModBlocks.SMOKEHOUSE;
                case CHURNING -> ModBlocks.ICE_CHURN;
            };
        }

        Method(String path, int ticks) {
            id = ModIdentifier.of(path);
            serializer = new BatchSerializer(this, ticks);
        }
    }

    // Vanilla cooking JSON uses VALIDATED_UNCOUNTED_CODEC, even though its packet preserves counts.
    private static final class BatchSerializer extends CookingRecipeSerializer<PreservingRecipe> {
        private final MapCodec<PreservingRecipe> codec;

        BatchSerializer(Method method, int ticks) {
            super((group, category, input, result, xp, time) ->
                    new PreservingRecipe(method, group, category, input, result, xp, time), ticks);
            codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(PreservingRecipe::getGroup),
                    CookingRecipeCategory.CODEC.optionalFieldOf("category", CookingRecipeCategory.MISC)
                            .forGetter(PreservingRecipe::getCategory),
                    Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
                    ItemStack.VALIDATED_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                    Codec.FLOAT.optionalFieldOf("experience", 0F).forGetter(PreservingRecipe::getExperience),
                    Codec.INT.optionalFieldOf("cookingtime", ticks).forGetter(PreservingRecipe::getCookingTime)
            ).apply(instance, (group, category, input, result, xp, time) ->
                    new PreservingRecipe(method, group, category, input, result, xp, time)));
        }

        @Override public MapCodec<PreservingRecipe> codec() { return codec; }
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

    @Override public RecipeType<PreservingRecipe> getType() { return method.type; }
    @Override public RecipeSerializer<?> getSerializer() { return method.serializer; }
    @Override public boolean isIgnoredInRecipeBook() { return true; }
}
