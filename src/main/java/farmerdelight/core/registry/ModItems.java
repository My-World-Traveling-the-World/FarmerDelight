package farmerdelight.core.registry;

import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import vectorwing.farmersdelight.common.item.ConsumableItem;
import vectorwing.farmersdelight.common.item.DrinkableItem;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
    private static final List<Item> ITEMS = new ArrayList<>();

    private ModItems() {}

    public static List<Item> all() {
        return List.copyOf(ITEMS);
    }

    public static void register() {
        bowl("lotus_pork_soup", 10, ModEffects.COMFORT);
        bowl("sauerkraut_fish", 10, ModEffects.COMFORT);
        bowl("spicy_bean_rice", 11, ModEffects.NOURISHMENT);
        bowl("basil_pasta", 10, ModEffects.NOURISHMENT);
        bowl("garden_congee", 7, ModEffects.COMFORT);
        bowl("chili_chicken", 12, ModEffects.NOURISHMENT);
        bowl("red_bean_soup", 6, ModEffects.COMFORT);
        bowl("winter_melon_soup", 8, ModEffects.COMFORT);
        bowl("root_stew", 9, ModEffects.COMFORT);
        bowl("herb_noodles", 9, ModEffects.NOURISHMENT);
        bowl("cucumber_salad", 6, null);
        bowl("berry_yogurt", 6, null);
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
        snack("vegetable_skewer", 7);
        snack("raisin_bread", 7);
        snack("berry_cookie", 3);
        snack("pickle_sandwich", 9);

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
        snack("cheese", 4);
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
        snack("lamb_skewer", 8);
        ingredient("raw_stuffed_pepper");
        snack("stuffed_pepper", 8);

        // 蒸点
        ingredient("raw_pork_bun");
        snack("pork_bun", 6);
        ingredient("raw_custard_bun");
        snack("custard_bun", 5);
        ingredient("raw_chive_dumpling");
        snack("chive_dumpling", 5);
        ingredient("raw_rice_parcel");
        snack("rice_parcel", 10);

        // 蒸碗与冰品
        ingredient("egg_mix");
        bowl("egg_custard", 7, ModEffects.COMFORT);
        ingredient("milk_mix");
        bowl("ginger_pudding", 7, ModEffects.COMFORT);
        ingredient("berry_mix");
        bowl("berry_ice_cream", 6, StatusEffects.FIRE_RESISTANCE);
        ingredient("mint_mix");
        bowl("mint_ice_cream", 6, StatusEffects.FIRE_RESISTANCE);
        ingredient("glow_mix");
        bowl("glow_sorbet", 5, StatusEffects.NIGHT_VISION);
        ingredient("red_bean_mix");
        snack("red_bean_pop", 5);

        // 便携餐食
        snack("egg_roll", 8);
        snack("egg_toast", 8);
        snack("salmon_bagel", 10);
        snack("mustard_hotdog", 10);
        snack("chicken_wrap", 10);
        snack("cheese_melt", 9);
        snack("jerky_rice_ball", 8);

        // 厨锅主菜
        bowl("spicy_rabbit", 11, ModEffects.NOURISHMENT);
        bowl("braised_beef", 12, ModEffects.NOURISHMENT);
        bowl("sweet_sour_pork", 11, ModEffects.NOURISHMENT);
        bowl("lamb_stew", 11, ModEffects.COMFORT);
        bowl("butter_chicken", 11, ModEffects.NOURISHMENT);
        bowl("salmon_chowder", 10, ModEffects.COMFORT);
        bowl("sausage_pasta", 12, ModEffects.NOURISHMENT);
        bowl("claypot_rice", 13, ModEffects.NOURISHMENT);
        bowl("tomato_eggs", 8, ModEffects.COMFORT);
        bowl("salted_yolk_yam", 9, ModEffects.NOURISHMENT);
        bowl("egg_noodles", 11, ModEffects.NOURISHMENT);
        bowl("mushroom_risotto", 10, ModEffects.NOURISHMENT);
        bowl("cheese_fondue", 10, ModEffects.COMFORT);
        bowl("cod_meuniere", 10, ModEffects.NOURISHMENT);
        bowl("pepper_steak", 11, ModEffects.NOURISHMENT);
        bowl("honey_wings", 10, ModEffects.NOURISHMENT);

        // 饮品
        drink("golden_milk", 4, ModEffects.COMFORT);
        drink("eggnog", 5, ModEffects.COMFORT);
        drink("berry_shake", 5, null);
        drink("mint_milk", 4, null);
    }

    private static void ingredient(String id) {
        add(id, new Item(new Item.Settings()));
    }

    private static void snack(String id, int nutrition) {
        add(id, new Item(new Item.Settings().food(food(nutrition, 0.5F, null).build())));
    }

    // The pot reads recipeRemainder; Farmer's Delight returns that same container after eating.
    private static void bowl(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        add(id, new ConsumableItem(new Item.Settings().maxCount(16).recipeRemainder(Items.BOWL)
                .food(food(nutrition, 0.7F, effect).build()), effect != null));
    }

    private static void drink(String id, int nutrition, RegistryEntry<StatusEffect> effect) {
        add(id, new DrinkableItem(new Item.Settings().maxCount(16).recipeRemainder(Items.GLASS_BOTTLE)
                .food(food(nutrition, 0.4F, effect).alwaysEdible().build()), effect != null));
    }

    private static FoodComponent.Builder food(int nutrition, float saturation, RegistryEntry<StatusEffect> effect) {
        var food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (effect != null) food.statusEffect(new StatusEffectInstance(effect, 20 * 60), 1.0F);
        return food;
    }

    private static void add(String id, Item item) {
        ITEMS.add(Registry.register(Registries.ITEM, ModIdentifier.of(id), item));
    }
}
