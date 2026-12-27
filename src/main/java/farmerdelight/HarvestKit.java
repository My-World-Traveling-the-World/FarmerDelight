package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModCreativeTabs;
import farmerdelight.core.registry.ModItems;
import farmerdelight.crop.ModCrops;
import farmerdelight.loot.HarvestLoot;
import farmerdelight.processing.PreservingRecipe;
import net.fabricmc.api.ModInitializer;

/** 模组公共入口，负责两端共用的内容注册。渲染和悬停提示由客户端入口单独挂载。 */
public final class HarvestKit implements ModInitializer {
    /** 在 Fabric 初始化时注册加工配方和游戏内容，最后挂载引用这些物品的创造栏。 */
    @Override
    public void onInitialize() {
        PreservingRecipe.register();
        farmerdelight.processing.CoffeeRecipe.register();
        farmerdelight.processing.CoffeeMachineScreenHandler.register();
        ModBlocks.register();
        farmerdelight.processing.BarrelScreenHandler.register();
        farmerdelight.processing.FermentationScreenHandler.register();
        ModCrops.register();
        ModItems.register();
        HarvestLoot.register();
        ModCreativeTabs.register();
    }
}
