package farmerdelight.crop.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

import java.util.function.Supplier;

/**
 * 通用作物方块：生长、骨粉、光照、湿度和收获全部沿用原版 {@link CropBlock}。
 * 种子通过 Supplier 延迟解析，避免方块与种子物品互相提前引用。
 */
public class HarvestKitCropBlock extends CropBlock {

    private final Supplier<ItemConvertible> seedsItem;

    /**
     * @param settings  方块属性，不能为 null
     * @param seedsItem 对应种子，不能为 null；调用时必须已经完成物品注册
     */
    public HarvestKitCropBlock(AbstractBlock.Settings settings, Supplier<ItemConvertible> seedsItem) {
        super(settings);
        this.seedsItem = seedsItem;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return seedsItem.get();
    }
}
