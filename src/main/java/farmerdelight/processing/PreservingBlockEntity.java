package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import vectorwing.farmersdelight.common.item.DrinkableItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** 普通设备使用一个批次，风干架的每个网面位置各有一个批次。 */
public final class PreservingBlockEntity extends BlockEntity {
    private static final class Batch {
        ItemStack stack = ItemStack.EMPTY;
        ItemStack pending = ItemStack.EMPTY;
        int remaining;

        boolean working() {
            return !pending.isEmpty();
        }

        boolean progress(int ticks) {
            if (!working()) return false;
            remaining = Math.max(0, remaining - ticks);
            if (remaining > 0) return false;
            stack = pending;
            pending = ItemStack.EMPTY;
            return true;
        }

        ItemStack take() {
            ItemStack result = stack;
            stack = ItemStack.EMPTY;
            pending = ItemStack.EMPTY;
            remaining = 0;
            return result;
        }

        void write(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.put("Stack", stack.encodeAllowEmpty(lookup));
            nbt.put("Pending", pending.encodeAllowEmpty(lookup));
            nbt.putInt("Remaining", remaining);
        }

        void read(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            stack = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Stack"));
            pending = stack.isEmpty() ? ItemStack.EMPTY : ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Pending"));
            remaining = working() ? Math.max(1, nbt.getInt("Remaining")) : 0;
        }
    }

    static final int CAPACITY = 12;
    // 成酒单独保存，续酿、撤回原料和灌装互不覆盖。
    private ItemStack wine = ItemStack.EMPTY;
    static final int POUR_TICKS = 40;
    private ItemStack bottle = ItemStack.EMPTY;
    private long pourEnd;
    private long motionStart;
    private int duration;
    private final Batch[] batches;
    private final int perLayer;

    public PreservingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRESERVING, pos, state);
        boolean rack = state.isOf(ModBlocks.DRYING_RACK);
        perLayer = rack ? DryingRackBlock.PER_LAYER : 1;
        // 叠放时方块实体会保留，预留第二层位置。
        batches = new Batch[rack ? perLayer * 2 : 1];
        java.util.Arrays.setAll(batches, i -> new Batch());
    }

    public ItemStack wine() { return wine; }

    static boolean fits(ItemStack stored, ItemStack result) {
        if (!(result.getItem() instanceof DrinkableItem)) return false;
        return (stored.isEmpty() || ItemStack.areItemsAndComponentsEqual(stored, result))
                && stored.getCount() + result.getCount() <= CAPACITY;
    }

    private void storeDrink() {
        Batch batch = batches[0];
        if (batch.working() || !(batch.stack.getItem() instanceof DrinkableItem)) return;
        if (wine.isEmpty()) wine = batch.take();
        else wine.increment(batch.take().getCount());
    }

    ItemStack bottle() { return bottle; }
    long pourEnd() { return pourEnd; }
    long motionStart() { return motionStart; }

    int status() {
        if (pourEnd != 0) return 3;
        if (batches[0].working()) return 1;
        if (!wine.isEmpty()) return 2;
        return batches[0].stack.isEmpty() ? 0 : 4;
    }

    int progress() {
        if (pourEnd != 0) return (int) (100 - (pourEnd - world.getTime()) * 100 / POUR_TICKS);
        if (!batches[0].working()) return 0;
        return 100 - batches[0].remaining * 100 / Math.max(duration, batches[0].remaining);
    }

    void setBottle(ServerWorld server, ItemStack stack) {
        bottle = stack;
        sync(server, false);
    }

    void setIngredient(ServerWorld server, Method method, ItemStack stack) {
        Batch batch = batches[0];
        if (stack.isEmpty()) {
            batch.take();
        } else if (batch.working() && ItemStack.areItemsAndComponentsEqual(batch.stack, stack)) {
            // 同一批增减原料时保留已用时间。
            batch.stack = stack;
        } else {
            var input = new SingleStackRecipeInput(stack);
            var recipe = server.getRecipeManager().getFirstMatch(method.type(), input, server).orElseThrow().value();
            begin(server, batch, stack, recipe, input);
            schedule(server);
        }
        sync(server, false);
    }

    private void begin(ServerWorld server, Batch batch, ItemStack stack, PreservingRecipe recipe,
                       SingleStackRecipeInput input) {
        batch.pending = recipe.craft(input, server.getRegistryManager());
        duration = batch.remaining = recipe.getCookingTime();
        batch.stack = stack;
    }

    void useBarrel(ServerWorld server, PlayerEntity player, boolean atTap, boolean atLid) {
        ItemStack held = player.getMainHandStack();
        boolean glass = held.isOf(Items.GLASS_BOTTLE);
        // 旧版单格桶的投料口与龙头共用同一格，手持原料时优先走投料。
        if (atTap && (!atLid || held.isEmpty() || glass)) {
            if (pourEnd != 0) return;
            if (!bottle.isEmpty()) {
                if (glass && bottle.isOf(Items.GLASS_BOTTLE)) return;
                // 手持空瓶领取成品时，只有还有余酒才换上下一瓶。
                ItemStack collected = bottle;
                ItemStack next = glass && !wine.isEmpty() ? held.splitUnlessCreative(1, player) : ItemStack.EMPTY;
                setBottle(server, next);
                player.sendMessage(collected.getName(), true);
                player.getInventory().offerOrDrop(collected);
                return;
            }
            if (glass) {
                setBottle(server, held.splitUnlessCreative(1, player));
                return;
            }
        }
        boolean cancel = player.isSneaking() && held.isEmpty() && batches[0].working();
        boolean load = atLid && !held.isEmpty() && batches[0].stack.isEmpty()
                && server.getRecipeManager().getFirstMatch(Method.BREWING.type(),
                new SingleStackRecipeInput(held), server).isPresent();
        if (cancel || load || (atLid && status() == 4)) {
            interact(server, Method.BREWING, player, 0);
            return;
        }
        // 桶身不依赖手持物品，避免拿着原料或工具时误触快捷操作。
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (id, inventory, user) -> new BarrelScreenHandler(id, inventory, this),
                ModBlocks.FERMENTATION_BARREL.getName()));
    }

    BlockPos tapPos() {
        return pos.offset(getCachedState().get(FermentationBarrelBlock.FACING));
    }

    void tickPour(ServerWorld server) {
        if (pourEnd == 0 || server.getTime() < pourEnd) return;
        pourEnd = 0;
        if (wine.isEmpty() || !bottle.isOf(Items.GLASS_BOTTLE)) return;
        bottle = wine.split(1);
        sync(server, false);
        server.playSound(null, tapPos(), SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8F, 1);
    }

    void interact(ServerWorld world, Method method, PlayerEntity player, int target) {
        ItemStack held = player.getMainHandStack();
        int start = target / perLayer * perLayer;
        Batch available = null;
        Batch working = null;
        // 优先命中位置，其次同排、同列、对角。只在被点击的层内寻找空位。
        for (int i = 0; i < perLayer; i++) {
            Batch batch = batches[target ^ i];
            if (available == null && batch.stack.isEmpty()) available = batch;
            if (working == null && batch.working()) working = batch;
        }
        if (held.isEmpty() && player.isSneaking() && working != null) {
            player.getInventory().offerOrDrop(working.take());
            sync(world, false);
            return;
        }
        if (!held.isEmpty() && available != null) {
            var input = new SingleStackRecipeInput(held);
            var match = world.getRecipeManager().getFirstMatch(method.type(), input, world);
            if (match.isPresent()) {
                PreservingRecipe recipe = match.get().value();
                if (method == Method.BREWING && !fits(wine, recipe.getResult(world.getRegistryManager()))) {
                    player.sendMessage(Text.translatable("screen.harvestkit.barrel.drain"), true);
                    return;
                }
                begin(world, available, held.copyWithCount(1), recipe, input);
                if (method == Method.PRESSING || method == Method.CHURNING) {
                    motionStart = world.getTime();
                    machineEffects(world, method, false);
                }
                held.decrementUnlessCreative(1, player);
                sync(world, false);
                if (method != Method.DRYING) schedule(world);
                showProgress(player, available);
                return;
            }
        }

        // 一次取完当前层成品，未完成的原料留在原位。
        boolean collected = false;
        for (int i = start; i < start + perLayer; i++) {
            Batch batch = batches[i];
            if (!batch.working() && !batch.stack.isEmpty()) {
                player.getInventory().offerOrDrop(batch.take());
                collected = true;
            }
        }
        if (collected) {
            sync(world, false);
        } else if (working != null) {
            showProgress(player, working);
        } else {
            player.sendMessage(Text.translatable(getCachedState().getBlock().getTranslationKey() + ".hint"), true);
        }
    }

    private static void showProgress(PlayerEntity player, Batch batch) {
        player.sendMessage(Text.translatable("message.harvestkit.processing",
                batch.pending.getName(), (batch.remaining + 19) / 20), true);
    }

    /** 分批投料可相差任意刻数。只在有未完成批次时挂载计时器。 */
    void tickRack(ServerWorld world) {
        boolean finished = false;
        for (Batch batch : batches) finished |= batch.progress(1);
        if (finished) sync(world, true);
        else if (world.getTime() % 20 == 0) markDirty();
    }

    /** 其他设备沿用每秒一次的方块刻。 */
    void advance(ServerWorld world, Method method) {
        Batch batch = batches[0];
        if (!batch.working()) return;
        if (method == Method.STEAMING || method == Method.SMOKE_CURING) {
            world.spawnParticles(method == Method.STEAMING ? ParticleTypes.CLOUD : ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
        }
        // 发酵完成才返还原料瓶，取消批次时仍能取回完整的蜂蜜瓶。
        boolean returnBottle = method == Method.BREWING && batch.stack.isOf(Items.HONEY_BOTTLE);
        int inputCount = batch.stack.getCount();
        boolean finished = batch.progress(20);
        if (method == Method.FERMENTING) {
            // 批次保存单份配方产物。按剩余原料结算一次，避免成品再次匹配下一道配方。
            if (finished) batch.stack.setCount(batch.stack.getCount() * inputCount);
            world.spawnParticles(finished ? ParticleTypes.END_ROD : ParticleTypes.BUBBLE_POP,
                    pos.getX() + 0.5, pos.getY() + 1.04, pos.getZ() + 0.5,
                    finished ? 4 : 2, 0.16, 0.025, 0.16, 0.01);
        }
        if (finished && method == Method.BREWING) storeDrink();
        if (finished && returnBottle) {
            Block.dropStack(world, tapPos(), getCachedState().get(FermentationBarrelBlock.FACING), Items.GLASS_BOTTLE.getDefaultStack());
        }
        if (method == Method.PRESSING || method == Method.CHURNING) {
            machineEffects(world, method, finished);
        }
        if (finished) {
            sync(world, true);
        } else {
            markDirty();
            schedule(world);
        }
    }

    private void machineEffects(ServerWorld world, Method method, boolean finished) {
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        float pitch = 0.9F + world.random.nextFloat() * 0.2F;
        if (method == Method.PRESSING) {
            world.playSound(null, pos, finished ? SoundEvents.BLOCK_BEEHIVE_DRIP : SoundEvents.BLOCK_GRINDSTONE_USE,
                    SoundCategory.BLOCKS, finished ? 0.65F : 0.32F, pitch * 0.8F);
            // 液滴放在木槽外沿，避免落在不透明的槽身内部。
            for (int side : new int[]{-1, 1}) {
                world.spawnParticles(ParticleTypes.FALLING_HONEY, x, y + 0.56, z + side * 0.47,
                        finished ? 4 : 2, 0.13, 0.02, 0.01, 0);
            }
        } else {
            world.playSound(null, pos, finished ? SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME
                    : SoundEvents.ITEM_BUCKET_FILL_POWDER_SNOW, SoundCategory.BLOCKS, 0.52F, pitch);
            world.spawnParticles(ParticleTypes.SNOWFLAKE, x, y + 0.94, z,
                    finished ? 14 : 6, 0.24, 0.08, 0.24, 0.035);
            world.spawnParticles(ParticleTypes.CLOUD, x, y + 0.82, z, 2, 0.18, 0.02, 0.18, 0.012);
        }
    }

    private void schedule(ServerWorld world) {
        world.scheduleBlockTick(pos, getCachedState().getBlock(), Math.min(20, batches[0].remaining));
    }

    private void sync(ServerWorld world, boolean finished) {
        markDirty();
        int stage = wine.isEmpty() ? 0 : 2;
        for (Batch batch : batches) {
            if (batch.working()) {
                stage = 1;
                break;
            }
            if (!batch.stack.isEmpty()) stage = 2;
        }
        if (stage != getCachedState().get(PreservingBlock.STAGE)) {
            world.setBlockState(pos, getCachedState().with(PreservingBlock.STAGE, stage), Block.NOTIFY_ALL);
            if (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)) {
                FermentationBarrelBlock.updateParts(world, pos, getCachedState().get(FermentationBarrelBlock.FACING), stage);
            }
        }
        if (!wine.isEmpty()
                && bottle.isOf(Items.GLASS_BOTTLE) && pourEnd == 0) {
            pourEnd = world.getTime() + POUR_TICKS;
            world.playSound(null, tapPos(), SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.55F, 1.2F);
        }
        // 相同加工阶段也可能有新的食材加入或单个位置完成。
        world.getChunkManager().markForUpdate(pos);
        if (stage != 0 && (getCachedState().isOf(ModBlocks.OIL_PRESS) || getCachedState().isOf(ModBlocks.ICE_CHURN))) return;
        world.playSound(null, pos, finished ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.BLOCK_BARREL_CLOSE,
                SoundCategory.BLOCKS, 0.5F, 1.2F);
    }

    ItemStack fermentationInput() { return batches[0].working() ? batches[0].stack : ItemStack.EMPTY; }
    ItemStack fermentationOutput() { return batches[0].working() ? ItemStack.EMPTY : batches[0].stack; }

    /** 只读视图，渲染时直接使用，避免每帧复制所有物品。 */
    public ItemStack displayStack(int slot) {
        return batches[slot].stack;
    }

    void dropContents(ServerWorld world) {
        if (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)) {
            Block.dropStack(world, pos, bottle);
            bottle = ItemStack.EMPTY;
            // 未装瓶的酒不能通过拆桶变成瓶装物品。
            wine = ItemStack.EMPTY;
        }
        for (Batch batch : batches) {
            if (!batch.stack.isEmpty()) Block.dropStack(world, pos, batch.take());
        }
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
        return createNbt(lookup);
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        // 旧版单槽数据仍位于根标签，空位不存储。
        batches[0].write(nbt, lookup);
        if (batches[0].working() && motionStart != 0) nbt.putLong("MotionStart", motionStart);
        if (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)) {
            if (!wine.isEmpty()) nbt.put("Wine", wine.encodeAllowEmpty(lookup));
            if (!bottle.isEmpty()) nbt.put("Bottle", bottle.encodeAllowEmpty(lookup));
            if (pourEnd != 0) nbt.putLong("PourEnd", pourEnd);
        }
        if (batches[0].working() && (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)
                || getCachedState().isOf(ModBlocks.FOOD_FERMENTATION_BARREL))) {
            nbt.putInt("Duration", duration);
        }
        for (int i = 1; i < batches.length; i++) {
            if (batches[i].stack.isEmpty()) continue;
            NbtCompound slot = new NbtCompound();
            batches[i].write(slot, lookup);
            nbt.put("TraySlot" + i, slot);
        }
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        batches[0].read(nbt, lookup);
        motionStart = nbt.getLong("MotionStart");
        if (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)) {
            wine = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Wine"));
            // 旧存档将待装的酒保存在成品槽。
            if (wine.isEmpty()) storeDrink();
        }
        bottle = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Bottle"));
        pourEnd = nbt.getLong("PourEnd");
        duration = Math.max(batches[0].remaining, nbt.getInt("Duration"));
        for (int i = 1; i < batches.length; i++) {
            batches[i].read(nbt.getCompound("TraySlot" + i), lookup);
        }
    }
}
