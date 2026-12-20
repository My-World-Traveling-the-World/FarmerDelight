package farmerdelight.processing.pressing;

import com.mojang.serialization.MapCodec;
import farmerdelight.processing.base.BaseProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 压榨桶：把油料或水果加工成植物油、果汁或果浆。
 */
public class PressBarrelBlock extends BaseProcessingBlock {

    public static final MapCodec<PressBarrelBlock> CODEC = createCodec(PressBarrelBlock::new);

    public PressBarrelBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PressBarrelBlockEntity(pos, state);
    }
}
