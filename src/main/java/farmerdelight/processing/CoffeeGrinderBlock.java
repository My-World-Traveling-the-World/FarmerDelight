package farmerdelight.processing;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;

/** 磨豆机沿用单食材批次与计时逻辑，单独记录接粉抽屉的朝向。 */
public final class CoffeeGrinderBlock extends PreservingBlock {
    /** 磨豆机只需从方块属性恢复，研磨方式固定。 */
    private static final MapCodec<CoffeeGrinderBlock> CODEC = createCodec(CoffeeGrinderBlock::new);

    /**
     * 将磨盘绑定到研磨配方。
     * @param settings 方块注册属性，不能为 null
     */
    public CoffeeGrinderBlock(Settings settings) {
        super(PreservingRecipe.Method.GRINDING, settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
    }

    /** @return 使用固定研磨方式还原磨豆机的编解码器 */
    @Override protected MapCodec<CoffeeGrinderBlock> getCodec() {
        return CODEC;
    }

    /**
     * 使朝向与加工阶段可以分别更新。
     * @param builder 方块状态构建器，不能为 null
     */
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_FACING);
    }

    /**
     * 把抽屉放在玩家面前，方便观察磨粉完成状态。
     * @param context 放置上下文，不能为 null
     * @return 朝向放置者的空闲磨豆机
     */
    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING, context.getHorizontalPlayerFacing().getOpposite());
    }
}
