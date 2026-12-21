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

/** 每台设备同一时间只处理一批原料。完成时用成品替换原料，确保领取或拆除时只能取出其中一种。 */
public final class PreservingBlockEntity extends BlockEntity {
    /** 当前可取物：加工中为原料，完成后为整批成品。 */
    private ItemStack stack = ItemStack.EMPTY;
    /** 投料时锁定的产物快照，仅加工中非空，不能直接领取。 */
    private ItemStack pending = ItemStack.EMPTY;
    /** 剩余工作量，单位为游戏刻；手动设备按操作次数扣减。 */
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
     * 根据批次状态和玩家主手处理投料、取消、领取或手动加工，未结束时提示进度或暂停原因。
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
            // 手动设备完全依赖玩家操作，不能靠等待获得进度。
            if (!method.isManual()) schedule(world);
        } else if (pending.isEmpty() || (held.isEmpty() && player.isSneaking())) {
            // 成品可直接领取；加工中仅空手潜行才取消并退回原料，背包放不下时掉在地上。
            player.getInventory().offerOrDrop(take());
            setStage(world, 0);
            return;
        } else if (method.isManual() && held.isEmpty() && pauseReason(world, method) == null) {
            // 榨油机挤出金色油滴，冰桶喷出雪花。
            world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 0.6F, 0.9F);
            world.spawnParticles(method == Method.PRESSING ? ParticleTypes.FALLING_HONEY : ParticleTypes.SNOWFLAKE,
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                    6, 0.2, 0.1, 0.2, 0.01);
            // 一次手动操作抵 20 游戏刻的工作量，不要求两次操作之间等待一秒。
            progress(world, method, 20);
            // 最后一次操作只完成加工，留待下次领取，也不再读取已清空的产物快照。
            if (pending.isEmpty()) return;
        }
        String reason = pauseReason(world, method);
        // 手动设备显示剩余操作次数，其余设备显示按常速折算的剩余秒数。
        String message = method.isManual() ? "message.harvestkit.turns" : "message.harvestkit.processing";
        // 暂停时优先提示缺少的条件；否则按每单位 20 刻向上取整，避免尚未完成就显示 0。
        player.sendMessage(reason == null ? Text.translatable(message, pending.getName(), (remaining + 19) / 20)
                : Text.translatable(reason), true);
    }

    /**
     * 检查当前环境能否继续加工，供交互提示和进度判定共用。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param method 与设备方块一致的加工方式，不能为 null
     * @return 暂停原因的翻译键；环境满足要求时为 null
     */
    private String pauseReason(ServerWorld world, Method method) {
        // 风干检查上方天气，熏制、蒸制和制冷检查下方设施，发酵和榨油不依赖环境。
        return switch (method) {
            // 以架顶的空气格为准，遮挡天空或该处正在淋雨都会暂停。
            case DRYING -> !world.isSkyVisible(pos.up()) || world.hasRain(pos.up()) ? "message.harvestkit.needs_sky" : null;
            case FERMENTING, PRESSING -> null;
            // 木熏柜只接受紧贴下方的点燃营火，普通炉灶不能代替烟源。
            case SMOKE_CURING -> CampfireBlock.isLitCampfire(world.getBlockState(pos.down()))
                    ? null : "message.harvestkit.needs_smoke";
            case STEAMING -> {
                // 下方第一格必须是有水的炼药锅；缺水时先提示补水。
                if (!world.getBlockState(pos.down()).isOf(Blocks.WATER_CAULDRON)) yield "message.harvestkit.needs_water";
                // 热源隔着炼药锅，位于蒸笼下方第二格。
                BlockState heat = world.getBlockState(pos.down(2));
                // 只有带点燃属性的热源才额外要求点燃，兼容没有开关状态的热源。
                yield heat.isIn(ModTags.Blocks.HEAT_SOURCES) && (!heat.contains(Properties.LIT) || heat.get(Properties.LIT))
                        ? null : "message.harvestkit.needs_heat";
            }
            case CHURNING -> {
                // 冰类方块或完整雪块可作底座，薄雪层不提供冷源。
                BlockState base = world.getBlockState(pos.down());
                yield base.isIn(BlockTags.ICE) || base.isOf(Blocks.SNOW_BLOCK) ? null : "message.harvestkit.needs_ice";
            }
        };
    }

    /**
     * 响应一次预约方块刻。环境不符时保留进度，未完成的批次继续预约检查。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param method 与设备方块一致的加工方式，不能为 null
     */
    void advance(ServerWorld world, Method method) {
        // 取消或完成后可能还有旧回调；手动设备也不能由方块刻推进。
        if (pending.isEmpty() || method.isManual()) return;
        // 暂停期间既不扣减工作量，也不生成正在加工的粒子。
        if (pauseReason(world, method) == null) {
            boolean soul = method == Method.SMOKE_CURING && world.getBlockState(pos.down()).isOf(Blocks.SOUL_CAMPFIRE);
            // 仅蒸笼和熏柜在设备顶面中心分别冒出蒸汽和烟雾。
            if (method == Method.STEAMING || method == Method.SMOKE_CURING) {
                world.spawnParticles(method == Method.STEAMING ? ParticleTypes.CLOUD : ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
            }
            // 常速每次抵 20 游戏刻，灵魂营火熏制抵 40 刻，调度间隔不变。
            progress(world, method, soul ? 40 : 20);
        }
        // 暂停的批次仍需复查环境；完成后停止调度，直到再次投料。
        if (!pending.isEmpty()) schedule(world);
    }

    /**
     * 扣减本批工作量，首次归零时结算消耗并将整批产物转为可领取状态。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @param method 与设备方块一致的加工方式，不能为 null
     * @param ticks 本次抵扣的正整数游戏刻数，调用前须确认有待加工产物且环境满足要求
     */
    private void progress(ServerWorld world, Method method, int ticks) {
        // 最后一步可能超过剩余工作量，尤其是灵魂营火加速时，最低按零计。
        remaining = Math.max(0, remaining - ticks);
        markDirty();
        // 尚未完成时只保存进度，取消批次仍能退回原料。
        if (remaining != 0) return;
        // 蒸制只在出锅时扣一格水，消耗与这一批产出的份数无关。
        if (method == Method.STEAMING) {
            LeveledCauldronBlock.decrementFluidLevel(world.getBlockState(pos.down()), world, pos.down());
        }
        stack = pending;
        pending = ItemStack.EMPTY;
        setStage(world, 2);
    }

    /**
     * 为未完成的计时批次预约下一次环境检查。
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
        // 只有成品待领取时播放清脆提示音，投料或清空设备时使用关桶声。
        world.playSound(null, pos, stage == 2 ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.BLOCK_BARREL_CLOSE,
                SoundCategory.BLOCKS, 0.5F, 1.2F);
    }

    /**
     * 取走当前可取物并清空批次；设备保留在世界中时由调用方另行重置模型。
     *
     * @return 未完成时为原料，已完成时为整批成品，空闲时为空栈
     */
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
