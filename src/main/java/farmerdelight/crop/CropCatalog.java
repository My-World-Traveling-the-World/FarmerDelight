package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 作物目录：以 {@link CropDefinition} 为单一数据源，供注册、掉落与数据生成读取。
 */
public final class CropCatalog {

    private static final Map<Identifier, CropDefinition> DEFINITIONS = new LinkedHashMap<>();

    private CropCatalog() {
    }

    /**
     * 初始化作物目录，并按分类批量登记。
     * 必须在游戏注册表仍开放时调用，以便 {@link ModCrops} 写入方块和物品。
     */
    public static void bootstrap() {
        DEFINITIONS.clear();
        ModCrops.register();

        // ========== 叶菜类 ==========
        register("spinach", ModCrops.SPINACH);            // 菠菜
        register("lettuce", ModCrops.LETTUCE);            // 生菜
        register("leaf_lettuce", ModCrops.LEAF_LETTUCE);  // 油麦菜
        register("chinese_cabbage", ModCrops.CHINESE_CABBAGE); // 大白菜
        register("kale", ModCrops.KALE);                  // 羽衣甘蓝
        register("celery", ModCrops.CELERY);              // 芹菜
        register("coriander", ModCrops.CORIANDER);        // 香菜
        register("chives", ModCrops.CHIVES);              // 韭菜
        register("water_spinach", ModCrops.WATER_SPINACH);// 空心菜
        register("garland_chrysanthemum", ModCrops.GARLAND_CHRYSANTHEMUM); // 茼蒿
        register("endive", ModCrops.ENDIVE);              // 苦苣
        register("mustard_green", ModCrops.MUSTARD_GREEN);// 芥菜
        register("amaranth", ModCrops.AMARANTH);          // 苋菜
        register("basil", ModCrops.BASIL);                // 罗勒
        register("mint", ModCrops.MINT);                  // 薄荷
        register("parsley", ModCrops.PARSLEY);            // 欧芹
        register("fennel", ModCrops.FENNEL);              // 茴香
        register("perilla", ModCrops.PERILLA);            // 紫苏

        // ========== 瓜果茄果类 ==========
        register("tomato", ModCrops.TOMATO);              // 番茄
        register("cherry_tomato", ModCrops.CHERRY_TOMATO);// 圣女果
        register("cucumber", ModCrops.CUCUMBER);          // 黄瓜
        register("zucchini", ModCrops.ZUCCHINI);          // 西葫芦
        register("winter_melon", ModCrops.WINTER_MELON);  // 冬瓜
        register("luffa", ModCrops.LUFFA);                // 丝瓜
        register("bitter_melon", ModCrops.BITTER_MELON);  // 苦瓜
        register("eggplant", ModCrops.EGGPLANT);          // 茄子
        register("bell_pepper", ModCrops.BELL_PEPPER);    // 彩椒
        register("chili_pepper", ModCrops.CHILI_PEPPER);  // 辣椒

        // ========== 根茎块茎类 ==========
        register("white_radish", ModCrops.WHITE_RADISH);  // 白萝卜
        register("green_radish", ModCrops.GREEN_RADISH);  // 青萝卜
        register("red_radish", ModCrops.RED_RADISH);      // 红萝卜
        register("yam", ModCrops.YAM);                    // 山药
        register("lotus_root", ModCrops.LOTUS_ROOT);      // 莲藕
        register("ginger", ModCrops.GINGER);              // 生姜
        register("garlic", ModCrops.GARLIC);              // 大蒜
        register("onion", ModCrops.ONION);                // 洋葱
        register("leek", ModCrops.LEEK);                  // 韭葱
        register("turnip", ModCrops.TURNIP);              // 芜菁
        register("cassava", ModCrops.CASSAVA);            // 木薯

        // ========== 豆类 ==========
        register("soybean", ModCrops.SOYBEAN);            // 大豆
        register("mung_bean", ModCrops.MUNG_BEAN);        // 绿豆
        register("red_bean", ModCrops.RED_BEAN);          // 红豆
        register("broad_bean", ModCrops.BROAD_BEAN);      // 蚕豆
        register("pea", ModCrops.PEA);                    // 豌豆
        register("cowpea", ModCrops.COWPEA);              // 豇豆
        register("lentil", ModCrops.LENTIL);              // 扁豆

        // ========== 浆果水果类 ==========
        register("blueberry", ModCrops.BLUEBERRY);        // 蓝莓
        register("raspberry", ModCrops.RASPBERRY);        // 覆盆子
        register("blackberry", ModCrops.BLACKBERRY);      // 黑莓
        register("strawberry", ModCrops.STRAWBERRY);      // 草莓
        register("grape", ModCrops.GRAPE);                // 葡萄
        register("kiwi", ModCrops.KIWI);                  // 猕猴桃
    }

    /**
     * 按路径登记一种作物。路径必须与定义 ID 的 path 一致。
     *
     * @param path       作物路径，不能为 null
     * @param definition 作物定义，不能为 null
     */
    public static void register(String path, CropDefinition definition) {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(definition, "definition");
        Identifier expected = ModIdentifier.of(path);
        if (!expected.equals(definition.id())) {
            throw new IllegalArgumentException("作物路径与定义 ID 不一致: " + path + " / " + definition.id());
        }
        register(definition);
    }

    /**
     * 登记一种作物。重复 ID 会覆盖旧定义。
     *
     * @param definition 作物定义，不能为 null
     */
    public static void register(CropDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        DEFINITIONS.put(definition.id(), definition);
    }

    /**
     * 按 ID 查找作物定义。
     *
     * @param id 作物 ID，不能为 null
     * @return 对应定义；不存在时为空
     */
    public static Optional<CropDefinition> find(Identifier id) {
        return Optional.ofNullable(DEFINITIONS.get(id));
    }

    /**
     * 按作物方块反查定义。
     *
     * @param block 作物方块，不能为 null
     * @return 对应定义；未登记时为空
     */
    public static Optional<CropDefinition> findByBlock(Block block) {
        for (CropDefinition definition : DEFINITIONS.values()) {
            if (definition.cropBlock().get() == block) {
                return Optional.of(definition);
            }
        }
        return Optional.empty();
    }

    /**
     * @return 当前已登记的全部作物定义
     */
    public static Collection<CropDefinition> all() {
        return DEFINITIONS.values();
    }
}
