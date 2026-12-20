package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import farmerdelight.cooking.entity.StewPotBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 炖锅：放在灶台上，用于汤、炖菜与杂煲。
 */
public class StewPotBlock extends HearthMountedBlock {

    public static final MapCodec<StewPotBlock> CODEC = createCodec(StewPotBlock::new);

    public StewPotBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new StewPotBlockEntity(pos, state);
    }
}
