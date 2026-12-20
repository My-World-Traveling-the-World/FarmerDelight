package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** One batch, no ticking while idle. Only the current stack can ever be extracted. */
public final class PreservingBlockEntity extends BlockEntity {
    private ItemStack stack = ItemStack.EMPTY;
    private ItemStack pending = ItemStack.EMPTY;
    private int remaining;

    public PreservingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRESERVING, pos, state);
    }

    void interact(ServerWorld world, Method method, PlayerEntity player) {
        ItemStack held = player.getMainHandStack();
        if (stack.isEmpty()) {
            var input = new SingleStackRecipeInput(held);
            var match = world.getRecipeManager().getFirstMatch(method.type, input, world);
            if (match.isEmpty()) {
                player.sendMessage(Text.translatable(getCachedState().getBlock().getTranslationKey() + ".hint"), true);
                return;
            }
            // Snapshot the recipe once so a data pack reload cannot change a batch mid-process.
            PreservingRecipe recipe = match.get().value();
            pending = recipe.craft(input, world.getRegistryManager());
            remaining = recipe.getCookingTime();
            stack = held.splitUnlessCreative(1, player);
            setStage(world, 1);
            schedule(world);
        } else if (pending.isEmpty() || (held.isEmpty() && player.isSneaking())) {
            player.getInventory().offerOrDrop(take());
            setStage(world, 0);
            return;
        }
        player.sendMessage(paused(world, method) ? Text.translatable("message.harvestkit.needs_sky")
                : Text.translatable("message.harvestkit.processing", pending.getName(), (remaining + 19) / 20), true);
    }

    private boolean paused(ServerWorld world, Method method) {
        return method == Method.DRYING && (!world.isSkyVisible(pos.up()) || world.hasRain(pos.up()));
    }

    void advance(ServerWorld world, Method method) {
        if (pending.isEmpty()) return;
        if (!paused(world, method)) {
            remaining = Math.max(0, remaining - 20);
            markDirty();
            if (remaining == 0) {
                stack = pending;
                pending = ItemStack.EMPTY;
                setStage(world, 2);
                return;
            }
        }
        schedule(world);
    }

    private void schedule(ServerWorld world) {
        world.scheduleBlockTick(pos, getCachedState().getBlock(), Math.min(20, remaining));
    }

    private void setStage(ServerWorld world, int stage) {
        markDirty();
        world.setBlockState(pos, getCachedState().with(PreservingBlock.STAGE, stage), Block.NOTIFY_ALL);
        world.playSound(null, pos, stage == 2 ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.BLOCK_BARREL_CLOSE,
                SoundCategory.BLOCKS, 0.5F, 1.2F);
    }

    ItemStack take() {
        ItemStack taken = stack;
        stack = ItemStack.EMPTY;
        pending = ItemStack.EMPTY;
        remaining = 0;
        markDirty();
        return taken;
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        nbt.put("Stack", stack.encodeAllowEmpty(lookup));
        nbt.put("Pending", pending.encodeAllowEmpty(lookup));
        nbt.putInt("Remaining", remaining);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        stack = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Stack"));
        pending = stack.isEmpty() ? ItemStack.EMPTY : ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Pending"));
        remaining = Math.max(0, nbt.getInt("Remaining"));
    }
}
