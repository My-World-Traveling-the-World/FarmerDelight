package farmerdelight.crop;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

/** 作物对应的方块物品就是播种物：豆类为豆粒，其他作物为种子。 */
final class HarvestKitCropBlock extends CropBlock {
    HarvestKitCropBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return asItem();
    }
}
