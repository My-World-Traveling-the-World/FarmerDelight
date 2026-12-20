package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModCreativeTabs;
import farmerdelight.core.registry.ModItems;
import farmerdelight.crop.ModCrops;
import farmerdelight.processing.PreservingRecipe;
import net.fabricmc.api.ModInitializer;

public final class HarvestKit implements ModInitializer {
    @Override
    public void onInitialize() {
        PreservingRecipe.register();
        ModBlocks.register();
        ModCrops.register();
        ModItems.register();
        ModCreativeTabs.register();
    }
}
