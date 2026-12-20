package farmerdelight.cooking.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 灶台：本模组唯一的加热底座。
 * 自身不加工配方；炒锅、炖锅、蒸架、烧烤架需要放到灶台上方，并在灶台点燃后才能工作。
 */
public class HearthBlock extends Block {

    public static final MapCodec<HearthBlock> CODEC = createCodec(HearthBlock::new);

    public HearthBlock(AbstractBlock.Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(Properties.LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.LIT);
    }

    /**
     * 判断灶台当前是否在供热。
     *
     * @param state 灶台状态，不能为 null
     * @return 已点燃时返回 true
     */
    public static boolean isHeating(BlockState state) {
        return state.contains(Properties.LIT) && state.get(Properties.LIT);
    }

    @Override
    protected ItemActionResult onUseWithItem(
            ItemStack stack,
            BlockState state,
            World world,
            BlockPos pos,
            PlayerEntity player,
            Hand hand,
            BlockHitResult hit
    ) {
        // 已点燃时不再重复点火，避免误耗打火石
        if (isHeating(state)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isOf(Items.FLINT_AND_STEEL)) {
            ignite(world, pos, state);
            if (!world.isClient) {
                stack.damage(1, player, LivingEntity.getSlotForHand(hand));
            }
            world.playSound(player, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
            return ItemActionResult.success(world.isClient);
        }
        if (stack.isOf(Items.FIRE_CHARGE)) {
            ignite(world, pos, state);
            stack.decrementUnlessCreative(1, player);
            world.playSound(player, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
            return ItemActionResult.success(world.isClient);
        }
        return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /**
     * 在服务端把灶台设为点燃。
     *
     * @param world 世界，不能为 null
     * @param pos   灶台位置，不能为 null
     * @param state 当前状态，不能为 null
     */
    private void ignite(World world, BlockPos pos, BlockState state) {
        if (!world.isClient) {
            world.setBlockState(pos, state.with(Properties.LIT, true));
        }
    }
}
