package farmerdelight.core.registry;

import farmerdelight.crop.TrellisBlock;
import farmerdelight.processing.CoffeeMachineBlockEntity;
import farmerdelight.processing.CoffeeGrinderBlock;
import farmerdelight.processing.DryingRackBlock;
import farmerdelight.processing.FermentationBarrelBlock;
import farmerdelight.processing.FermentationBarrelPartBlock;
import farmerdelight.processing.PreservingBlock;
import farmerdelight.processing.PreservingBlockEntity;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import vectorwing.farmersdelight.common.block.PieBlock;

import java.util.ArrayList;
import java.util.List;

/** 注册加工设备及其同名方块物品。批量加工设备共用方块实体，咖啡机单独保存投料与进度。 */
public final class ModBlocks {
    /** 一件藤架占两格，空架与种上作物后的支架均可回收。 */
    public static final TrellisBlock TRELLIS = Registry.register(Registries.BLOCK, ModIdentifier.of("trellis"),
            new TrellisBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(0.8F)
                    .noCollision().notSolid().nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
    /** 铜制咖啡机，底火点燃时照亮周围。 */
    public static final Block COFFEE_MACHINE = Registry.register(Registries.BLOCK, ModIdentifier.of("coffee_machine"),
            new farmerdelight.processing.CoffeeMachineBlock(AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK)
                    .nonOpaque().luminance(state -> state.get(net.minecraft.state.property.Properties.LIT) ? 12 : 0)
                    .pistonBehavior(PistonBehavior.BLOCK)));
    /** 咖啡机单独保留多格投料与返还容器。 */
    public static final BlockEntityType<CoffeeMachineBlockEntity> COFFEE_MACHINE_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, ModIdentifier.of("coffee_machine"),
            BlockEntityType.Builder.create(CoffeeMachineBlockEntity::new, COFFEE_MACHINE).build(null));
    /** 风干架，按配方时长自动风干。 */
    public static final PreservingBlock DRYING_RACK = register("drying_rack", Method.DRYING);
    /** 酿酒桶，沿用旧发酵桶 ID 以兼容存档；放置后占用 3×3×3 空间。 */
    public static final PreservingBlock FERMENTATION_BARREL = register("fermentation_barrel", Method.BREWING);
    /** 单格食品发酵桶，不使用龙头或酒液库存。 */
    public static final PreservingBlock FOOD_FERMENTATION_BARREL = register("food_fermentation_barrel", Method.FERMENTING);
    /** 酿酒桶的26 个外围部件，共用底层中心的批次。 */
    public static final FermentationBarrelPartBlock FERMENTATION_BARREL_PART = Registry.register(
            Registries.BLOCK, ModIdentifier.of("fermentation_barrel_part"),
            new FermentationBarrelPartBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)
                    .strength(2.0F).nonOpaque().dropsNothing().pistonBehavior(PistonBehavior.BLOCK)));
    /** 竹蒸笼，按配方时长自动蒸制。 */
    public static final PreservingBlock BAMBOO_STEAMER = register("bamboo_steamer", Method.STEAMING);
    /** 木熏柜，按配方时长自动熏制。 */
    public static final PreservingBlock SMOKEHOUSE = register("smokehouse", Method.SMOKE_CURING);
    /** 手摇冰桶，按配方时长自动制冷。 */
    public static final PreservingBlock ICE_CHURN = register("ice_churn", Method.CHURNING);
    /** 榨油机，无需额外环境条件。 */
    public static final PreservingBlock OIL_PRESS = register("oil_press", Method.PRESSING);
    /** 桌面磨豆机，批次运转时单独渲染摇柄。 */
    public static final PreservingBlock COFFEE_GRINDER = register("coffee_grinder", Method.GRINDING);
    /** 单食材加工设备共用的批次存储类型；新设备也必须加入它的有效方块列表。 */
    public static final BlockEntityType<PreservingBlockEntity> PRESERVING = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, ModIdentifier.of("preserving"),
            BlockEntityType.Builder.create(PreservingBlockEntity::new, DRYING_RACK, FERMENTATION_BARREL, FOOD_FERMENTATION_BARREL,
                    BAMBOO_STEAMER, SMOKEHOUSE, ICE_CHURN, OIL_PRESS, COFFEE_GRINDER).build(null));

    /** 按登记顺序收集储物箱，供创造栏展示。 */
    private static final List<Block> CRATES = new ArrayList<>();
    /** 按登记顺序收集可切片的派，供创造栏和客户端渲染共用。 */
    private static final List<PieBlock> PIES = new ArrayList<>();

    private ModBlocks() {}

    /**
     * 在构建创造栏前触发类初始化，并登记储物箱与派。
     * 派的切片物品用惰性查找，因此可以在食材注册之前挂上方块。
     */
    public static void register() {
        // 重复进入时列表已满，避免把同一方块注册第二次。
        if (!CRATES.isEmpty()) {
            return;
        }
        Registry.register(Registries.ITEM, ModIdentifier.of("trellis"), new BlockItem(TRELLIS, new Item.Settings()));
        Registry.register(Registries.ITEM, ModIdentifier.of("coffee_machine"), new BlockItem(COFFEE_MACHINE, new Item.Settings()));
        // 原版前置尚未装箱的食材，以及本模组新增作物。
        crate("apple_crate");
        crate("egg_crate");
        crate("glow_berry_crate");
        crate("cocoa_crate");
        crate("sweet_berry_crate");
        crate("melon_crate");
        crate("pumpkin_crate");
        crate("chorus_crate");
        crate("kelp_crate");
        crate("pineapple_crate");
        crate("avocado_crate");
        crate("corn_crate");
        crate("coffee_crate");
        crate("tea_crate");
        crate("lemongrass_crate");
        crate("cinnamon_crate");
        crate("hibiscus_crate");
        crate("ube_crate");
        crate("millet_crate");
        crate("peanut_crate");
        crate("cotton_crate");
        crate("spinach_crate");
        crate("lettuce_crate");
        crate("leaf_lettuce_crate");
        crate("chinese_cabbage_crate");
        crate("kale_crate");
        crate("celery_crate");
        crate("coriander_crate");
        crate("chives_crate");
        crate("water_spinach_crate");
        crate("garland_chrysanthemum_crate");
        crate("endive_crate");
        crate("mustard_green_crate");
        crate("amaranth_crate");
        crate("basil_crate");
        crate("mint_crate");
        crate("parsley_crate");
        crate("fennel_crate");
        crate("perilla_crate");
        crate("cherry_tomato_crate");
        crate("cucumber_crate");
        crate("zucchini_crate");
        crate("winter_melon_crate");
        crate("luffa_crate");
        crate("bitter_melon_crate");
        crate("eggplant_crate");
        crate("bell_pepper_crate");
        crate("chili_pepper_crate");
        crate("white_radish_crate");
        crate("green_radish_crate");
        crate("red_radish_crate");
        crate("yam_crate");
        crate("lotus_root_crate");
        crate("ginger_crate");
        crate("garlic_crate");
        crate("leek_crate");
        crate("turnip_crate");
        crate("cassava_crate");
        crate("soybean_crate");
        crate("mung_bean_crate");
        crate("red_bean_crate");
        crate("broad_bean_crate");
        crate("pea_crate");
        crate("cowpea_crate");
        crate("lentil_crate");
        crate("blueberry_crate");
        crate("raspberry_crate");
        crate("blackberry_crate");
        crate("strawberry_crate");
        crate("grape_crate");
        crate("kiwi_crate");
        pie("pineapple_pie", "pineapple_pie_slice");
        pie("chorus_pie", "chorus_pie_slice");
    }

    /**
     * 获取已注册的储物箱快照。
     *
     * @return 按登记顺序排列的只读列表；尚未调用 {@link #register()} 时为空
     */
    public static List<Block> crates() {
        return List.copyOf(CRATES);
    }

    /**
     * 获取已注册的派方块快照。
     *
     * @return 按登记顺序排列的只读列表；尚未调用 {@link #register()} 时为空
     */
    public static List<PieBlock> pies() {
        return List.copyOf(PIES);
    }

    /**
     * 用同一资源 ID 注册设备和对应的方块物品，禁止活塞移动带库存的设备。
     *
     * @param path 未占用的资源路径，不能为 null
     * @param method 设备接受的加工方式，不能为 null
     * @return 已关联方块物品的设备方块
     */
    private static PreservingBlock register(String path, Method method) {
        Identifier id = ModIdentifier.of(path);
        var settings = AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).pistonBehavior(PistonBehavior.BLOCK);
        // 只有木熏柜占满整格；其余设备要保留相邻方块露出的面。
        if (method != Method.SMOKE_CURING) settings.nonOpaque();
        PreservingBlock block = Registry.register(Registries.BLOCK, id, switch (method) {
            case DRYING -> new DryingRackBlock(settings);
            case GRINDING -> new CoffeeGrinderBlock(settings);
            case BREWING -> new FermentationBarrelBlock(settings);
            default -> new PreservingBlock(method, settings);
        });
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    /**
     * 注册一箱九份食材的木质储物箱。
     *
     * @param path 未占用的方块路径，不能为 null
     */
    private static void crate(String path) {
        Identifier id = ModIdentifier.of(path);
        Block block = Registry.register(Registries.BLOCK, id, new Block(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)
                .mapColor(MapColor.OAK_TAN).sounds(BlockSoundGroup.WOOD)));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        CRATES.add(block);
    }

    /**
     * 注册可放置、可切片食用的派。
     *
     * @param path 派方块路径，不能为 null
     * @param slice 切开后给予的切片物品路径，必须稍后由物品注册表提供，不能为 null
     */
    private static void pie(String path, String slice) {
        Identifier id = ModIdentifier.of(path);
        // 切片在食用时才解析，避免方块初始化早于切片物品。
        PieBlock block = Registry.register(Registries.BLOCK, id, new PieBlock(
                AbstractBlock.Settings.copy(Blocks.CAKE).mapColor(MapColor.OAK_TAN),
                () -> Registries.ITEM.get(ModIdentifier.of(slice))));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings().maxCount(1)));
        PIES.add(block);
    }
}
