package farmerdelight.core.registry;

import net.minecraft.block.Block;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * 物品注册表：登记方块物品、调料与酒类。食物属性直接使用原版 FoodComponent。
 */
public final class ModItems {

    public static final Item DRYING_RACK = registerBlock("drying_rack", ModBlocks.DRYING_RACK);
    public static final Item PRESS_BARREL = registerBlock("press_barrel", ModBlocks.PRESS_BARREL);
    public static final Item FERMENTATION_BARREL = registerBlock("fermentation_barrel", ModBlocks.FERMENTATION_BARREL);
    public static final Item AGING_BARREL = registerBlock("aging_barrel", ModBlocks.AGING_BARREL);
    public static final Item HEARTH = registerBlock("hearth", ModBlocks.HEARTH);
    public static final Item WOK = registerBlock("wok", ModBlocks.WOK);
    public static final Item STEW_POT = registerBlock("stew_pot", ModBlocks.STEW_POT);
    public static final Item STEAMER = registerBlock("steamer", ModBlocks.STEAMER);
    public static final Item GRILL = registerBlock("grill", ModBlocks.GRILL);
    public static final Item BAKING_OVEN = registerBlock("baking_oven", ModBlocks.BAKING_OVEN);

    public static final Item SALT = register("salt", new Item(new Item.Settings()));
    public static final Item PLANT_OIL = register("plant_oil", new Item(new Item.Settings().maxCount(16)));
    public static final Item JUICE = register("juice", new Item(drinkSettings(2, 0.2F, false)));
    public static final Item VINEGAR = register("vinegar", new Item(drinkSettings(1, 0.1F, false)));
    public static final Item WINE_BOTTLE = register("wine_bottle", new Item(wineSettings()));

    private ModItems() {
    }

    /**
     * 登记全部模组物品。依赖 {@link ModBlocks} 已完成方块注册。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    private static Item register(String path, Item item) {
        return Registry.register(Registries.ITEM, ModIdentifier.of(path), item);
    }

    private static Item registerBlock(String path, Block block) {
        return register(path, new BlockItem(block, new Item.Settings()));
    }

    private static Item.Settings drinkSettings(int nutrition, float saturation, boolean applySlowness) {
        FoodComponent.Builder food = new FoodComponent.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .alwaysEdible()
                .usingConvertsTo(Items.GLASS_BOTTLE);
        if (applySlowness) {
            // 微醺直接使用原版缓慢，持续 5 秒、I 级
            food.statusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 0), 1.0F);
        }
        return new Item.Settings().maxCount(16).food(food.build());
    }

    private static Item.Settings wineSettings() {
        return drinkSettings(2, 0.3F, true);
    }
}
