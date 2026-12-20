package farmerdelight.processing.base;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * 加热加工方块：默认检查下方热源；自带热源的设备可覆盖 {@link #requiresExternalHeat()}。
 */
public abstract class HeatProcessingBlock extends BaseProcessingBlock {

    protected HeatProcessingBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    /**
     * 是否依赖外部热源。烘焙炉这类自带炉膛的设备返回 false。
     *
     * @return 需要外部热源时返回 true
     */
    public boolean requiresExternalHeat() {
        return true;
    }

    /**
     * 判断设备下方是否有热源。
     *
     * @param world 世界，不能为 null
     * @param pos   设备位置，不能为 null
     * @return 下方存在可用热源时返回 true
     */
    public boolean isHeatSourceBelow(WorldView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        if (below.isOf(Blocks.FIRE) || below.isOf(Blocks.SOUL_FIRE) || below.isOf(Blocks.LAVA)
                || below.isOf(Blocks.CAMPFIRE) || below.isOf(Blocks.SOUL_CAMPFIRE) || below.isOf(Blocks.MAGMA_BLOCK)) {
            return true;
        }
        return below.contains(Properties.LIT) && below.get(Properties.LIT);
    }
}
