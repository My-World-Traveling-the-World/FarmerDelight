package farmerdelight;

import farmerdelight.core.registry.ModScreenHandlers;
import farmerdelight.crop.CropCatalog;
import farmerdelight.crop.CropDefinition;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

/**
 * 客户端入口：只负责挂载渲染与界面初始化。
 */
public class HarvestKitClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModScreenHandlers.registerClient();
        for (CropDefinition crop : CropCatalog.all()) {
            BlockRenderLayerMap.INSTANCE.putBlock(crop.cropBlock().get(), RenderLayer.getCutout());
        }
    }
}
