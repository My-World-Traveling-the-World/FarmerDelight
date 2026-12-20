package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import farmerdelight.cooking.entity.GrillBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 烧烤架：放在灶台上，用于烤蔬菜、菌菇与烤串。
 */
public class GrillBlock extends HearthMountedBlock {

    public static final MapCodec<GrillBlock> CODEC = createCodec(GrillBlock::new);

    public GrillBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new GrillBlockEntity(pos, state);
    }
}
