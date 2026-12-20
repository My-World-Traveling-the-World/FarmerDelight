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

public final class ModBlocks {
    public static final PreservingBlock DRYING_RACK = register("drying_rack", Method.DRYING);
    public static final PreservingBlock FERMENTATION_BARREL = register("fermentation_barrel", Method.FERMENTING);
    public static final PreservingBlock BAMBOO_STEAMER = register("bamboo_steamer", Method.STEAMING);
    public static final PreservingBlock SMOKEHOUSE = register("smokehouse", Method.SMOKE_CURING);
    public static final PreservingBlock ICE_CHURN = register("ice_churn", Method.CHURNING);
    public static final BlockEntityType<PreservingBlockEntity> PRESERVING = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, ModIdentifier.of("preserving"),
            BlockEntityType.Builder.create(PreservingBlockEntity::new, DRYING_RACK, FERMENTATION_BARREL,
                    BAMBOO_STEAMER, SMOKEHOUSE, ICE_CHURN).build(null));

    private ModBlocks() {}

    public static void register() {
        // Trigger registration in declaration order, before the creative tab is built.
    }

    private static PreservingBlock register(String path, Method method) {
        Identifier id = ModIdentifier.of(path);
        var settings = AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).pistonBehavior(PistonBehavior.BLOCK);
        if (method != Method.FERMENTING && method != Method.SMOKE_CURING) settings.nonOpaque();
        PreservingBlock block = Registry.register(Registries.BLOCK, id, new PreservingBlock(method, settings));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }
}
