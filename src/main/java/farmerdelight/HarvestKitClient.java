package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.crop.CropDefinition;
import farmerdelight.crop.ModCrops;
import farmerdelight.food.CheeseWheelBlock;
import farmerdelight.food.DishItem;
import farmerdelight.food.PlaceableDrinkItem;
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
 * 客户端入口：注册镂空渲染层与食物与配方提示。
 * 作物与风干架都不是实心方块，走 cutout 才不会把背后的景物裁掉。
 */
public final class HarvestKitClient implements ClientModInitializer {

    /** 在公共注册完成后为植株和风干架指定镂空渲染层，并标明可摆放的食物与食材加工配方。 */
    @Override
    public void onInitializeClient() {
        // 耕地作物和野生植株的双面叶片都需要裁去透明像素，才能保留叶缘与叶片间的空隙。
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
            var item = stack.getItem();
            var block = item instanceof BlockItem blockItem ? blockItem.getBlock() : null;
            // 搬回背包后用一行区分外观相同的熟成轮和陈年轮。
            if (block instanceof CheeseWheelBlock wheel) {
                var properties = stack.get(DataComponentTypes.BLOCK_STATE);
                // 刚合成的奶酪轮没有需要显示的熟成记录。
                if (properties != null) {
                    int age = properties.applyToState(wheel.getDefaultState()).get(CheeseWheelBlock.AGE);
                    lines.add(Text.translatable(wheel.getTranslationKey() + ".stage." + age, 4).formatted(Formatting.GRAY));
                }
            }
            if (item instanceof DishItem) {
                var food = stack.get(DataComponentTypes.FOOD);
                if (food != null && !food.effects().isEmpty() && Configuration.ENABLE_FOOD_EFFECT_TOOLTIP.get()) {
                    TextUtils.addFoodEffectTooltip(stack, lines::add, 1.0F, context.getUpdateTickRate());
                }
            }
            // 杯瓶不继承 BlockItem，整派则与其他模组共用派方块类型，只匹配本模组登记的派。
            if (item instanceof DishItem || item instanceof PlaceableDrinkItem || block instanceof CheeseWheelBlock
                    || (block != null && ModBlocks.pies().contains(block))) {
                lines.add(Text.translatable("tooltip.farmersdelight.placeable").formatted(Formatting.GRAY));
                return;
            }
            var world = MinecraftClient.getInstance().world;
            // 未加载世界时没有可查询的配方。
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
