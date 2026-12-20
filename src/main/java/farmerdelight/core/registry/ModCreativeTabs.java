package farmerdelight.core.registry;

import farmerdelight.crop.CropCatalog;
import farmerdelight.crop.CropDefinition;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

/**
 * 创造模式物品栏：集中展示本模组方块与占位成品。
 */
public final class ModCreativeTabs {

    public static final ItemGroup MAIN = Registry.register(
            Registries.ITEM_GROUP,
            ModIdentifier.of("main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.harvestkit.main"))
                    .icon(() -> new ItemStack(ModItems.HEARTH))
                    .entries((context, entries) -> {
                        entries.add(ModItems.DRYING_RACK);
                        entries.add(ModItems.PRESS_BARREL);
                        entries.add(ModItems.FERMENTATION_BARREL);
                        entries.add(ModItems.AGING_BARREL);
                        entries.add(ModItems.HEARTH);
                        entries.add(ModItems.WOK);
                        entries.add(ModItems.STEW_POT);
                        entries.add(ModItems.STEAMER);
                        entries.add(ModItems.GRILL);
                        entries.add(ModItems.BAKING_OVEN);
                        entries.add(ModItems.SALT);
                        entries.add(ModItems.PLANT_OIL);
                        entries.add(ModItems.JUICE);
                        entries.add(ModItems.VINEGAR);
                        entries.add(ModItems.WINE_BOTTLE);
                        for (CropDefinition crop : CropCatalog.all()) {
                            entries.add(crop.seedItem().get());
                            entries.add(crop.fruitItem().get());
                        }
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }

    /**
     * 登记创造模式标签页。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }
}
