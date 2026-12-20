package farmerdelight.crop;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

import java.util.function.Supplier;

/**
 * 通用作物方块：生长、骨粉、光照、湿度与收获全部沿用原版 {@link CropBlock}。
 * <p>
 * 种子用 {@link Supplier} 延迟解析。方块与种子在静态初始化阶段互相引用，
 * 若直接持有物品实例会读到 null，因此必须在取用时才解析。
 */
final class HarvestKitCropBlock extends CropBlock {

    private final Supplier<ItemConvertible> seedItem;

    /**
     * @param settings 方块属性，不能为 null
     * @param seedItem 种子物品供应器，不能为 null；取用时必须已完成注册
     */
    HarvestKitCropBlock(AbstractBlock.Settings settings, Supplier<ItemConvertible> seedItem) {
        super(settings);
        this.seedItem = seedItem;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return seedItem.get();
    }
}
