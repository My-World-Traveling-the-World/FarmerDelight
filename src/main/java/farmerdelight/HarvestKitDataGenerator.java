package farmerdelight;

import farmerdelight.core.datagen.CropLootTableGenerator;
import farmerdelight.core.datagen.CropModelGenerator;
import farmerdelight.core.datagen.CropRecipeGenerator;
import farmerdelight.core.datagen.CropTagGenerator;
import farmerdelight.core.datagen.LanguageGenerator;
import farmerdelight.core.datagen.ProcessingRecipeGenerator;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * 数据生成入口：后续把作物与加工资源的 JSON 生成挂到这里。
 * 当前只保留生成器实例，避免在尚未接线 datagen 源集时误跑出空包。
 */
public class HarvestKitDataGenerator implements DataGeneratorEntrypoint {

    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        fabricDataGenerator.createPack();
        // 占位：各生成器已建类，待接入 Fabric 数据提供器后再 pack.addProvider
        new CropModelGenerator();
        new CropLootTableGenerator();
        new CropRecipeGenerator();
        new CropTagGenerator();
        new ProcessingRecipeGenerator();
        new LanguageGenerator();
    }
}
