package farmerdelight.processing.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;

/**
 * 本模组加工配方的公共接口：统一时间与产物。
 */
public interface HarvestRecipe extends Recipe<HarvestRecipeInput> {

    /**
     * @return 加工所需时间，单位 tick
     */
    int processingTime();

    /**
     * 读取展示用产物，不依赖注册表查找。
     *
     * @return 产物堆叠的副本
     */
    ItemStack resultItem();

    @Override
    default ItemStack craft(HarvestRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return resultItem();
    }

    @Override
    default ItemStack getResult(RegistryWrapper.WrapperLookup registriesLookup) {
        return resultItem();
    }

    @Override
    default boolean fits(int width, int height) {
        return true;
    }

    @Override
    default boolean matches(HarvestRecipeInput input, World world) {
        return false;
    }
}
