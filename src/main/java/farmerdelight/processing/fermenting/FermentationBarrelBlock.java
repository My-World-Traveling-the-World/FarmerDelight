package farmerdelight.processing.fermenting;

import com.mojang.serialization.MapCodec;
import farmerdelight.processing.base.BaseProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 发酵桶：同时承担腌菜与果酒发酵。
 */
public class FermentationBarrelBlock extends BaseProcessingBlock {

    public static final MapCodec<FermentationBarrelBlock> CODEC = createCodec(FermentationBarrelBlock::new);

    public FermentationBarrelBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FermentationBarrelBlockEntity(pos, state);
    }
}
