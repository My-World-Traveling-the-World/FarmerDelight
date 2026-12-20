package farmerdelight.core.registry;

import farmerdelight.cooking.entity.BakingOvenBlockEntity;
import farmerdelight.cooking.entity.GrillBlockEntity;
import farmerdelight.cooking.entity.SteamerBlockEntity;
import farmerdelight.cooking.entity.StewPotBlockEntity;
import farmerdelight.cooking.entity.WokBlockEntity;
import farmerdelight.processing.aging.AgingBarrelBlockEntity;
import farmerdelight.processing.drying.DryingRackBlockEntity;
import farmerdelight.processing.fermenting.FermentationBarrelBlockEntity;
import farmerdelight.processing.pressing.PressBarrelBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * 方块实体类型注册表：每个加工方块对应独立 BlockEntityType。
 * 灶台只负责供热，不登记方块实体。
 */
public final class ModBlockEntities {
    // 风干架
    public static final BlockEntityType<DryingRackBlockEntity> DRYING_RACK =
            register("drying_rack", DryingRackBlockEntity::new, ModBlocks.DRYING_RACK);
    // 压榨桶
    public static final BlockEntityType<PressBarrelBlockEntity> PRESS_BARREL =
            register("press_barrel", PressBarrelBlockEntity::new, ModBlocks.PRESS_BARREL);
    // 发酵桶
    public static final BlockEntityType<FermentationBarrelBlockEntity> FERMENTATION_BARREL =
            register("fermentation_barrel", FermentationBarrelBlockEntity::new, ModBlocks.FERMENTATION_BARREL);
    // 陈化桶
    public static final BlockEntityType<AgingBarrelBlockEntity> AGING_BARREL =
            register("aging_barrel", AgingBarrelBlockEntity::new, ModBlocks.AGING_BARREL);
    // 炒锅
    public static final BlockEntityType<WokBlockEntity> WOK =
            register("wok", WokBlockEntity::new, ModBlocks.WOK);
    // 炖锅
    public static final BlockEntityType<StewPotBlockEntity> STEW_POT =
            register("stew_pot", StewPotBlockEntity::new, ModBlocks.STEW_POT);
    // 蒸架
    public static final BlockEntityType<SteamerBlockEntity> STEAMER =
            register("steamer", SteamerBlockEntity::new, ModBlocks.STEAMER);
    // 烧烤架
    public static final BlockEntityType<GrillBlockEntity> GRILL =
            register("grill", GrillBlockEntity::new, ModBlocks.GRILL);
    // 烘焙炉
    public static final BlockEntityType<BakingOvenBlockEntity> BAKING_OVEN =
            register("baking_oven", BakingOvenBlockEntity::new, ModBlocks.BAKING_OVEN);

    private ModBlockEntities() {
    }

    /**
     * 登记全部方块实体类型。依赖方块已注册。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    private static <T extends BlockEntity> BlockEntityType<T> register(
            String path,
            BlockEntityType.BlockEntityFactory<T> factory,
            Block block
    ) {
        return Registry.register(
                Registries.BLOCK_ENTITY_TYPE,
                ModIdentifier.of(path),
                BlockEntityType.Builder.create(factory, block).build(null)
        );
    }
}
