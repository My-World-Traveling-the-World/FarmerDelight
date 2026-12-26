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
import java.util.List;

import static farmerdelight.crop.WildHabitat.*;

/**
 * 作物注册表：豆类直接播种收获物，其他作物另有种子。
 * <p>
 * 耕地作物按原版规则生长；野生植株使用农夫乐事的移植和骨粉扩散逻辑。
 * 生食数值按分类给默认值，避免几十种作物各写一遍食物属性。
 */
public final class ModCrops {

    /** 已注册作物的不可变快照，首次调用 {@link #register()} 后填充 */
    private static List<CropDefinition> crops = List.of();

    private ModCrops() {
    }

    /**
     * 登记全部作物，并挂载草类掉落和野生植株生成规则。重复调用不会重复注册。
     *
     * @return 已注册的作物定义，顺序与登记顺序一致
     */
    public static List<CropDefinition> register() {
        // 重复调用只返回同一份快照，避免注册表被写第二次
        if (!crops.isEmpty()) {
            return crops;
        }

        List<CropDefinition> definitions = new ArrayList<>();
        // 叶菜与香草：生态条件随品种定义，与食用分类互不影响。
        registerGroup(definitions, CropCategory.LEAFY, MapColor.DARK_GREEN,
                spec("spinach", COOL_OPEN), spec("lettuce", COOL_OPEN), spec("leaf_lettuce", MILD_OPEN),
                spec("chinese_cabbage", COOL_OPEN), spec("kale", COOL_OPEN), spec("celery", MILD_FLEXIBLE),
                spec("coriander", COOL_OPEN), spec("chives", COOL_OPEN), spec("water_spinach", WARM_FLEXIBLE),
                spec("garland_chrysanthemum", COOL_OPEN), spec("endive", COOL_OPEN),
                spec("mustard_green", MILD_OPEN), spec("amaranth", WARM_DRY_OPEN), spec("basil", WARM_OPEN),
                spec("mint", MILD_FLEXIBLE), spec("parsley", COOL_OPEN), spec("fennel", MILD_DRY_OPEN),
                spec("perilla", MILD_WOODLAND));
        // 瓜果茄果：热带瓜果喜欢温暖空地，椒类有较强耐旱性。
        registerGroup(definitions, CropCategory.FRUITING, MapColor.GREEN,
                spec("cherry_tomato", WARM_OPEN), spec("cucumber", WARM_OPEN),
                spec("zucchini", WARM_OPEN), spec("winter_melon", TROPICAL_OPEN),
                spec("luffa", TROPICAL_OPEN), spec("bitter_melon", TROPICAL_OPEN),
                spec("eggplant", WARM_OPEN), spec("bell_pepper", WARM_DRY_OPEN),
                spec("chili_pepper", WARM_DRY_OPEN));
        // 根茎与香辛料：凉季根菜、温暖林下块茎和耐旱根茎分开适配。
        registerGroup(definitions, CropCategory.ROOT, MapColor.DIRT_BROWN,
                spec("white_radish", COOL_OPEN), spec("green_radish", COOL_OPEN), spec("red_radish", COOL_OPEN),
                spec("yam", WARM_WOODLAND), spec("lotus_root", MILD_FLEXIBLE), spec("ginger", TROPICAL_WOODLAND),
                spec("garlic", COOL_OPEN), spec("leek", COOL_OPEN), spec("turnip", COOL_OPEN),
                spec("cassava", WARM_DRY_OPEN));
        // 豆类：干豆生食或播种，适生环境由各品种决定。
        registerGroup(definitions, CropCategory.LEGUME, MapColor.DARK_GREEN,
                spec("soybean", MILD_OPEN), spec("mung_bean", WARM_DRY_OPEN), spec("red_bean", MILD_OPEN),
                spec("broad_bean", COOL_OPEN), spec("pea", COOL_OPEN), spec("cowpea", WARM_DRY_OPEN),
                spec("lentil", MILD_DRY_OPEN));
        // 浆果、林缘藤本和热带水果。
        registerGroup(definitions, CropCategory.BERRY, MapColor.GREEN,
                spec("blueberry", COOL_WOODLAND), spec("raspberry", COOL_WOODLAND),
                spec("blackberry", MILD_WOODLAND), spec("strawberry", COOL_OPEN),
                spec("grape", MILD_FLEXIBLE), spec("kiwi", MILD_WOODLAND),
                spec("pineapple", TROPICAL_OPEN), spec("avocado", TROPICAL_WOODLAND));
        registerGroup(definitions, CropCategory.FRUITING, MapColor.YELLOW, spec("corn", WARM_DRY_OPEN));
        registerGroup(definitions, CropCategory.LEAFY, MapColor.DARK_GREEN,
                spec("coffee", TROPICAL_WOODLAND), spec("tea", WARM_WOODLAND),
                spec("lemongrass", TROPICAL_OPEN), spec("cinnamon", TROPICAL_WOODLAND),
                spec("hibiscus", WARM_OPEN));
        registerGroup(definitions, CropCategory.ROOT, MapColor.DIRT_BROWN, spec("ube", TROPICAL_WOODLAND));
        registerGroup(definitions, CropCategory.LEGUME, MapColor.DARK_GREEN,
                spec("millet", WARM_DRY_OPEN), spec("peanut", WARM_DRY_OPEN));
        registerGroup(definitions, CropCategory.FIBER, MapColor.WHITE, spec("cotton", WARM_DRY_OPEN));

        crops = List.copyOf(definitions);
        SeedLoot.register(crops);
        WildCropPatchFeature.register();
        return crops;
    }

    /**
     * 获取供掉落、世界生成和创造栏共用的作物快照。
     *
     * @return 按登记顺序排列的不可变列表；未调用 {@link #register()} 时为空列表
     */
    public static List<CropDefinition> all() {
        return crops;
    }

    /**
     * 按同一分类批量登记一组作物。分类决定生食数值与播种方式，不影响生长速度。
     *
     * @param sink     收集作物定义的列表，不能为 null
     * @param category 作物分类，不能为 null
     * @param color    方块地图颜色，不能为 null
     * @param species  作物路径及自然生境，路径不能重复
     */
    private static void registerGroup(List<CropDefinition> sink, CropCategory category,
                                      MapColor color, CropSpec... species) {
        FoodComponent food = category.edible() ? new FoodComponent.Builder()
                .nutrition(category.nutrition())
                .saturationModifier(category.saturationModifier())
                .build() : null;

        // 同组作物共用食物属性，但每种都要独立绑定耕地作物、播种物和野生植株。
        for (CropSpec crop : species) {
            Identifier id = ModIdentifier.of(crop.path());
            Block block = Registry.register(Registries.BLOCK, id, createCrop(crop.path(), color));
            Item.Settings foodSettings = food == null ? new Item.Settings() : new Item.Settings().food(food);
            Identifier seedId = ModIdentifier.of(crop.path() + "_seeds");
            Item fruit;
            // 豆粒同时需要食物属性和方块放置能力，不能再用普通物品注册收获物。
            if (category == CropCategory.LEGUME) {
                fruit = Items.register(id, new AliasedBlockItem(block, foodSettings));
                // 旧存档里的独立种子按豆粒读取，不再注册第二个物品。
                Registries.ITEM.addAlias(seedId, id);
            } else {
                // 其他作物只让种子指向方块，避免食用收获物时误种。
                Items.register(seedId, new AliasedBlockItem(block, new Item.Settings()));
                fruit = Registry.register(Registries.ITEM, id, new Item(foodSettings));
            }
            // 野生植株沿用花类方块的可疑炖菜属性；饱和属于瞬时效果，时长参数按游戏刻计。
            Block wild = Registry.register(Registries.BLOCK, id.withPrefixedPath("wild_"),
                    new HarvestKitWildCropBlock(AbstractBlock.Settings.copy(Blocks.POPPY).mapColor(color)));
            Items.register(wild);
            sink.add(new CropDefinition(id, category, block, block.asItem(), fruit, wild, crop.habitat()));
        }
    }

    /** 株型与食物分类分开。山药按地下块茎整株收获，沿用单格根菜逻辑。 */
    private static Block createCrop(String path, MapColor color) {
        var settings = AbstractBlock.Settings.copy(Blocks.WHEAT).mapColor(color);
        return switch (path) {
            case "grape", "kiwi", "cucumber", "luffa", "bitter_melon", "cherry_tomato", "pea", "cowpea" ->
                    new TrellisCropBlock(settings);
            case "avocado", "coffee", "hibiscus", "cotton" -> new TallCropBlock(settings, true);
            case "corn", "millet", "cassava", "cinnamon" -> new TallCropBlock(settings, false);
            default -> new HarvestKitCropBlock(settings);
        };
    }

    private static CropSpec spec(String path, WildHabitat habitat) {
        return new CropSpec(path, habitat);
    }

    /** 批量注册前配对的作物路径与野生环境。 */
    private record CropSpec(String path, WildHabitat habitat) {
    }
}
