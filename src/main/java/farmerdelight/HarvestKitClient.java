package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.crop.CropDefinition;
import farmerdelight.crop.ModCrops;
import farmerdelight.processing.PreservingBlock;
import farmerdelight.processing.PreservingRecipe.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.BlockItem;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * 客户端入口：注册镂空渲染层与加工提示。
 * 作物与风干架都不是实心方块，走 cutout 才不会把背后的景物裁掉。
 */
public final class HarvestKitClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // 作物是十字交叉模型，透明区域必须走 cutout，否则渲染成黑块
        for (CropDefinition crop : ModCrops.all()) {
            BlockRenderLayerMap.INSTANCE.putBlock(crop.block(), RenderLayer.getCutout());
            BlockRenderLayerMap.INSTANCE.putBlock(crop.wild(), RenderLayer.getCutout());
        }
        // 风干架是镂空木质框架，同理
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRYING_RACK, RenderLayer.getCutout());
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof PreservingBlock block) {
                lines.add(Text.translatable(block.getTranslationKey() + ".hint").formatted(Formatting.GRAY));
            }
            var world = MinecraftClient.getInstance().world;
            if (world == null) return;
            var input = new SingleStackRecipeInput(stack);
            for (Method method : Method.values()) {
                world.getRecipeManager().getFirstMatch(method.type(), input, world).ifPresent(entry -> {
                    var result = entry.value().getResult(world.getRegistryManager());
                    lines.add(Text.translatable("tooltip.harvestkit.process", method.station().getName(),
                            result.getName(), result.getCount()).formatted(Formatting.GOLD));
                });
            }
        });
    }
}
