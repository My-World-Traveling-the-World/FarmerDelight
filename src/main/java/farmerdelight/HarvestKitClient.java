package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModItems;
import farmerdelight.crop.CropDefinition;
import farmerdelight.crop.ModCrops;
import farmerdelight.crop.TallCropBlock;
import farmerdelight.crop.TrellisCropBlock;
import farmerdelight.food.DishItem;
import farmerdelight.processing.PreservingBlock;
import farmerdelight.processing.PreservingBlockEntityRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import farmerdelight.processing.PreservingRecipe.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import vectorwing.farmersdelight.common.Configuration;
import vectorwing.farmersdelight.common.utility.TextUtils;

/**
 * 客户端入口：注册镂空渲染层与加工提示。
 * 作物与风干架都不是实心方块，走 cutout 才不会把背后的景物裁掉。
 */
public final class HarvestKitClient implements ClientModInitializer {

    /** 在公共注册完成后为植株和风干架指定镂空渲染层，并为设备和可加工食材添加悬停提示。 */
    @Override
    public void onInitializeClient() {
        // 耕地作物的镂空叶片和野生植株的交叉贴图都需要裁去透明像素。
        for (CropDefinition crop : ModCrops.all()) {
            BlockRenderLayerMap.INSTANCE.putBlock(crop.block(), RenderLayer.getCutout());
            BlockRenderLayerMap.INSTANCE.putBlock(crop.wild(), RenderLayer.getCutout());
        }
        // 风干架是镂空木质框架，同理
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRYING_RACK, RenderLayer.getCutout());
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(
                farmerdelight.pouch.SeedPouchScreenHandler.TYPE, farmerdelight.pouch.SeedPouchScreen::new);
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(
                farmerdelight.processing.BarrelScreenHandler.TYPE, farmerdelight.processing.BarrelScreen::new);
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(
                farmerdelight.processing.FermentationScreenHandler.TYPE, farmerdelight.processing.FermentationScreen::new);
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(
                farmerdelight.processing.CoffeeMachineScreenHandler.TYPE, farmerdelight.processing.CoffeeMachineScreen::new);
        PreservingBlockEntityRenderer.registerModels();
        BlockEntityRendererRegistry.register(ModBlocks.PRESERVING, PreservingBlockEntityRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.TRELLIS, RenderLayer.getCutout());
        // 派不是满格方块，透明边必须走 cutout，否则侧面会裁成黑洞。
        ModBlocks.pies().forEach(pie -> BlockRenderLayerMap.INSTANCE.putBlock(pie, RenderLayer.getCutout()));
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            // 两台咖啡设备的投料方式不同，提示点火和研磨的收益。
            if (stack.isOf(ModBlocks.COFFEE_MACHINE.asItem())) {
                lines.add(Text.translatable("block.harvestkit.coffee_machine.hint").formatted(Formatting.GRAY));
            }
            if (stack.isOf(ModBlocks.TRELLIS.asItem())) {
                lines.add(Text.translatable("block.harvestkit.trellis.hint").formatted(Formatting.GRAY));
            }
            if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TallCropBlock crop) {
                String key = crop instanceof TrellisCropBlock ? "tooltip.harvestkit.trellis" : "tooltip.harvestkit.tall";
                lines.add(Text.translatable(key).formatted(Formatting.GRAY));
                if (crop.isPickable()) {
                    lines.add(Text.translatable("tooltip.harvestkit.pick").formatted(Formatting.GREEN));
                }
            }
            // 设备的使用说明只依赖翻译键，尚未进入世界时也能显示。
            if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof PreservingBlock block) {
                lines.add(Text.translatable(block.getTranslationKey() + ".hint").formatted(Formatting.GRAY));
            }
            if (stack.getItem() instanceof DishItem) {
                var food = stack.get(DataComponentTypes.FOOD);
                if (food != null && !food.effects().isEmpty() && Configuration.ENABLE_FOOD_EFFECT_TOOLTIP.get()) {
                    TextUtils.addFoodEffectTooltip(stack, lines::add, 1.0F, context.getUpdateTickRate());
                }
                lines.add(Text.translatable("tooltip.harvestkit.dish").formatted(Formatting.GRAY));
            }
            if (stack.isOf(ModItems.COOKING_OIL)) {
                lines.add(Text.translatable("tooltip.harvestkit.frying").formatted(Formatting.GOLD));
            }
            var world = MinecraftClient.getInstance().world;
            // 未加载世界时没有可查询的配方，保留上面的设备说明。
            if (world == null) return;
            var input = new SingleStackRecipeInput(stack);
            // 同一食材可用于多种设备；每种方式仅展示实际投料时优先匹配的配方。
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
