package farmerdelight.core.registry;

import farmerdelight.food.CheeseWheelBlock;
import farmerdelight.food.DishBlock;
import farmerdelight.food.DishItem;
import farmerdelight.food.PlaceableDrinkItem;
import farmerdelight.pouch.SeedPouchItem;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.BlockSoundGroup;
import vectorwing.farmersdelight.common.item.DrinkableItem;
import vectorwing.farmersdelight.common.item.KnifeItem;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.ArrayList;
import java.util.List;

/** 注册食材、餐食和饮品，统一处理饱和度、食用效果和容器返还。作物由独立的作物注册表管理。 */
public final class ModItems {
    /** 按登记顺序收集物品，供创造栏按同一顺序展示。 */
    private static final List<Item> ITEMS = new ArrayList<>();

    /** 所有油料共用同一份食用油，不区分来源。 */
    public static final Item COOKING_OIL = new Item(new Item.Settings());

    private ModItems() {}

    /**
     * 获取当前已注册的食材和餐饮物品。
     *
     * @return 按登记顺序排列的只读快照，不含作物和设备
     */
    public static List<Item> all() {
        return List.copyOf(ITEMS);
    }

    /** 在公共初始化时调用一次，登记各类食物和不可直接食用的中间原料。 */
    public static void register() {
        SeedPouchItem.register();
        add("seed_pouch", new SeedPouchItem());
        bowl("lotus_pork_soup", 10, ModEffects.COMFORT, 13, 7, 13);
        bowl("sauerkraut_fish", 10, ModEffects.COMFORT, 13, 7, 13);
        bowl("spicy_bean_rice", 11, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("basil_pasta", 10, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("garden_congee", 7, ModEffects.COMFORT, 13, 6, 13);
        bowl("chili_chicken", 12, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("red_bean_soup", 6, ModEffects.COMFORT, 13, 6, 13);
        bowl("winter_melon_soup", 8, ModEffects.COMFORT, 13, 7, 13);
        bowl("root_stew", 9, ModEffects.COMFORT, 13, 7, 13);
        bowl("herb_noodles", 9, ModEffects.NOURISHMENT, 13, 9, 13);
        bowl("cucumber_salad", 6, null, 13, 8, 13);
        bowl("berry_yogurt", 6, null, 13, 8, 13);
        drink("juice", 4, null);
        drink("ginger_tea", 3, ModEffects.COMFORT);

        snack("cucumber_slices", 1);
        snack("lotus_slices", 1);
        snack("eggplant_slices", 1);
        snack("chopped_chili", 1);
        snack("dried_tomato", 4);
        snack("raisins", 4);
        snack("dried_berries", 4);
        snack("dried_chili", 2);
        snack("pickled_cucumber", 4);
        snack("sauerkraut", 4);
        snack("fermented_beans", 4);
        snack("chili_paste", 2);
        snack("grilled_eggplant", 3);
        snack("lotus_chips", 3);
        snack("roasted_yam", 5);
        ingredient("raw_vegetable_skewer");
        platedSnack("vegetable_skewer", 7, 6, 6, 15);
        platedSnack("raisin_bread", 7, 13, 8, 9);
        snack("berry_cookie", 3);
        platedSnack("pickle_sandwich", 9, 14, 8, 14);

        // 调味料
        ingredient("brine");
        ingredient("sea_salt");
        ingredient("soy_sauce");
        ingredient("rice_vinegar");
        ingredient("five_spice");
        ingredient("mustard");
        ingredient("chili_oil");
        snack("herb_butter", 2);
        ingredient("honey_glaze");

        // 乳制品与蛋类
        snack("cream", 2);
        snack("butter", 3);
        var wheel = Registry.register(Registries.BLOCK, ModIdentifier.of("cheese_wheel"),
                new CheeseWheelBlock(AbstractBlock.Settings.create().nonOpaque().breakInstantly()
                        .sounds(BlockSoundGroup.WOOL).pistonBehavior(PistonBehavior.DESTROY)));
        add("cheese_wheel", new BlockItem(wheel, new Item.Settings()));
        snack("cheese", 4);
        snack("vintage_cheese", 6);
        add("grape_cheese_skewer", new Item(new Item.Settings().food(food(7, 0.6F, ModEffects.COMFORT).build())));
        snack("smoked_cheese", 5);
        snack("cheese_slices", 1);
        snack("steamed_egg", 4);
        snack("spiced_egg", 6);
        snack("salted_egg", 5);
        ingredient("brined_egg");
        snack("egg_mayo", 3);

        // 肉类、熏制与串烤
        ingredient("raw_sausage");
        snack("smoked_sausage", 8);
        snack("smoked_salmon", 7);
        snack("smoked_chicken", 7);
        ingredient("cured_beef");
        snack("beef_jerky", 5);
        ingredient("raw_char_siu");
        snack("char_siu", 9);
        ingredient("raw_lamb_skewer");
        platedSnack("lamb_skewer", 8, 6, 6, 15);
        ingredient("raw_stuffed_pepper");
        platedSnack("stuffed_pepper", 8, 11, 11, 11);

        // 蒸点
        ingredient("raw_pork_bun");
        platedSnack("pork_bun", 6, 12, 9, 12);
        ingredient("raw_custard_bun");
        platedSnack("custard_bun", 5, 12, 9, 13);
        ingredient("raw_chive_dumpling");
        platedSnack("chive_dumpling", 5, 13, 7, 7);
        ingredient("raw_rice_parcel");
        platedSnack("rice_parcel", 10, 11, 8, 10);

        // 蒸碗与冰品
        ingredient("egg_mix");
        bowl("egg_custard", 7, ModEffects.COMFORT, 13, 6, 13);
        ingredient("milk_mix");
        bowl("ginger_pudding", 7, ModEffects.COMFORT, 13, 6, 13);
        for (String flavor : List.of("berry", "mint", "grape", "watermelon", "matcha_red_bean",
                "chocolate", "coffee_cookie", "salted_honey", "ube", "chorus", "sweet_corn")) {
            ingredient(flavor + "_mix");
            bowl(flavor + "_ice_cream", 6, StatusEffects.FIRE_RESISTANCE, 13, 14, 13);
        }
        ingredient("glow_mix");
        bowl("glow_sorbet", 5, StatusEffects.NIGHT_VISION, 10, 15, 10);
        ingredient("red_bean_mix");
        snack("red_bean_pop", 5);

        // 便携餐食
        platedSnack("egg_roll", 8, 13, 7, 7);
        platedSnack("egg_toast", 8, 13, 6, 13);
        platedSnack("salmon_bagel", 10, 13, 10, 13);
        platedSnack("mustard_hotdog", 10, 15, 7, 8);
        platedSnack("chicken_wrap", 10, 8, 6, 14);
        platedSnack("cheese_melt", 9, 14, 7, 14);
        platedSnack("jerky_rice_ball", 8, 12, 10, 8);

        // 厨锅主菜
        bowl("spicy_rabbit", 11, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("braised_beef", 12, ModEffects.NOURISHMENT, 13, 10, 13);
        bowl("sweet_sour_pork", 11, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("lamb_stew", 11, ModEffects.COMFORT, 13, 7, 13);
        bowl("butter_chicken", 11, ModEffects.NOURISHMENT, 13, 7, 13);
        bowl("salmon_chowder", 10, ModEffects.COMFORT, 13, 7, 13);
        bowl("sausage_pasta", 12, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("claypot_rice", 13, ModEffects.NOURISHMENT, 13, 7, 13);
        bowl("tomato_eggs", 8, ModEffects.COMFORT, 14, 5, 14);
        bowl("salted_yolk_yam", 9, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("garlic_water_spinach", 7, ModEffects.COMFORT, 14, 5, 14);
        bowl("bitter_melon_eggs", 8, ModEffects.COMFORT, 14, 5, 14);
        bowl("luffa_egg_soup", 8, ModEffects.COMFORT, 13, 7, 13);
        bowl("celery_beef", 10, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("garlic_leaf_lettuce", 7, ModEffects.COMFORT, 14, 5, 14);
        bowl("amaranth_soup", 8, ModEffects.COMFORT, 13, 7, 13);
        bowl("cowpea_stir_fry", 8, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("broad_bean_stir_fry", 7, ModEffects.COMFORT, 14, 5, 14);
        bowl("mung_bean_soup", 7, ModEffects.COMFORT, 13, 6, 13);
        bowl("creamed_peas", 7, ModEffects.COMFORT, 13, 6, 13);
        bowl("cassava_fries", 8, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("radish_salad", 6, null, 13, 8, 13);
        bowl("garland_pork_soup", 9, ModEffects.COMFORT, 13, 7, 13);
        bowl("braised_turnip", 8, ModEffects.COMFORT, 14, 5, 14);
        bowl("lentil_stew", 10, ModEffects.NOURISHMENT, 13, 7, 13);
        bowl("garlic_eggplant", 8, ModEffects.COMFORT, 14, 5, 14);
        bowl("garden_salad", 6, null, 13, 9, 13);
        platedSnack("blueberry_pancakes", 7, 12, 8, 12);
        bowl("raspberry_yogurt", 6, null, 13, 8, 13);
        bowl("blackberry_parfait", 8, null, 10, 15, 10);
        bowl("egg_noodles", 11, ModEffects.NOURISHMENT, 13, 8, 13);
        bowl("mushroom_risotto", 10, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("cheese_fondue", 10, ModEffects.COMFORT, 16, 10, 13);
        bowl("cod_meuniere", 10, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("pepper_steak", 11, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("honey_wings", 10, ModEffects.NOURISHMENT, 14, 5, 14);

        // 豆腐先作为可继续下锅的基础食材登记，家常菜沿用统一的食用与返碗规则。
        snack("tofu", 3);
        for (var meal : HomeCookingMenu.all()) {
            bowl(meal.id(), meal.nutrition(), meal.effect(), meal.width(), meal.height(), meal.depth());
        }

        // 饮品
        drink("golden_milk", 4, ModEffects.COMFORT);
        drink("eggnog", 5, ModEffects.COMFORT);
        drink("berry_shake", 5, null);
        drink("mint_milk", 4, null);

        // 三维与海洋：刀猎额外掉落，再切配、烤制或下锅
        ingredient("raw_tentacles");
        snack("cooked_tentacles", 5);
        ingredient("raw_guardian_tail");
        snack("cooked_guardian_tail", 6);
        ingredient("raw_elder_slice");
        snack("cooked_elder_slice", 3);
        snack("fugu_slice", 1);
        ingredient("hoglin_loin");
        snack("cooked_hoglin", 8);
        ingredient("strider_meat");
        snack("cooked_strider", 6);
        ingredient("ghasta");
        ingredient("raw_endermite");
        snack("cooked_endermite", 4);
        ingredient("raw_shulker");
        snack("cooked_shulker", 5);
        ingredient("raw_dragon_meat");
        snack("cooked_dragon_meat", 8);
        ingredient("rose_hips");
        ingredient("grape_must");
        ingredient("rose_grape_must");
        ingredient("ice_grape_must");
        ingredient("berry_grape_must");
        ingredient("sake_mash");
        ingredient("millet_wine_mash");
        ingredient("chicha_mash");
        ingredient("cane_rum_mash");
        ingredient("hard_cider_mash");
        ingredient("bramble_wine_mash");
        ingredient("strawberry_wine_mash");
        ingredient("kiwi_wine_mash");
        ingredient("pumpkin_ale_mash");
        ingredient("cocoa_stout_mash");
        ingredient("witbier_mash");
        ingredient("kvass_mash");
        ingredient("coffee_liqueur_infusion");
        ingredient("herbal_vermouth_infusion");
        ingredient("glow_mead_infusion");
        ingredient("blaze_ale_infusion");
        ingredient("tide_wine_infusion");
        ingredient("void_wine_infusion");
        ingredient("dried_chorus");
        ingredient("chorus_sauce");
        ingredient("black_tea_leaves");
        ingredient("roasted_coffee");
        ingredient("ground_coffee");
        snack("coffee_biscotti", 4);
        platedSnack("tiramisu", 8, 12, 8, 10);
        add("cooking_oil", COOKING_OIL);
        ingredient("bread_slice");
        snack("toast", 5);
        snack("tortilla", 4);
        platedSnack("pancake", 5, 12, 4, 12);
        platedSnack("honey_pancake", 6, 12, 7, 13);
        platedSnack("chocolate_pancake", 6, 12, 7, 13);
        snack("gingerbread", 4);
        platedSnack("cinnamon_roll", 6, 12, 5, 12);
        snack("ube_cookie", 3);
        snack("peanut_butter", 3);
        snack("luncheon_meat", 6);
        platedSnack("chicken_nuggets", 6, 12, 5, 10);
        platedSnack("french_fries", 5, 10, 13, 7);
        platedSnack("fried_chicken", 8, 16, 7, 9);
        platedSnack("onion_rings", 5, 14, 5, 14);
        platedSnack("fried_fish", 7, 14, 5, 7);
        platedSnack("eggplant_tempura", 4, 16, 5, 7);
        platedSnack("spring_roll", 6, 14, 5, 10);
        snack("candy_cane", 2);
        snack("marshmallow", 2);
        // 基础巧克力共用甜品配方，保留原巧克力棒的物品 ID 以兼容已有存档。
        ingredient("cocoa_powder");
        snack("chocolate_bar", 4);
        snack("dark_chocolate", 4);
        snack("white_chocolate", 4);
        // 风味巧克力和裹巧克力的小食可以随身携带。
        for (String sweet : List.of("peanut_chocolate", "strawberry_chocolate", "mint_chocolate",
                "coffee_chocolate", "honey_chocolate", "starlight_chocolate", "ender_chocolate",
                "chocolate_strawberry", "chocolate_apple", "chocolate_marshmallow")) {
            snack(sweet, 5);
        }
        drink("chocolate_milk", 4, null);
        platedSnack("brownie", 7, 14, 5, 14);
        bowl("chocolate_mousse", 6, null, 13, 9, 13);
        snack("pineapple_pie_slice", 3);
        snack("chorus_pie_slice", 3);

        bowl("squid_rings", 6, null, 14, 5, 14);
        bowl("guardian_soup", 12, ModEffects.COMFORT, 13, 8, 13);
        bowl("elder_roll", 8, null, 14, 6, 14);
        bowl("fugu_roll", 7, null, 14, 6, 14);
        bowl("hoglin_stew", 11, ModEffects.NOURISHMENT, 13, 8, 13);
        bowl("strider_soup", 9, ModEffects.COMFORT, 13, 7, 13);
        bowl("ghasta_noodles", 10, ModEffects.NOURISHMENT, 13, 8, 13);
        bowl("shulker_soup", 9, ModEffects.COMFORT, 13, 8, 13);
        bowl("dragon_steak", 12, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("pineapple_fried_rice", 10, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("pineapple_ice_cream", 6, StatusEffects.FIRE_RESISTANCE, 13, 13, 13);
        bowl("elote", 7, null, 13, 10, 13);
        bowl("creamed_corn", 7, ModEffects.COMFORT, 13, 6, 13);
        bowl("corn_chowder", 9, ModEffects.COMFORT, 13, 7, 13);
        bowl("taco", 10, ModEffects.NOURISHMENT, 13, 9, 8);
        bowl("avocado_toast", 6, null, 14, 6, 14);
        bowl("guacamole", 5, null, 13, 8, 13);
        bowl("millet_porridge", 8, ModEffects.COMFORT, 13, 6, 13);
        bowl("millet_cake", 7, null, 14, 5, 14);
        bowl("halo_halo", 8, null, 10, 15, 10);
        bowl("seagrass_salad", 3, null, 13, 8, 13);
        bowl("honey_kelp", 4, null, 13, 8, 13);
        bowl("braised_sea_pickle", 8, ModEffects.COMFORT, 14, 6, 14);
        bowl("nether_salad", 5, null, 13, 10, 13);
        bowl("lemongrass_chicken", 11, ModEffects.NOURISHMENT, 14, 6, 14);
        bowl("satay", 10, ModEffects.NOURISHMENT, 14, 4, 14);
        bowl("katsu_curry", 12, ModEffects.NOURISHMENT, 14, 4, 14);
        bowl("pesto_pasta", 10, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("sushi", 8, null, 14, 6, 14);
        bowl("rice_pudding", 6, ModEffects.COMFORT, 13, 7, 13);
        bowl("clam_chowder", 10, ModEffects.COMFORT, 13, 7, 13);
        bowl("fish_and_chips", 10, ModEffects.NOURISHMENT, 14, 5, 14);
        bowl("yorkshire_pudding", 6, null, 14, 7, 14);
        bowl("fried_dumpling", 7, null, 14, 5, 14);
        bowl("sundae", 6, null, 10, 15, 10);
        bowl("luncheon_sandwich", 9, null, 14, 8, 14);
        bowl("chocolate_fudge", 5, null, 14, 4, 14);

        drink("pineapple_juice", 4, null);
        drink("pineapple_milkshake", 5, null);
        drink("green_tea", 1, StatusEffects.HASTE);
        drink("black_tea", 1, StatusEffects.SPEED);
        drink("dandelion_tea", 1, ModEffects.COMFORT);
        drink("hibiscus_tea", 2, null);
        drink("rose_hip_tea", 2, StatusEffects.REGENERATION);
        cup("coffee_cup", 1, StatusEffects.HASTE);
        cup("latte", 3, StatusEffects.SPEED);
        cup("espresso", 1, StatusEffects.HASTE);
        cup("americano", 1, StatusEffects.SPEED);
        cup("pour_over", 1, StatusEffects.HASTE);
        glass("freddo_espresso", 1, StatusEffects.FIRE_RESISTANCE);
        glass("shakerato", 2, StatusEffects.SPEED);
        cup("cafe_de_olla", 2, ModEffects.COMFORT);
        cup("macchiato", 2, StatusEffects.HASTE);
        cup("cappuccino", 4, ModEffects.COMFORT);
        cup("mocha", 4, StatusEffects.HASTE);
        glass("dirty_coffee", 3, StatusEffects.FIRE_RESISTANCE);
        cup("egg_coffee", 5, ModEffects.COMFORT);
        glass("salt_coffee", 3, StatusEffects.HASTE);
        glass("avocado_coffee", 5, StatusEffects.SPEED);
        cup("mint_mocha", 4, StatusEffects.FIRE_RESISTANCE);
        cup("honey_latte", 4, ModEffects.COMFORT);
        cup("cinnamon_latte", 4, StatusEffects.SPEED);
        // 澳白和土耳其咖啡使用双份咖啡粉，其他特调使用一份。
        cup("turkish_coffee", 2, StatusEffects.HASTE);
        cup("flat_white", 3, StatusEffects.SPEED);
        cup("pumpkin_spice_latte", 5, ModEffects.COMFORT);
        cup("affogato", 5, StatusEffects.FIRE_RESISTANCE);
        glass("glow_berry_iced_coffee", 3, StatusEffects.NIGHT_VISION);
        cup("ender_mocha", 4, StatusEffects.SLOW_FALLING);
        drink("ube_milk_tea", 4, null);
        drink("chorus_tea", 2, StatusEffects.SLOW_FALLING);
        drink("chorus_milk_tea", 4, ModEffects.COMFORT);
        bottle("grape_wine", 3, null);
        bottle("rose_grape_wine", 3, null);
        bottle("ice_grape_wine", 3, null);
        bottle("berry_grape_wine", 3, null);
        bottle("mead", 3, null);
        bottle("beer", 3, StatusEffects.NAUSEA);

        // 工作台制醪后整批酿造。
        brew("sake", ModEffects.COMFORT, 60);
        brew("millet_wine", StatusEffects.HASTE, 45);
        brew("chicha", StatusEffects.JUMP_BOOST, 60);
        brew("cane_rum", StatusEffects.SPEED, 50);
        brew("hard_cider", StatusEffects.SPEED, 45);
        brew("bramble_wine", StatusEffects.NIGHT_VISION, 60);
        brew("strawberry_wine", StatusEffects.JUMP_BOOST, 45);
        brew("kiwi_wine", StatusEffects.LUCK, 90);
        brew("pumpkin_ale", ModEffects.COMFORT, 75);
        brew("cocoa_stout", StatusEffects.HASTE, 60);
        brew("witbier", StatusEffects.SPEED, 45);
        brew("kvass", ModEffects.COMFORT, 40);
        // 从现有果汁和茶饮起酿。
        brew("tepache", StatusEffects.SPEED, 60);
        brew("kombucha", ModEffects.COMFORT, 60);
        brew("ginger_beer", StatusEffects.HASTE, 60);
        brew("hibiscus_wine", StatusEffects.REGENERATION, 8);
        brew("rosehip_wine", StatusEffects.ABSORPTION, 45);
        brew("orchard_wine", StatusEffects.LUCK, 120);
        // 成酒回桶陈酿，每瓶只出一瓶。
        brew("barley_wine", StatusEffects.STRENGTH, 25);
        brew("reserve_wine", ModEffects.NOURISHMENT, 60);
        brew("koshu", StatusEffects.RESISTANCE, 40);
        brew("dark_rum", StatusEffects.WATER_BREATHING, 90);
        brew("sack_mead", StatusEffects.ABSORPTION, 90);
        brew("apple_brandy", StatusEffects.SPEED, 100);
        // 基酒与辅料合成浸料后再酿。
        brew("coffee_liqueur", StatusEffects.HASTE, 150);
        brew("herbal_vermouth", StatusEffects.LUCK, 180);
        brew("glow_mead", StatusEffects.NIGHT_VISION, 180);
        brew("blaze_ale", StatusEffects.FIRE_RESISTANCE, 120);
        brew("tide_wine", StatusEffects.DOLPHINS_GRACE, 90);
        brew("void_wine", StatusEffects.SLOW_FALLING, 120);

        knife("wooden_knife", ToolMaterials.WOOD);
        knife("stone_knife", ToolMaterials.STONE);
        knife("copper_knife", CopperToolMaterial.INSTANCE);
    }

    /**
     * 注册一把沿用农夫乐事刀具属性的刀，攻击距离和切配能力与前置铁刀一致。
     *
     * @param id 未占用的物品路径，不能为 null
     * @param material 决定耐久、伤害和修复材料的工具材质，不能为 null
     */
    private static void knife(String id, net.minecraft.item.ToolMaterial material) {
        add(id, new KnifeItem(material, vectorwing.farmersdelight.common.registry.ModItems.knifeItem(material)));
    }

    private static void ingredient(String id) {
        add(id, new Item(new Item.Settings()));
    }

    /**
     * 注册不需要容器的小食，统一使用 0.5 的饱和度系数。
     *
     * @param id 未占用的物品路径，不能为 null
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     */
    private static void snack(String id, int nutrition) {
        add(id, new Item(new Item.Settings().food(food(nutrition, 0.5F, null).build())));
    }

    /** 可摆放的小食不返碗，堆叠和饱和度与普通小食一致。 */
    private static void platedSnack(String id, int nutrition, int width, int height, int depth) {
        dish(id, new Item.Settings().food(food(nutrition, 0.5F, null).build()), width, height, depth);
    }

    /** 碗装餐食每组 16 份，厨锅盛装和进食返碗共用同一容器设置。 */
    private static void bowl(String id, int nutrition, RegistryEntry<StatusEffect> effect,
                             int width, int height, int depth) {
        dish(id, new Item.Settings().maxCount(16).recipeRemainder(Items.BOWL)
                .food(food(nutrition, 0.7F, effect).build()), width, height, depth);
    }

    /** 沿用食物 ID，选取框宽、高、深以 1/16 格为单位，长边随摆放朝向旋转。 */
    private static void dish(String id, Item.Settings food, int width, int height, int depth) {
        var settings = AbstractBlock.Settings.create().nonOpaque().noCollision().breakInstantly()
                .sounds(BlockSoundGroup.WOOD).pistonBehavior(PistonBehavior.DESTROY);
        var block = Registry.register(Registries.BLOCK, ModIdentifier.of(id),
                new DishBlock(width, height, depth, settings));
        add(id, new DishItem(block, food));
    }

    /**
     * 注册瓶装饮品，允许饱食时饮用，喝完返还玻璃瓶。
     *
     * @param id 未占用的物品路径，不能为 null
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param effect 食用后获得的状态效果，传 null 表示不附加效果
     */
    private static void drink(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        // 普通饮品沿用餐食的默认效果时长。
        add(id, new DrinkableItem(drinkSettings(food(nutrition, 0.4F, effect)), effect != null));
    }

    /**
     * 注册瓶装酒，按模型外沿设置选框。
     *
     * @param id 未占用的饮品路径，不能为 null
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param effect 饮用效果，null 表示无效果
     */
    private static void bottle(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        placeableDrink(id, food(nutrition, 0.4F, effect), effect != null, 6, 12, 6);
    }

    /**
     * 注册高杯咖啡，按模型外沿设置选框。
     *
     * @param id 未占用的饮品路径，不能为 null
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param effect 饮用效果，null 表示无效果
     */
    private static void glass(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        placeableDrink(id, food(nutrition, 0.4F, effect), effect != null, 6, 9, 6);
    }

    /**
     * 注册带碟咖啡，按模型外沿设置选框。
     *
     * @param id 未占用的饮品路径，不能为 null
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param effect 饮用效果，null 表示无效果
     */
    private static void cup(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        placeableDrink(id, food(nutrition, 0.4F, effect), effect != null, 10, 7, 9);
    }

    /**
     * 新酒沿用葡萄酒的营养值，单独设置效果时长以平衡不同原料的成本。
     *
     * @param id 未占用的物品路径，不能为 null
     * @param effect 饮用后必定获得的一级效果，不能为 null
     * @param seconds 持续时间，单位为秒，须为正，越大则效果维持越久
     */
    private static void brew(String id, RegistryEntry<StatusEffect> effect, int seconds) {
        // 每秒 20 游戏刻，短时再生与长时探索效果使用同一换算。
        var wine = food(3, 0.4F, null).statusEffect(new StatusEffectInstance(effect, seconds * 20), 1.0F);
        placeableDrink(id, wine, true, 6, 12, 6);
    }

    /**
     * 登记杯瓶方块，并为非 BlockItem 的饮品补上选取方块所需的反向映射。
     *
     * @param id 杯瓶和饮品共用的路径，不能为 null
     * @param food 已设置营养值和效果的构建器，不能为 null
     * @param showEffects 是否显示饮用效果
     * @param width 选框宽度，1 至 16，单位为 1/16 格
     * @param height 选框高度，1 至 16，单位为 1/16 格
     * @param depth 选框深度，1 至 16，单位为 1/16 格
     */
    private static void placeableDrink(String id, FoodComponent.Builder food, boolean showEffects,
                                       int width, int height, int depth) {
        var settings = AbstractBlock.Settings.create().nonOpaque().noCollision().breakInstantly()
                .sounds(BlockSoundGroup.GLASS).pistonBehavior(PistonBehavior.DESTROY);
        var block = Registry.register(Registries.BLOCK, ModIdentifier.of(id),
                new DishBlock(width, height, depth, settings));
        var item = new PlaceableDrinkItem(block, drinkSettings(food), showEffects);
        add(id, item);
        Item.BLOCK_ITEMS.put(block, item);
    }

    private static Item.Settings drinkSettings(FoodComponent.Builder food) {
        return new Item.Settings().maxCount(16).recipeRemainder(Items.GLASS_BOTTLE)
                .food(food.alwaysEdible().build());
    }

    /**
     * 生成共用的食物属性，保留由饮品单独启用饱食时饮用的选项。
     *
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param saturation 非负饱和度系数，同等饥饿值下越大越耐饿
     * @param effect 食用后获得的状态效果，传 null 表示不附加效果
     * @return 可继续配置食用条件的食物构建器
     */
    private static FoodComponent.Builder food(int nutrition, float saturation, RegistryEntry<StatusEffect> effect) {
        var food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation);
        // 指定效果时每次食用必定触发，持续 60 秒（每秒 20 游戏刻）。
        if (effect != null) food.statusEffect(new StatusEffectInstance(effect, 20 * 60), 1.0F);
        return food;
    }

    private static void add(String id, Item item) {
        ITEMS.add(Registry.register(Registries.ITEM, ModIdentifier.of(id), item));
    }
}
