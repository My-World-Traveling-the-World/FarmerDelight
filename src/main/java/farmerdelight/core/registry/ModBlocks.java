package farmerdelight.core.registry;

import farmerdelight.cooking.block.BakingOvenBlock;
import farmerdelight.cooking.block.GrillBlock;
import farmerdelight.cooking.block.HearthBlock;
import farmerdelight.cooking.block.SteamerBlock;
import farmerdelight.cooking.block.StewPotBlock;
import farmerdelight.cooking.block.WokBlock;
import farmerdelight.processing.aging.AgingBarrelBlock;
import farmerdelight.processing.drying.DryingRackBlock;
import farmerdelight.processing.fermenting.FermentationBarrelBlock;
import farmerdelight.processing.pressing.PressBarrelBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.property.Properties;

/**
 * 方块注册表：只创建并登记方块实例，不写交互与加工逻辑。
 */
public final class ModBlocks {

    /**
     * 灶台点燃后的亮度。调大更亮，调小更暗；接近篝火手感。
     */
    public static final int HEARTH_LIT_LIGHT_LEVEL = 13;

    public static final Block DRYING_RACK = register("drying_rack", new DryingRackBlock(woodenDevice()));
    public static final Block PRESS_BARREL = register("press_barrel", new PressBarrelBlock(woodenDevice()));
    public static final Block FERMENTATION_BARREL = register("fermentation_barrel", new FermentationBarrelBlock(woodenDevice()));
    public static final Block AGING_BARREL = register("aging_barrel", new AgingBarrelBlock(woodenDevice()));
    public static final Block HEARTH = register("hearth", new HearthBlock(hearth()));
    public static final Block WOK = register("wok", new WokBlock(heatedDevice()));
    public static final Block STEW_POT = register("stew_pot", new StewPotBlock(heatedDevice()));
    public static final Block STEAMER = register("steamer", new SteamerBlock(heatedDevice()));
    public static final Block GRILL = register("grill", new GrillBlock(heatedDevice()));
    public static final Block BAKING_OVEN = register("baking_oven", new BakingOvenBlock(heatedDevice()));

    private ModBlocks() {
    }

    /**
     * 登记全部模组方块。必须先于物品与方块实体注册。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    private static Block register(String path, Block block) {
        return Registry.register(Registries.BLOCK, ModIdentifier.of(path), block);
    }

    private static AbstractBlock.Settings woodenDevice() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.OAK_TAN)
                .strength(2.0F)
                .sounds(BlockSoundGroup.WOOD)
                .pistonBehavior(PistonBehavior.BLOCK)
                .nonOpaque();
    }

    private static AbstractBlock.Settings heatedDevice() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.STONE_GRAY)
                .strength(3.0F)
                .sounds(BlockSoundGroup.METAL)
                .pistonBehavior(PistonBehavior.BLOCK)
                .nonOpaque();
    }

    private static AbstractBlock.Settings hearth() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.STONE_GRAY)
                .strength(3.5F)
                .sounds(BlockSoundGroup.STONE)
                .pistonBehavior(PistonBehavior.BLOCK)
                .luminance(state -> Boolean.TRUE.equals(state.get(Properties.LIT)) ? HEARTH_LIT_LIGHT_LEVEL : 0);
    }
}
