package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import farmerdelight.crop.block.HarvestKitCropBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/**
 * 作物注册表：每种作物登记一块作物方块、一种种子和一种果实。
 * 目录清单写在 {@link CropCatalog#bootstrap()}，这里只负责真正写入游戏注册表。
 */
public final class ModCrops {

    // ========== 叶菜类 ==========
    public static final CropDefinition SPINACH = register("spinach", CropCategory.LEAFY); // 菠菜
    public static final CropDefinition LETTUCE = register("lettuce", CropCategory.LEAFY); // 生菜
    public static final CropDefinition LEAF_LETTUCE = register("leaf_lettuce", CropCategory.LEAFY); // 油麦菜
    public static final CropDefinition CHINESE_CABBAGE = register("chinese_cabbage", CropCategory.LEAFY); // 大白菜
    public static final CropDefinition KALE = register("kale", CropCategory.LEAFY); // 羽衣甘蓝
    public static final CropDefinition CELERY = register("celery", CropCategory.LEAFY); // 芹菜
    public static final CropDefinition CORIANDER = register("coriander", CropCategory.LEAFY); // 香菜
    public static final CropDefinition CHIVES = register("chives", CropCategory.LEAFY); // 韭菜
    public static final CropDefinition WATER_SPINACH = register("water_spinach", CropCategory.LEAFY); // 空心菜
    public static final CropDefinition GARLAND_CHRYSANTHEMUM = register("garland_chrysanthemum", CropCategory.LEAFY); // 茼蒿
    public static final CropDefinition ENDIVE = register("endive", CropCategory.LEAFY); // 苦苣
    public static final CropDefinition MUSTARD_GREEN = register("mustard_green", CropCategory.LEAFY); // 芥菜
    public static final CropDefinition AMARANTH = register("amaranth", CropCategory.LEAFY); // 苋菜
    public static final CropDefinition BASIL = register("basil", CropCategory.LEAFY); // 罗勒
    public static final CropDefinition MINT = register("mint", CropCategory.LEAFY); // 薄荷
    public static final CropDefinition PARSLEY = register("parsley", CropCategory.LEAFY); // 欧芹
    public static final CropDefinition FENNEL = register("fennel", CropCategory.LEAFY); // 茴香
    public static final CropDefinition PERILLA = register("perilla", CropCategory.LEAFY); // 紫苏

    // ========== 瓜果茄果类 ==========
    public static final CropDefinition TOMATO = register("tomato", CropCategory.FRUITING); // 番茄
    public static final CropDefinition CHERRY_TOMATO = register("cherry_tomato", CropCategory.FRUITING); // 圣女果
    public static final CropDefinition CUCUMBER = register("cucumber", CropCategory.FRUITING); // 黄瓜
    public static final CropDefinition ZUCCHINI = register("zucchini", CropCategory.FRUITING); // 西葫芦
    public static final CropDefinition WINTER_MELON = register("winter_melon", CropCategory.FRUITING); // 冬瓜
    public static final CropDefinition LUFFA = register("luffa", CropCategory.FRUITING); // 丝瓜
    public static final CropDefinition BITTER_MELON = register("bitter_melon", CropCategory.FRUITING); // 苦瓜
    public static final CropDefinition EGGPLANT = register("eggplant", CropCategory.FRUITING); // 茄子
    public static final CropDefinition BELL_PEPPER = register("bell_pepper", CropCategory.FRUITING); // 彩椒
    public static final CropDefinition CHILI_PEPPER = register("chili_pepper", CropCategory.FRUITING); // 辣椒

    // ========== 根茎块茎类 ==========
    public static final CropDefinition WHITE_RADISH = register("white_radish", CropCategory.ROOT); // 白萝卜
    public static final CropDefinition GREEN_RADISH = register("green_radish", CropCategory.ROOT); // 青萝卜
    public static final CropDefinition RED_RADISH = register("red_radish", CropCategory.ROOT); // 红萝卜
    public static final CropDefinition YAM = register("yam", CropCategory.ROOT); // 山药
    public static final CropDefinition LOTUS_ROOT = register("lotus_root", CropCategory.ROOT); // 莲藕
    public static final CropDefinition GINGER = register("ginger", CropCategory.ROOT); // 生姜
    public static final CropDefinition GARLIC = register("garlic", CropCategory.ROOT); // 大蒜
    public static final CropDefinition ONION = register("onion", CropCategory.ROOT); // 洋葱
    public static final CropDefinition LEEK = register("leek", CropCategory.ROOT); // 韭葱
    public static final CropDefinition TURNIP = register("turnip", CropCategory.ROOT); // 芜菁
    public static final CropDefinition CASSAVA = register("cassava", CropCategory.ROOT); // 木薯

    // ====================== 豆类 ==================
    public static final CropDefinition SOYBEAN = register("soybean", CropCategory.LEGUME); // 大豆
    public static final CropDefinition MUNG_BEAN = register("mung_bean", CropCategory.LEGUME); // 绿豆
    public static final CropDefinition RED_BEAN = register("red_bean", CropCategory.LEGUME); // 红豆
    public static final CropDefinition BROAD_BEAN = register("broad_bean", CropCategory.LEGUME); // 蚕豆
    public static final CropDefinition PEA = register("pea", CropCategory.LEGUME); // 豌豆
    public static final CropDefinition COWPEA = register("cowpea", CropCategory.LEGUME); // 豇豆
    public static final CropDefinition LENTIL = register("lentil", CropCategory.LEGUME); // 扁豆

    // 浆果水果类(灌木从)
    public static final CropDefinition BLUEBERRY = register("blueberry", CropCategory.BERRY); // 蓝莓
    public static final CropDefinition RASPBERRY = register("raspberry", CropCategory.BERRY); // 覆盆子
    public static final CropDefinition BLACKBERRY = register("blackberry", CropCategory.BERRY); // 黑莓
    public static final CropDefinition STRAWBERRY = register("strawberry", CropCategory.BERRY); // 草莓
    public static final CropDefinition GRAPE = register("grape", CropCategory.BERRY); // 葡萄
    public static final CropDefinition KIWI = register("kiwi", CropCategory.BERRY); // 猕猴桃

    

    private ModCrops() {
    }

    /**
     * 触发静态字段注册。作物方块、种子和果实都在类加载时写入注册表。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    /**
     * 注册一种作物的方块、种子和果实。
     *
     * @param path     作物路径，不能为 null
     * @param category 作物分类，不能为 null
     * @return 可供目录登记的作物定义
     */
    private static CropDefinition register(String path, CropCategory category) {
        Identifier id = ModIdentifier.of(path);
        Item[] seedsHolder = new Item[1];
        Block cropBlock = Registry.register(
                Registries.BLOCK,
                id,
                new HarvestKitCropBlock(cropSettings(category), () -> seedsHolder[0])
        );
        Item seeds = Registry.register(
                Registries.ITEM,
                ModIdentifier.of(path + "_seeds"),
                new AliasedBlockItem(cropBlock, new Item.Settings())
        );
        seedsHolder[0] = seeds;
        Item fruit = Registry.register(
                Registries.ITEM,
                id,
                new Item(new Item.Settings().food(foodOf(category)))
        );
        return new CropDefinition(id, category, () -> cropBlock, () -> seeds, () -> fruit);
    }

    /**
     * 作物方块属性：无碰撞、随机刻、瞬间破坏，手感对齐原版小麦。
     *
     * @param category 作物分类，用于选择地图颜色
     * @return 方块属性
     */
    private static AbstractBlock.Settings cropSettings(CropCategory category) {
        return AbstractBlock.Settings.create()
                .mapColor(mapColorOf(category))
                .noCollision()
                .ticksRandomly()
                .breakInstantly()
                .sounds(BlockSoundGroup.CROP)
                .pistonBehavior(PistonBehavior.DESTROY);
    }

    /**
     * @param category 作物分类
     * @return 对应的地图颜色
     */
    private static MapColor mapColorOf(CropCategory category) {
        return switch (category) {
            case FRUITING, BERRY -> MapColor.GREEN;
            case ROOT -> MapColor.DIRT_BROWN;
            default -> MapColor.DARK_GREEN;
        };
    }

    /**
     * 生食属性先按分类给默认值，后续再按作物细调。
     *
     * @param category 作物分类
     * @return 食物组件
     */
    private static FoodComponent foodOf(CropCategory category) {
        int nutrition = (category == CropCategory.FRUITING || category == CropCategory.BERRY) ? 3 : 2;
        return new FoodComponent.Builder()
                .nutrition(nutrition)
                .saturationModifier(0.3F)
                .build();
    }
}
