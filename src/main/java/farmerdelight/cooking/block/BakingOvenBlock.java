package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import farmerdelight.cooking.entity.BakingOvenBlockEntity;
import farmerdelight.processing.base.HeatProcessingBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * 烘焙炉：派、面包与点心。自带炉膛，不放到灶台上。
 */
public class BakingOvenBlock extends HeatProcessingBlock {

    public static final MapCodec<BakingOvenBlock> CODEC = createCodec(BakingOvenBlock::new);

    public BakingOvenBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new BakingOvenBlockEntity(pos, state);
    }

    @Override
    public boolean requiresExternalHeat() {
        return false;
    }

    @Override
    public boolean isHeatSourceBelow(WorldView world, BlockPos pos) {
        return true;
    }
}
