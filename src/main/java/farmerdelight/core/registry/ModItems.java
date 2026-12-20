package farmerdelight.core.registry;

import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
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
        add("raw_vegetable_skewer", new Item(new Item.Settings()));
        snack("vegetable_skewer", 7);
        snack("raisin_bread", 7);
        snack("berry_cookie", 3);
        snack("pickle_sandwich", 9);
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
