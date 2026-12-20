package farmerdelight;

import farmerdelight.crop.CropDefinition;
import farmerdelight.crop.ModCrops;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

public final class HarvestKitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (CropDefinition crop : ModCrops.all()) {
            BlockRenderLayerMap.INSTANCE.putBlock(crop.cropBlock(), RenderLayer.getCutout());
        }
    }
}
