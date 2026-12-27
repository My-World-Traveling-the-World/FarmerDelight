package farmerdelight.core.registry;

import farmerdelight.crop.ModCrops;
import farmerdelight.pouch.SeedPouchItem;
import farmerdelight.processing.PreservingRecipe.Method;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import vectorwing.farmersdelight.common.item.DrinkableItem;
import vectorwing.farmersdelight.common.item.KnifeItem;

/** 按用途划分创造栏，各页沿用对应注册表的顺序，不改变物品注册顺序。 */
public final class ModCreativeTabs {
    /** 复用农夫乐事的甜点标签，让冰淇淋等碗装甜品也能与糕点放在一起。 */
    private static final TagKey<Item> SWEETS = TagKey.of(RegistryKeys.ITEM, Identifier.of("farmersdelight", "sweets"));

    /** 声明顺序决定标签页顺序，图标取自本页已有物品。 */
    private enum Tab {
        /** 沿用原有的创造栏 ID，集中展示设备、刀具和储物箱。 */
        EQUIPMENT("main", "drying_rack"),
        /** 种植用品、独立种子与野生植株。 */
        FARMING("farming", "seed_pouch"),
        /** 作物收获物、调味料和待加工食材。 */
        INGREDIENTS("ingredients", "avocado"),
        /** 碗装菜肴、主食和汤品。 */
        MEALS("meals", "chili_chicken"),
        /** 便携小食、甜品和可切片的派。 */
        SNACKS("snacks", "sundae"),
        /** 瓶装饮品、酒醪与浸料。 */
        DRINKS("drinks", "grape_wine");

        private final String path;
        private final String icon;

        /**
         * 关联标签页与对应的图标物品。
         *
         * @param path 标签页注册名和语言键后缀，不能为空
         * @param icon 已注册的图标物品路径，不能为空
         */
        Tab(String path, String icon) {
            this.path = path;
            this.icon = icon;
        }
    }

    private ModCreativeTabs() {}

    /** 在所有物品登记完成后注册各页，等游戏加载物品标签后再填充内容。 */
    public static void register() {
        var items = ModItems.all();
        // 每页独立构建条目，避免翻到后面的分类时仍需滚过前面的物品。
        for (Tab tab : Tab.values()) {
            var id = ModIdentifier.of(tab.path);
            var icon = Registries.ITEM.getOrEmpty(ModIdentifier.of(tab.icon)).orElseThrow();
            Registry.register(Registries.ITEM_GROUP, id, FabricItemGroup.builder()
                    .displayName(Text.translatable(id.toTranslationKey("itemGroup")))
                    .icon(icon::getDefaultStack)
                    .entries((context, entries) -> {
                        items.stream().filter(item -> tabFor(item) == tab).forEach(entries::add);
                        addBlocksAndCrops(tab, entries);
                    }).build());
        }
    }

    /**
     * 为普通物品选定唯一归属页，优先按用途区分同样可食用的物品。
     *
     * @param item 来自 {@link ModItems#all()} 的物品，不能为 null
     * @return 该物品所属的创造栏
     */
    private static Tab tabFor(Item item) {
        // 工具与种子袋都不能食用，先从加工原料中分出。
        if (item instanceof KnifeItem) return Tab.EQUIPMENT;
        if (item instanceof SeedPouchItem) return Tab.FARMING;

        // 甜饮也归饮品，专用酿造原料沿用酒醪和浸料的注册名后缀。
        String path = Registries.ITEM.getId(item).getPath();
        if (item instanceof DrinkableItem || path.endsWith("_must")
                || path.endsWith("_mash") || path.endsWith("_infusion")) {
            return Tab.DRINKS;
        }
        // 剩余不可直接食用的物品均为加工原料。
        if (!item.getComponents().contains(DataComponentTypes.FOOD)) return Tab.INGREDIENTS;
        // 可摆盘的小食不返碗，甜品则无论容器都与小食同页。
        if (item.getRecipeRemainder() == Items.BOWL && !Registries.ITEM.getEntry(item).isIn(SWEETS)) return Tab.MEALS;
        return Tab.SNACKS;
    }

    /**
     * 补入方块和作物注册表管理的条目，让成批的储物箱和野生植株排在常用工具之后。
     *
     * @param tab 当前填充的创造栏，不能为 null
     * @param entries 游戏提供的本页条目收集器，不能为 null
     */
    private static void addBlocksAndCrops(Tab tab, ItemGroup.Entries entries) {
        // 设备与储物箱同页，种植用品与收获物分开，整派和派切片同页。
        switch (tab) {
            case EQUIPMENT -> {
                // 由加工方式提供设备，避免展示酿酒桶的内部部件。
                for (Method method : Method.values()) entries.add(method.station());
                entries.add(ModBlocks.COFFEE_MACHINE);
                ModBlocks.crates().forEach(entries::add);
            }
            case FARMING -> {
                entries.add(ModBlocks.TRELLIS);
                var crops = ModCrops.all();
                // 可直接播种的豆粒已列入收获物，只展示独立种子。
                crops.stream().filter(crop -> crop.seeds() != crop.fruit()).forEach(crop -> entries.add(crop.seeds()));
                crops.forEach(crop -> entries.add(crop.wild()));
            }
            case INGREDIENTS -> ModCrops.all().forEach(crop -> entries.add(crop.fruit()));
            case SNACKS -> ModBlocks.pies().forEach(entries::add);
            case MEALS, DRINKS -> {
                // 餐食和饮品均已由 ModItems 登记。
            }
        }
    }
}
