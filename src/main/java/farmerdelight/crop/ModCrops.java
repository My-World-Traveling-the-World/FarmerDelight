package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import vectorwing.farmersdelight.common.block.WildCropBlock;

import java.util.ArrayList;
import java.util.List;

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
        // 叶菜与香草：生吃收益低，主要作为小炒、汤与沙拉的底料
        registerGroup(definitions, CropCategory.LEAFY, MapColor.DARK_GREEN,
                "spinach", "lettuce", "leaf_lettuce", "chinese_cabbage", "kale", "celery",
                "coriander", "chives", "water_spinach", "garland_chrysanthemum", "endive",
                "mustard_green", "amaranth", "basil", "mint", "parsley", "fennel", "perilla");
        // 瓜果茄果：蒸煮烤炒全能，生吃也说得过去
        registerGroup(definitions, CropCategory.FRUITING, MapColor.GREEN,
                "cherry_tomato", "cucumber", "zucchini", "winter_melon", "luffa", "bitter_melon",
                "eggplant", "bell_pepper", "chili_pepper");
        // 根茎与香辛料：适合烤与炖，大蒜、生姜同时充当调料
        registerGroup(definitions, CropCategory.ROOT, MapColor.DIRT_BROWN,
                "white_radish", "green_radish", "red_radish", "yam", "lotus_root", "ginger",
                "garlic", "leek", "turnip", "cassava");
        // 豆类：以干货形态进入豆豉、粥、糖水与炒饭
        registerGroup(definitions, CropCategory.LEGUME, MapColor.DARK_GREEN,
                "soybean", "mung_bean", "red_bean", "broad_bean", "pea", "cowpea", "lentil");
        // 浆果与水果：直接吃最划算，也负责果干、果酱与果汁
        registerGroup(definitions, CropCategory.BERRY, MapColor.GREEN,
                "blueberry", "raspberry", "blackberry", "strawberry", "grape", "kiwi",
                "pineapple", "avocado");
        // 谷物、饮用作物与香辛料：补齐玉米、咖啡、茶、粟、紫薯、香茅、肉桂和朱槿
        registerGroup(definitions, CropCategory.FRUITING, MapColor.YELLOW,
                "corn");
        registerGroup(definitions, CropCategory.LEAFY, MapColor.DARK_GREEN,
                "coffee", "tea", "lemongrass", "cinnamon", "hibiscus");
        registerGroup(definitions, CropCategory.ROOT, MapColor.DIRT_BROWN,
                "ube");
        registerGroup(definitions, CropCategory.LEGUME, MapColor.DARK_GREEN,
                "millet", "peanut");
        registerGroup(definitions, CropCategory.FIBER, MapColor.WHITE,
                "cotton");

        crops = List.copyOf(definitions);
        SeedLoot.register(crops);
        WildCropPatchFeature.register(crops);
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
     * @param paths    作物资源路径，不能为 null，且不能重复
     */
    private static void registerGroup(List<CropDefinition> sink, CropCategory category,
                                      MapColor color, String... paths) {
        FoodComponent food = category.edible() ? new FoodComponent.Builder()
                .nutrition(category.nutrition())
                .saturationModifier(category.saturationModifier())
                .build() : null;

        // 同组作物共用食物属性，但每种都要独立绑定耕地作物、播种物和野生植株。
        for (String path : paths) {
            Identifier id = ModIdentifier.of(path);
            Block block = Registry.register(Registries.BLOCK, id, new HarvestKitCropBlock(
                    AbstractBlock.Settings.copy(Blocks.WHEAT).mapColor(color)));
            Item.Settings foodSettings = food == null ? new Item.Settings() : new Item.Settings().food(food);
            Identifier seedId = ModIdentifier.of(path + "_seeds");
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
                    new WildCropBlock(StatusEffects.SATURATION, 1, AbstractBlock.Settings.copy(Blocks.POPPY).mapColor(color)));
            Items.register(wild);
            sink.add(new CropDefinition(id, category, block, block.asItem(), fruit, wild));
        }
    }
}
