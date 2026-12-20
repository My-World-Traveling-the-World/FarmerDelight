package farmerdelight.core.registry;

import farmerdelight.crop.ModCrops;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static void register() {
        Registry.register(Registries.ITEM_GROUP, ModIdentifier.of("main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.harvestkit.main"))
                .icon(() -> ModBlocks.DRYING_RACK.asItem().getDefaultStack())
                .entries((context, entries) -> {
                    entries.add(ModBlocks.DRYING_RACK);
                    entries.add(ModBlocks.FERMENTATION_BARREL);
                    ModItems.all().forEach(entries::add);
                    ModCrops.all().forEach(crop -> entries.add(crop.fruit()));
                    ModCrops.all().forEach(crop -> entries.add(crop.seeds()));
                }).build());
    }
}
