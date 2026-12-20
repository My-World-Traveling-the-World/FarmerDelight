package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import farmerdelight.cooking.entity.WokBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 炒锅：放在灶台上的快炒设备。
 */
public class WokBlock extends HearthMountedBlock {

    public static final MapCodec<WokBlock> CODEC = createCodec(WokBlock::new);

    public WokBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WokBlockEntity(pos, state);
    }
}
