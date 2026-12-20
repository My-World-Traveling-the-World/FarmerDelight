package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import farmerdelight.cooking.entity.SteamerBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 蒸架：放在灶台上，用于蒸蔬菜、根茎与半成品。
 */
public class SteamerBlock extends HearthMountedBlock {

    public static final MapCodec<SteamerBlock> CODEC = createCodec(SteamerBlock::new);

    public SteamerBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SteamerBlockEntity(pos, state);
    }
}
