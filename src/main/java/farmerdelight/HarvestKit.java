package farmerdelight;

import farmerdelight.core.config.HarvestKitConfig;
import farmerdelight.core.network.ModNetworking;
import farmerdelight.core.registry.ModBlockEntities;
import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModCreativeTabs;
import farmerdelight.core.registry.ModCriteria;
import farmerdelight.core.registry.ModItems;
import farmerdelight.core.registry.ModRecipeSerializers;
import farmerdelight.core.registry.ModRecipeTypes;
import farmerdelight.core.registry.ModScreenHandlers;
import farmerdelight.crop.CropCatalog;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 主入口：只负责挂载各模块初始化，不承载业务逻辑。
 */
public class HarvestKit implements ModInitializer {

    /** 模组命名空间，所有注册 ID 均以此为前缀 */
    public static final String MOD_ID = "harvestkit";

    /** 模组日志 */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        HarvestKitConfig.load();
        ModBlocks.register();
        ModItems.register();
        CropCatalog.bootstrap();
        ModBlockEntities.register();
        ModRecipeTypes.register();
        ModRecipeSerializers.register();
        ModScreenHandlers.register();
        ModCreativeTabs.register();
        ModCriteria.register();
        ModNetworking.register();
        LOGGER.info("农夫乐事-次时代 已完成公共初始化");
    }
}
