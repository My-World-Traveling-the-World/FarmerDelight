package farmerdelight.core.registry;

import farmerdelight.crop.ModCrops;
import farmerdelight.processing.PreservingRecipe.Method;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

/** 将加工设备、餐饮物品和作物汇总到同一创造栏，沿用各自的注册顺序。 */
public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    /** 注册以风干架为图标的创造栏；在游戏请求条目时按设备、食物、收获物、种子和野生植株分组。 */
    public static void register() {
        Registry.register(Registries.ITEM_GROUP, ModIdentifier.of("main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.harvestkit.main"))
                .icon(() -> ModBlocks.DRYING_RACK.asItem().getDefaultStack())
                .entries((context, entries) -> {
                    for (Method method : Method.values()) entries.add(method.station());
                    entries.add(ModBlocks.TRELLIS);
                    ModBlocks.crates().forEach(entries::add);
                    ModBlocks.pies().forEach(entries::add);
                    ModItems.all().forEach(entries::add);
                    ModCrops.all().forEach(crop -> entries.add(crop.fruit()));
                    ModCrops.all().forEach(crop -> {
                        // 豆粒已作为收获物加入，种子区只列出独立的播种物。
                        if (crop.seeds() != crop.fruit()) entries.add(crop.seeds());
                    });
                    ModCrops.all().forEach(crop -> entries.add(crop.wild()));
                }).build());
    }
}
