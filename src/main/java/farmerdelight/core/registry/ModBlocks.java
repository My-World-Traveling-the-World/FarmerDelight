package farmerdelight.core.registry;

import farmerdelight.processing.PreservingBlock;
import farmerdelight.processing.PreservingBlockEntity;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** 注册加工设备及其同名方块物品。各设备共用方块实体，由方块指定加工方式。 */
public final class ModBlocks {
    /** 风干架，露天且未淋雨时推进风干。 */
    public static final PreservingBlock DRYING_RACK = register("drying_rack", Method.DRYING);
    /** 发酵桶，无需热源或其他环境条件。 */
    public static final PreservingBlock FERMENTATION_BARREL = register("fermentation_barrel", Method.FERMENTING);
    /** 竹蒸笼，隔着装水的炼药锅从下方取热。 */
    public static final PreservingBlock BAMBOO_STEAMER = register("bamboo_steamer", Method.STEAMING);
    /** 木熏柜，使用下方点燃的营火熏制。 */
    public static final PreservingBlock SMOKEHOUSE = register("smokehouse", Method.SMOKE_CURING);
    /** 手摇冰桶，仅在冰或雪块上接受手动搅拌。 */
    public static final PreservingBlock ICE_CHURN = register("ice_churn", Method.CHURNING);
    /** 所有加工设备共用的批次存储类型；新设备也必须加入它的有效方块列表。 */
    public static final BlockEntityType<PreservingBlockEntity> PRESERVING = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, ModIdentifier.of("preserving"),
            BlockEntityType.Builder.create(PreservingBlockEntity::new, DRYING_RACK, FERMENTATION_BARREL,
                    BAMBOO_STEAMER, SMOKEHOUSE, ICE_CHURN).build(null));

    private ModBlocks() {}

    /** 在构建创造栏前触发类初始化，按字段声明顺序先注册设备，再注册方块实体类型。 */
    public static void register() {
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
        // 只有发酵桶和木熏柜占满整格；其余设备要保留相邻方块露出的面。
        if (method != Method.FERMENTING && method != Method.SMOKE_CURING) settings.nonOpaque();
        PreservingBlock block = Registry.register(Registries.BLOCK, id, new PreservingBlock(method, settings));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }
}
