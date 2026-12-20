package farmerdelight.processing.aging;

import com.mojang.serialization.MapCodec;
import farmerdelight.processing.base.BaseProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 陈化木桶：按陈化配方把新酒加工成成品酒。
 */
public class AgingBarrelBlock extends BaseProcessingBlock {

    public static final MapCodec<AgingBarrelBlock> CODEC = createCodec(AgingBarrelBlock::new);

    public AgingBarrelBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new AgingBarrelBlockEntity(pos, state);
    }
}
