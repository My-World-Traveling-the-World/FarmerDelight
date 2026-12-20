package farmerdelight.core.registry;

import farmerdelight.cooking.CookingRecipe;
import farmerdelight.processing.recipe.SimpleProcessingRecipe;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * 配方类型注册表：预处理与烹饪各自独立类型。
 */
public final class ModRecipeTypes {

    public static final RecipeType<SimpleProcessingRecipe> SIMPLE_PROCESSING = register("simple_processing");
    public static final RecipeType<CookingRecipe> COOKING = register("cooking");

    private ModRecipeTypes() {
    }

    /**
     * 登记全部自定义配方类型。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    private static <T extends Recipe<?>> RecipeType<T> register(String path) {
        return Registry.register(Registries.RECIPE_TYPE, ModIdentifier.of(path), new RecipeType<T>() {
            @Override
            public String toString() {
                return ModIdentifier.NAMESPACE + ":" + path;
            }
        });
    }
}
