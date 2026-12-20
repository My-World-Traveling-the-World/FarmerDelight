package farmerdelight.crop;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

final class HarvestKitCropBlock extends CropBlock {
    HarvestKitCropBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        // 注册的 AliasedBlockItem 就是该作物的种子，中键选取时沿用原版映射。
        return asItem();
    }
}
