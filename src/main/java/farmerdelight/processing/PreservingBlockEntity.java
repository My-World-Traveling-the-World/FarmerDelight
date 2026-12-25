package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.PreservingRecipe.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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

/** 每台设备同一时间只处理一批原料。完成时用成品替换原料，确保领取或拆除时只能取出其中一种。 */
public final class PreservingBlockEntity extends BlockEntity {
    /** 当前可取物：加工中为原料，完成后为整批成品。 */
    private ItemStack stack = ItemStack.EMPTY;
    /** 投料时锁定的产物快照，仅加工中非空，不能直接领取。 */
    private ItemStack pending = ItemStack.EMPTY;
    /** 剩余工作量，单位为游戏刻；所有设备由方块刻自动扣减。 */
    private int remaining;

    /**
     * 为设备创建空批次，空闲期间不安排方块刻。
     *
     * @param pos 设备在世界中的坐标，不能为 null
     * @param state 设备当前的方块状态，不能为 null
     */
    public PreservingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRESERVING, pos, state);
    }

    /**
     * 根据批次状态和玩家主手处理投料、取消或领取，未结束时提示进度。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param method 与设备方块一致的加工方式，不能为 null
     * @param player 发起交互的玩家，不能为 null
     */
    void interact(ServerWorld world, Method method, PlayerEntity player) {
        ItemStack held = player.getMainHandStack();
        // 仅空闲设备接受原料，避免重复点击覆盖已有批次。
        if (stack.isEmpty()) {
            var input = new SingleStackRecipeInput(held);
            var match = world.getRecipeManager().getFirstMatch(method.type(), input, world);
            // 主手不匹配任何配方时只显示设备用法，不扣除物品。
            if (match.isEmpty()) {
                player.sendMessage(Text.translatable(getCachedState().getBlock().getTranslationKey() + ".hint"), true);
                return;
            }
            // 投料时锁定整批产物和工作量，数据包重载只影响后续批次。
            PreservingRecipe recipe = match.get().value();
            pending = recipe.craft(input, world.getRegistryManager());
            remaining = recipe.getCookingTime();
            // 每批只用一份原料，创造模式保留手中的原物品。
            stack = held.splitUnlessCreative(1, player);
            setStage(world, 1);
            // 所有工作方块都按统一的被动流程运行：投料后自动预约检查。
            schedule(world);
        } else if (pending.isEmpty() || (held.isEmpty() && player.isSneaking())) {
            // 成品可直接领取；加工中仅空手潜行才取消并退回原料，背包放不下时掉在地上。
            player.getInventory().offerOrDrop(take());
            setStage(world, 0);
            return;
        }
        // 所有设备按常速显示剩余秒数，向上取整避免尚未完成就显示 0。
        player.sendMessage(Text.translatable("message.harvestkit.processing", pending.getName(),
                (remaining + 19) / 20), true);
    }

    /**
     * 响应一次预约方块刻。未完成的批次继续预约检查。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param method 与设备方块一致的加工方式，不能为 null
     */
    void advance(ServerWorld world, Method method) {
        // 取消或完成后可能还有旧回调。
        if (pending.isEmpty()) return;
        // 设备统一按配方时长推进；蒸笼和熏柜仅保留装饰粒子，不读取外部热源。
        if (method == Method.STEAMING || method == Method.SMOKE_CURING) {
            world.spawnParticles(method == Method.STEAMING ? ParticleTypes.CLOUD : ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
        }
        progress(world, 20);
        // 完成后停止调度，直到再次投料。
        if (!pending.isEmpty()) schedule(world);
    }

    /**
     * 扣减本批工作量，首次归零时结算消耗并将整批产物转为可领取状态。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param ticks 本次抵扣的正整数游戏刻数，调用前须确认有待加工产物
     */
    private void progress(ServerWorld world, int ticks) {
        // 最后一步可能超过剩余工作量，最低按零计。
        remaining = Math.max(0, remaining - ticks);
        markDirty();
        // 尚未完成时只保存进度，取消批次仍能退回原料。
        if (remaining != 0) return;
        stack = pending;
        pending = ItemStack.EMPTY;
        setStage(world, 2);
    }

    /**
     * 为未完成的计时批次预约下一次进度检查。
     *
     * @param world 设备所在的服务端世界，不能为 null
     */
    private void schedule(ServerWorld world) {
        // 通常每 20 游戏刻检查一次；最后不足一秒时按剩余刻数调度。
        world.scheduleBlockTick(pos, getCachedState().getBlock(), Math.min(20, remaining));
    }

    /**
     * 保存批次变化，同步设备模型并播放阶段提示音。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param stage 指定模型阶段：0 为空闲，1 为加工中，2 为待领取
     */
    private void setStage(ServerWorld world, int stage) {
        markDirty();
        world.setBlockState(pos, getCachedState().with(PreservingBlock.STAGE, stage), Block.NOTIFY_ALL);
        if (getCachedState().isOf(ModBlocks.FERMENTATION_BARREL)) {
            PreservingBlock.updateParts(world, pos, stage);
        }
        world.getChunkManager().markForUpdate(pos);
        // 只有成品待领取时播放清脆提示音，投料或清空设备时使用关桶声。
        world.playSound(null, pos, stage == 2 ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.BLOCK_BARREL_CLOSE,
                SoundCategory.BLOCKS, 0.5F, 1.2F);
    }

    /** 当前设备上应显示的原料或成品；客户端渲染器只读，不会修改批次。 */
    public ItemStack displayStack() {
        return stack.copy();
    }

    /** 将批次物品同步到客户端，使风干架渲染真实原料或成品贴图。 */
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    /** 区块初次发送时也携带批次物品，避免重新进入视距后风干架恢复为空。 */
    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
        return createNbt(lookup);
    }

    ItemStack take() {
        ItemStack taken = stack;
        stack = ItemStack.EMPTY;
        pending = ItemStack.EMPTY;
        remaining = 0;
        markDirty();
        return taken;
    }

    /**
     * 同时保存可取物、产物快照和剩余工作量，重新加载时无需重新匹配配方。
     *
     * @param nbt 接收批次数据的标签，不能为 null
     * @param lookup 解析物品和组件的注册表查询器，不能为 null
     */
    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        nbt.put("Stack", stack.encodeAllowEmpty(lookup));
        nbt.put("Pending", pending.encodeAllowEmpty(lookup));
        nbt.putInt("Remaining", remaining);
    }

    /**
     * 从存档恢复批次，缺失或无效的物品按空栈处理。
     *
     * @param nbt 含设备存档数据的标签，不能为 null
     * @param lookup 解析物品和组件的注册表查询器，不能为 null
     */
    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        stack = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Stack"));
        // 没有原料时丢弃孤立的产物快照，防止空设备凭空产出成品。
        pending = stack.isEmpty() ? ItemStack.EMPTY : ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Pending"));
        // 存档中的负数不能作为有效的剩余时间参与调度。
        remaining = Math.max(0, nbt.getInt("Remaining"));
    }
}
