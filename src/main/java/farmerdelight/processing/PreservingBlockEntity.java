package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import vectorwing.farmersdelight.common.tag.ModTags;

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
            var match = world.getRecipeManager().getFirstMatch(method.type(), input, world);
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
            if (method != Method.CHURNING) schedule(world);
        } else if (pending.isEmpty() || (held.isEmpty() && player.isSneaking())) {
            player.getInventory().offerOrDrop(take());
            setStage(world, 0);
            return;
        } else if (method == Method.CHURNING && held.isEmpty() && pauseReason(world, method) == null) {
            world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 0.6F, 0.9F);
            world.spawnParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                    6, 0.2, 0.1, 0.2, 0.01);
            progress(world, method, 20);
            if (pending.isEmpty()) return;
        }
        String reason = pauseReason(world, method);
        String message = method == Method.CHURNING ? "message.harvestkit.turns" : "message.harvestkit.processing";
        player.sendMessage(reason == null ? Text.translatable(message, pending.getName(), (remaining + 19) / 20)
                : Text.translatable(reason), true);
    }

    private String pauseReason(ServerWorld world, Method method) {
        return switch (method) {
            case DRYING -> !world.isSkyVisible(pos.up()) || world.hasRain(pos.up()) ? "message.harvestkit.needs_sky" : null;
            case FERMENTING -> null;
            case SMOKE_CURING -> CampfireBlock.isLitCampfire(world.getBlockState(pos.down()))
                    ? null : "message.harvestkit.needs_smoke";
            case STEAMING -> {
                if (!world.getBlockState(pos.down()).isOf(Blocks.WATER_CAULDRON)) yield "message.harvestkit.needs_water";
                BlockState heat = world.getBlockState(pos.down(2));
                yield heat.isIn(ModTags.Blocks.HEAT_SOURCES) && (!heat.contains(Properties.LIT) || heat.get(Properties.LIT))
                        ? null : "message.harvestkit.needs_heat";
            }
            case CHURNING -> {
                BlockState base = world.getBlockState(pos.down());
                yield base.isIn(BlockTags.ICE) || base.isOf(Blocks.SNOW_BLOCK) ? null : "message.harvestkit.needs_ice";
            }
        };
    }

    void advance(ServerWorld world, Method method) {
        if (pending.isEmpty() || method == Method.CHURNING) return;
        if (pauseReason(world, method) == null) {
            boolean soul = method == Method.SMOKE_CURING && world.getBlockState(pos.down()).isOf(Blocks.SOUL_CAMPFIRE);
            if (method == Method.STEAMING || method == Method.SMOKE_CURING) {
                world.spawnParticles(method == Method.STEAMING ? ParticleTypes.CLOUD : ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
            }
            progress(world, method, soul ? 40 : 20);
        }
        if (!pending.isEmpty()) schedule(world);
    }

    private void progress(ServerWorld world, Method method, int ticks) {
        remaining = Math.max(0, remaining - ticks);
        markDirty();
        if (remaining != 0) return;
        if (method == Method.STEAMING) {
            LeveledCauldronBlock.decrementFluidLevel(world.getBlockState(pos.down()), world, pos.down());
        }
        stack = pending;
        pending = ItemStack.EMPTY;
        setStage(world, 2);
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
