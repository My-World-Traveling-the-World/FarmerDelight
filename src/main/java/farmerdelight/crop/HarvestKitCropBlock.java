package farmerdelight.crop;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

/** 作物对应的方块物品就是播种物：豆类为豆粒，其他作物为种子。 */
final class HarvestKitCropBlock extends CropBlock {
    /**
     * 沿用原版作物生长规则，播种物待方块物品注册后再查找。
     *
     * @param settings 作物方块设置，不能为 null
     */
    HarvestKitCropBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    /**
     * 为原版选取方块操作提供本作物的播种物。
     *
     * @return 与该方块绑定的豆粒或独立种子
     */
    @Override
    protected ItemConvertible getSeedsItem() {
        return asItem();
    }
}
