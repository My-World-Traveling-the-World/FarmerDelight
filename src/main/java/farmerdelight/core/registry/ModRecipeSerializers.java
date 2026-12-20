package farmerdelight.core.registry;

import farmerdelight.cooking.CookingRecipeSerializer;
import farmerdelight.processing.recipe.SimpleProcessingRecipeSerializer;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * 配方序列化器注册表：与 {@link ModRecipeTypes} 一一对应。
 */
public final class ModRecipeSerializers {

    public static final SimpleProcessingRecipeSerializer SIMPLE_PROCESSING =
            register("simple_processing", new SimpleProcessingRecipeSerializer());
    public static final CookingRecipeSerializer COOKING =
            register("cooking", new CookingRecipeSerializer());

    private ModRecipeSerializers() {
    }

    /**
     * 登记全部自定义配方序列化器。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    private static <T extends RecipeSerializer<?>> T register(String path, T serializer) {
        return Registry.register(Registries.RECIPE_SERIALIZER, ModIdentifier.of(path), serializer);
    }
}
