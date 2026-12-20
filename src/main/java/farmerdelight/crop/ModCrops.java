package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class ModCrops {
    private static List<CropDefinition> crops = List.of();

    private ModCrops() {
    }

    public static Collection<CropDefinition> register() {
        if (!crops.isEmpty()) {
            return crops;
        }

        List<CropDefinition> definitions = new ArrayList<>();
        // 叶菜及香草
        registerGroup(definitions, MapColor.DARK_GREEN, 2,
                "spinach", "lettuce", "leaf_lettuce", "chinese_cabbage", "kale", "celery", "coriander", "chives",
                "water_spinach", "garland_chrysanthemum", "endive", "mustard_green", "amaranth",
                "basil", "mint", "parsley", "fennel", "perilla");
        // 瓜果茄果
        registerGroup(definitions, MapColor.GREEN, 3,
                "cherry_tomato", "cucumber", "zucchini", "winter_melon", "luffa", "bitter_melon",
                "eggplant", "bell_pepper", "chili_pepper");
        // 根茎及香辛料
        registerGroup(definitions, MapColor.DIRT_BROWN, 2,
                "white_radish", "green_radish", "red_radish", "yam", "lotus_root", "ginger", "garlic",
                "leek", "turnip", "cassava");
        // 豆类
        registerGroup(definitions, MapColor.DARK_GREEN, 2,
                "soybean", "mung_bean", "red_bean", "broad_bean", "pea", "cowpea", "lentil");
        // 浆果及水果
        registerGroup(definitions, MapColor.GREEN, 3,
                "blueberry", "raspberry", "blackberry", "strawberry", "grape", "kiwi");

        crops = List.copyOf(definitions);
        SeedLoot.register(crops);
        return crops;
    }

    public static Collection<CropDefinition> all() {
        return crops;
    }

    private static void registerGroup(List<CropDefinition> definitions, MapColor color, int nutrition, String... paths) {
        FoodComponent food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(0.3F).build();
        for (String path : paths) {
            Identifier id = ModIdentifier.of(path);
            Block block = Registry.register(Registries.BLOCK, id,
                    new HarvestKitCropBlock(AbstractBlock.Settings.copy(Blocks.WHEAT).mapColor(color)));
            Item seeds = Items.register(ModIdentifier.of(path + "_seeds"), new AliasedBlockItem(block, new Item.Settings()));
            Item fruit = Items.register(id, new Item(new Item.Settings().food(food)));
            definitions.add(new CropDefinition(id, block, seeds, fruit));
        }
    }
}
