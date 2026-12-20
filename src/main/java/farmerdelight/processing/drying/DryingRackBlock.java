package farmerdelight.processing.drying;

import com.mojang.serialization.MapCodec;
import farmerdelight.processing.base.BaseProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 风干架：被动把生鲜加工成干货。
 */
public class DryingRackBlock extends BaseProcessingBlock {

    public static final MapCodec<DryingRackBlock> CODEC = createCodec(DryingRackBlock::new);

    public DryingRackBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DryingRackBlockEntity(pos, state);
    }
}
