package farmerdelight.crop;

import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/** 裸苗最多长到第 3 阶段。只有消耗了藤架的双格植株可以继续攀爬。 */
public final class TrellisCropBlock extends TallCropBlock {
    /**
     * 创建需要藤架才能继续长高的作物。
     *
     * @param settings 注册时的方块设置，不能为 null
     */
    TrellisCropBlock(Settings settings) {
        super(settings, true);
    }

    /**
     * 将藤架水平轴加入方块状态。
     *
     * @param builder 方块状态构建器，不能为 null
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_AXIS);
    }

    /**
     * 检查上半架是否与根部状态匹配。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param root 根部的方块状态，不能为 null
     * @return 完整架允许成熟，否则停在单格末期
     */
    @Override
    protected int growthLimit(WorldView world, BlockPos pos, BlockState root) {
        // 只有上下部位、年龄和架向都匹配时才允许突破单格年龄上限。
        if (root.get(PART) == Part.LOWER && world.getBlockState(pos.up()) == root.with(PART, Part.UPPER)) {
            return getMaxAge();
        }
        return TALL_AGE - 1;
    }

    /**
     * 给上方有空间的单格幼苗补装藤架。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param hand 持有物品的手，不能为 null
     * @param hit 保留原始点击位置的命中信息，不能为 null
     * @return 无关物品走默认交互，否则为搭架结果
     */
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(ModBlocks.TRELLIS.asItem())) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (state.get(PART) != Part.SINGLE || !world.isAir(pos.up())) return ItemActionResult.FAIL;
        Direction.Axis axis = player.getHorizontalFacing().rotateYClockwise().getAxis();
        return TrellisBlock.train(world, pos, state.with(Properties.HORIZONTAL_AXIS, axis), stack, player,
                SoundEvents.BLOCK_WOOD_PLACE);
    }

    /**
     * 旋转结构时同步调整架面轴向。
     *
     * @param state 当前方块状态，不能为 null
     * @param rotation 结构旋转方式，不能为 null
     * @return 与旋转后结构一致的方块状态
     */
    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return TrellisBlock.rotateFrame(state, rotation);
    }

    /**
     * 让搭架后的植株沿用架体选框。
     *
     * @param state 当前方块状态，不能为 null
     * @param world 当前世界或方块视图，不能为 null
     * @param pos 当前方块的世界坐标，不能为 null
     * @param context 本次形状查询上下文，不能为 null
     * @return 未搭架时为幼苗轮廓，搭架后为架体轮廓
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(PART) == Part.SINGLE) return super.getOutlineShape(state, world, pos, context);
        return TrellisBlock.frameShape(state);
    }
}
