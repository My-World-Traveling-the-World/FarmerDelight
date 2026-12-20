package farmerdelight.core.registry;

import farmerdelight.crop.ModCrops;
import farmerdelight.processing.PreservingRecipe.Method;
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
                    for (Method method : Method.values()) entries.add(method.station());
                    ModItems.all().forEach(entries::add);
                    ModCrops.all().forEach(crop -> entries.add(crop.fruit()));
                    ModCrops.all().forEach(crop -> {
                        if (crop.seeds() != crop.fruit()) entries.add(crop.seeds());
                    });
                    ModCrops.all().forEach(crop -> entries.add(crop.wild()));
                }).build());
    }
}
