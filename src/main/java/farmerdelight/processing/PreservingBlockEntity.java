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
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import vectorwing.farmersdelight.common.tag.ModTags;
import net.minecraft.util.math.BlockPos;

/** 普通设备使用一个批次，风干架的每个网面位置各有一个批次。 */
public final class PreservingBlockEntity extends BlockEntity {
    /** 一个独立计时的加工槽，完成前保留原料以供撤回。 */
    private static final class Batch {
        ItemStack stack = ItemStack.EMPTY;
        ItemStack pending = ItemStack.EMPTY;
        int remaining;

        /**
         * 以待交付产物判断批次是否有效。
         *
         * @return 是否仍有待完成的加工
         */
        boolean working() {
            return !pending.isEmpty();
        }

        /**
         * 按经过的游戏刻扣减剩余时间，到期时用成品替换原料。
         *
         * @param ticks 本次扣除的游戏刻数，须为正
         * @return 仅在本次推进刚好完成批次时为真
         */
        boolean progress(int ticks) {
            if (!working()) return false;
            remaining = Math.max(0, remaining - ticks);
            if (remaining > 0) return false;
            stack = pending;
            pending = ItemStack.EMPTY;
            return true;
        }

        /**
         * 取出当前物品并取消尚未完成的加工。
         *
         * @return 未完成时为原料，完成后为产物，空槽为空栈
         */
        ItemStack take() {
            ItemStack result = stack;
            stack = ItemStack.EMPTY;
            pending = ItemStack.EMPTY;
            remaining = 0;
            return result;
        }

        /**
         * 保存当前物品、待交付产物和剩余时间。
         *
         * @param nbt 保存批次的复合标签，不能为 null
         * @param lookup 物品组件编解码所需的注册表查询器，不能为 null
         */
        void write(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.put("Stack", stack.encodeAllowEmpty(lookup));
            nbt.put("Pending", pending.encodeAllowEmpty(lookup));
            nbt.putInt("Remaining", remaining);
        }

        /**
         * 恢复批次并清除缺少原料的待交付产物。
         *
         * @param nbt 保存批次的复合标签，不能为 null
         * @param lookup 物品组件编解码所需的注册表查询器，不能为 null
         */
        void read(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            stack = ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Stack"));
            pending = stack.isEmpty() ? ItemStack.EMPTY : ItemStack.fromNbtOrEmpty(lookup, nbt.getCompound("Pending"));
            // 损坏或旧版计时不足一刻时留给下次更新结算，空批次无需计时。
            remaining = working() ? Math.max(1, nbt.getInt("Remaining")) : 0;
        }
    }

    /** 储酒上限，单位为瓶，调大后可连续酿造更多份再取酒。 */
    static final int CAPACITY = 12;
    // 成酒单独保存，续酿、撤回原料和灌装互不覆盖。
    private ItemStack wine = ItemStack.EMPTY;
    /** 每瓶灌装耗时，单位为游戏刻，数值越大等待越久。 */
    static final int POUR_TICKS = 40;
    private ItemStack bottle = ItemStack.EMPTY;
    private long pourEnd;
    private long motionStart;
    private int duration;
    private final Batch[] batches;
    private final int perLayer;

    /**
     * 按设备类型分配批次，风干架预留两层以支持原地叠放。
     *
     * @param pos 当前方块的世界坐标，不能为 null
     * @param state 当前方块状态，不能为 null
     */
    public PreservingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRESERVING, pos, state);
        boolean rack = state.isOf(ModBlocks.DRYING_RACK);
        perLayer = rack ? DryingRackBlock.PER_LAYER : 1;
        // 叠放时方块实体会保留，预留第二层位置。
        batches = new Batch[rack ? perLayer * 2 : 1];
        java.util.Arrays.setAll(batches, i -> new Batch());
    }

    /**
     * 查询独立于酿造批次的储酒区。
     *
     * @return 尚未装瓶的酒，空桶为空栈
     */
    public ItemStack wine() { return wine; }

    /**
     * 检查整批饮品能否并入已有库存。
     *
     * @param stored 桶内已有的酒，空栈表示空桶，不能为 null
     * @param result 本次配方的整份产物，不能为 null
     * @return 产物可饮用、与存酒相容且总量未超限时为真
     */
    static boolean fits(ItemStack stored, ItemStack result) {
        if (!(result.getItem() instanceof DrinkableItem)) return false;
        return (stored.isEmpty() || ItemStack.areItemsAndComponentsEqual(stored, result))
                && stored.getCount() + result.getCount() <= CAPACITY;
    }

    /**
     * 将已完成的饮品移入储酒区，兼容旧版直接存放成品的批次。
     */
    private void storeDrink() {
        Batch batch = batches[0];
        if (batch.working() || !(batch.stack.getItem() instanceof DrinkableItem)) return;
        if (wine.isEmpty()) wine = batch.take();
        else wine.increment(batch.take().getCount());
    }

    /**
     * 查询龙头下的容器。
     *
     * @return 空瓶、已装好的饮品或空栈
     */
    ItemStack bottle() { return bottle; }
    /**
     * 提供客户端灌装动画的时间基准。
     *
     * @return 灌装结束的世界游戏刻，0 表示未灌装
     */
    long pourEnd() { return pourEnd; }
    /**
     * 提供机械部件动画的时间基准。
     *
     * @return 本批开始运动的世界游戏刻
     */
    long motionStart() { return motionStart; }

    /**
     * 按灌装、酿造和库存的优先顺序选择菜单状态。
     *
     * @return 0 空闲、1 酿造、2 有存酒、3 灌装、4 批次有待取物
     */
    int status() {
        if (pourEnd != 0) return 3;
        if (batches[0].working()) return 1;
        if (!wine.isEmpty()) return 2;
        return batches[0].stack.isEmpty() ? 0 : 4;
    }

    /**
     * 计算当前优先显示的进度，灌装优先于酿造。
     *
     * @return 当前任务的整数百分比，空闲时为 0
     */
    int progress() {
        if (pourEnd != 0) return (int) (100 - (pourEnd - world.getTime()) * 100 / POUR_TICKS);
        if (!batches[0].working()) return 0;
        return 100 - batches[0].remaining * 100 / Math.max(duration, batches[0].remaining);
    }

    /**
     * 更新瓶槽并检查能否立即开始灌装。
     *
     * @param server 设备所在的服务端世界，不能为 null
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     */
    void setBottle(ServerWorld server, ItemStack stack) {
        bottle = stack;
        sync(server, false);
    }

    /**
     * 撤料时取消批次，同种原料调整数量时保留进度，新批次按配方计时。
     *
     * @param server 设备所在的服务端世界，不能为 null
     * @param method 与设备对应的加工方式，不能为 null
     * @param stack 符合设备配方的原料，空栈表示撤料，不能为 null
     * @throws java.util.NoSuchElementException 新批次的非空原料找不到对应加工配方时抛出
     */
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

    /**
     * 锁定单份产物和批次时长，避免加工中途重新匹配配方。
     *
     * @param server 设备所在的服务端世界，不能为 null
     * @param batch 当前处理的批次，不能为 null
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @param recipe 当前加工配方，不能为 null
     * @param input 与配方匹配的单槽输入，不能为 null
     */
    private void begin(ServerWorld server, Batch batch, ItemStack stack, PreservingRecipe recipe,
                       SingleStackRecipeInput input) {
        batch.pending = recipe.craft(input, server.getRegistryManager());
        duration = batch.remaining = recipe.getCookingTime();
        batch.stack = stack;
    }

    /**
     * 按命中区域和手持物选择换瓶、投料、撤料或打开菜单。
     *
     * @param server 设备所在的服务端世界，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param atTap 命中位置是否属于龙头
     * @param atLid 命中位置是否属于桶盖
     */
    void useBarrel(ServerWorld server, PlayerEntity player, boolean atTap, boolean atLid) {
        ItemStack held = player.getMainHandStack();
        boolean glass = held.isOf(Items.GLASS_BOTTLE);
        // 旧版单格桶的投料口与龙头共用同一格，手持原料时优先走投料。
        if (atTap && (!atLid || held.isEmpty() || glass)) {
            // 灌装截止前锁住瓶子，避免重复领取或替换容器。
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

    /**
     * 定位桶前方的取酒口。
     *
     * @return 沿桶朝向离主格一格的世界坐标
     */
    BlockPos tapPos() {
        return pos.offset(getCachedState().get(FermentationBarrelBlock.FACING));
    }

    /**
     * 到达截止刻后复核存酒与空瓶，再转移一份饮品。
     *
     * @param server 设备所在的服务端世界，不能为 null
     */
    void tickPour(ServerWorld server) {
        if (pourEnd == 0 || server.getTime() < pourEnd) return;
        pourEnd = 0;
        if (wine.isEmpty() || !bottle.isOf(Items.GLASS_BOTTLE)) return;
        bottle = wine.split(1);
        sync(server, false);
        server.playSound(null, tapPos(), SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8F, 1);
    }

    /**
     * 在点击层内处理撤料、投料、收取成品或查询进度。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param method 与设备对应的加工方式，不能为 null
     * @param player 发起操作的玩家，不能为 null
     * @param target 命中的有效槽位，从 0 开始，单槽设备传 0
     */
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
        // 空手潜行只撤回一份在制批次，优先于领取同层成品。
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
                // 整批无法入桶时保留手中原料，避免完工后溢出或混酒。
                if (method == Method.BREWING && !fits(wine, recipe.getResult(world.getRegistryManager()))) {
                    // 换酒需要清桶，同种酒只需腾出足够的容量。
                    boolean differentWine = !wine.isEmpty() && !ItemStack.areItemsAndComponentsEqual(
                            wine, recipe.getResult(world.getRegistryManager()));
                    player.sendMessage(Text.translatable(differentWine
                            ? "screen.harvestkit.barrel.drain" : "screen.harvestkit.barrel.full"), true);
                    return;
                }
                begin(world, available, held.copyWithCount(1), recipe, input);
                if (method == Method.PRESSING || method == Method.CHURNING || method == Method.GRINDING) {
                    motionStart = world.getTime();
                    machineEffects(world, method, false);
                }
                held.decrementUnlessCreative(1, player);
                sync(world, false);
                if (method != Method.DRYING) schedule(world);
                showProgress(world, player, available);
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
            showProgress(world, player, working);
        }
    }

    /**
     * 按农夫乐事的热源标签检查蒸笼正下方一格。带点燃状态的热源熄灭后停止供热。
     *
     * @param world 设备所在的服务端世界，不能为 null
     * @return 仅竹蒸笼缺少有效热源时返回 true
     */
    private boolean needsHeat(ServerWorld world) {
        // 其他设备沿用各自的加工条件。
        if (!getCachedState().isOf(ModBlocks.BAMBOO_STEAMER)) return false;
        BlockState below = world.getBlockState(pos.down());
        return !below.isIn(ModTags.Blocks.HEAT_SOURCES)
                || (below.contains(Properties.LIT) && !below.get(Properties.LIT));
    }

    private void showProgress(ServerWorld world, PlayerEntity player, Batch batch) {
        // 投料或查询时说明暂停原因，避免玩家误以为仍在倒计时。
        if (needsHeat(world)) {
            player.sendMessage(Text.translatable("container.farmersdelight.cooking_pot.not_heated"), true);
            return;
        }
        // 每秒 20 刻，向上取整避免未完成时显示 0 秒。
        player.sendMessage(Text.translatable("message.harvestkit.processing",
                batch.pending.getName(), (batch.remaining + 19) / 20), true);
    }

    /**
     * 分批投料可相差任意刻数。只在有未完成批次时挂载计时器。
     *
     * @param world 当前世界或方块视图，不能为 null
     */
    void tickRack(ServerWorld world) {
        boolean finished = false;
        // 非短路或保证每个槽都推进一刻，即使前面的槽已经完工。
        for (Batch batch : batches) finished |= batch.progress(1);
        if (finished) sync(world, true);
        else if (world.getTime() % 20 == 0) markDirty();
    }

    /**
     * 其他设备沿用每秒一次的方块刻。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param method 与设备对应的加工方式，不能为 null
     */
    void advance(ServerWorld world, Method method) {
        Batch batch = batches[0];
        if (!batch.working()) return;
        // 缺热时保留原料和剩余时间，下一次方块刻再检查供热。
        if (needsHeat(world)) {
            schedule(world);
            return;
        }
        if (method == Method.STEAMING || method == Method.SMOKE_CURING) {
            world.spawnParticles(method == Method.STEAMING ? ParticleTypes.CLOUD : ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
        }
        // 推进批次后原料槽会变成成品，先保留原料引用用于结算容器。
        ItemStack ingredient = batch.stack;
        int inputCount = batch.stack.getCount();
        boolean finished = batch.progress(20);
        if (method == Method.FERMENTING) {
            // 批次保存单份配方产物。按剩余原料结算一次，避免成品再次匹配下一道配方。
            if (finished) batch.stack.setCount(batch.stack.getCount() * inputCount);
            world.spawnParticles(finished ? ParticleTypes.END_ROD : ParticleTypes.BUBBLE_POP,
                    pos.getX() + 0.5, pos.getY() + 1.04, pos.getZ() + 0.5,
                    finished ? 4 : 2, 0.16, 0.025, 0.16, 0.01);
        }
        // 仅在成功入桶时返瓶，撤料或拆桶仍能取回整瓶原料。浸料合成时已经返瓶。
        if (finished && method == Method.BREWING) {
            storeDrink();
            if (ingredient.isOf(Items.HONEY_BOTTLE) || ingredient.getRecipeRemainder().isOf(Items.GLASS_BOTTLE)) {
                Block.dropStack(world, tapPos(), getCachedState().get(FermentationBarrelBlock.FACING),
                        Items.GLASS_BOTTLE.getDefaultStack());
            }
        }
        if (method == Method.PRESSING || method == Method.CHURNING || method == Method.GRINDING) {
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
        // 磨盘转动时发出短促的摩擦声，抽屉弹开时以木扣声提示领取。
        if (method == Method.GRINDING) {
            world.playSound(null, pos, finished ? SoundEvents.BLOCK_BARREL_OPEN : SoundEvents.BLOCK_GRINDSTONE_USE,
                    SoundCategory.BLOCKS, 0.35F, pitch * 1.25F);
        } else if (method == Method.PRESSING) {
            world.playSound(null, pos, finished ? SoundEvents.BLOCK_BEEHIVE_DRIP : SoundEvents.BLOCK_GRINDSTONE_USE,
                    SoundCategory.BLOCKS, finished ? 0.65F : 0.32F, pitch * 0.8F);
            // 液滴放在木槽外沿，避免落在不透明的槽身内部。
            for (int side : new int[]{-1, 1}) {
                world.spawnParticles(ParticleTypes.FALLING_HONEY, x, y + 0.56, z + side * 0.47,
                        finished ? 4 : 2, 0.13, 0.02, 0.01, 0);
            }
        } else {
            // 冰桶只在搅拌时发声，完成时用雪花粒子提示。
            if (!finished) {
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL_POWDER_SNOW, SoundCategory.BLOCKS, 0.52F, pitch);
            }
            world.spawnParticles(ParticleTypes.SNOWFLAKE, x, y + 0.94, z,
                    finished ? 14 : 6, 0.24, 0.08, 0.24, 0.035);
            world.spawnParticles(ParticleTypes.CLOUD, x, y + 0.82, z, 2, 0.18, 0.02, 0.18, 0.012);
        }
    }

    private void schedule(ServerWorld world) {
        // 通常每 20 刻结算一次，最后不足一秒时按实际剩余刻数唤醒。
        world.scheduleBlockTick(pos, getCachedState().getBlock(), Math.min(20, batches[0].remaining));
    }

    /**
     * 汇总各槽状态、同步桶体外观并在酒和空瓶齐备时启动灌装。
     *
     * @param world 当前世界或方块视图，不能为 null
     * @param finished 是否刚完成一批加工
     */
    private void sync(ServerWorld world, boolean finished) {
        markDirty();
        // 空闲和待领取都可被加工中覆盖，只要有一个在制批次就保持设备运行。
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
        // 酒先到或空瓶先到都能启动灌装，已有截止时间时不能重新计时。
        if (!wine.isEmpty()
                && bottle.isOf(Items.GLASS_BOTTLE) && pourEnd == 0) {
            pourEnd = world.getTime() + POUR_TICKS;
            world.playSound(null, tapPos(), SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.55F, 1.2F);
        }
        // 相同加工阶段也可能有新的食材加入或单个位置完成。
        world.getChunkManager().markForUpdate(pos);
        // 自动完工只同步状态，避免风干架上的多份食材接连触发提示音。
        if (finished) return;
        // 机械运行时已有专属音效，避免叠加木桶声。
        if (stage != 0 && (getCachedState().isOf(ModBlocks.OIL_PRESS) || getCachedState().isOf(ModBlocks.ICE_CHURN)
                || getCachedState().isOf(ModBlocks.COFFEE_GRINDER))) return;
        world.playSound(null, pos, SoundEvents.BLOCK_BARREL_CLOSE, SoundCategory.BLOCKS, 0.5F, 1.2F);
    }

    /**
     * 只在加工期间暴露原料。
     *
     * @return 当前原料，未加工时为空栈
     */
    ItemStack fermentationInput() { return batches[0].working() ? batches[0].stack : ItemStack.EMPTY; }
    /**
     * 只在批次结束后开放取料。
     *
     * @return 可取出的产物，加工中为空栈
     */
    ItemStack fermentationOutput() { return batches[0].working() ? ItemStack.EMPTY : batches[0].stack; }

    /**
     * 只读视图，渲染时直接使用，避免每帧复制所有物品。
     *
     * @param slot 设备内有效槽位下标，从 0 开始
     * @return 内部物品堆的只读视图，空槽为空栈
     */
    public ItemStack displayStack(int slot) {
        return batches[slot].stack;
    }

    /**
     * 拆除时掉落瓶槽和各批次当前物品，丢弃未装瓶的酒。
     *
     * @param world 当前世界或方块视图，不能为 null
     */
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

    /**
     * 将设备变更发送给正在跟踪区块的客户端。
     *
     * @return 包含当前方块实体数据的更新包
     */
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    /**
     * 为首次加载区块的客户端提供完整设备状态。
     *
     * @param lookup 物品组件编解码所需的注册表查询器，不能为 null
     * @return 含批次和动画时间的同步标签
     */
    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
        return createNbt(lookup);
    }

    /**
     * 保留旧版首槽布局，按需写入额外网面槽和桶内状态。
     *
     * @param nbt 保存批次的复合标签，不能为 null
     * @param lookup 物品组件编解码所需的注册表查询器，不能为 null
     */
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

    /**
     * 恢复设备计时和槽位，并迁移旧存档中的成酒。
     *
     * @param nbt 保存批次的复合标签，不能为 null
     * @param lookup 物品组件编解码所需的注册表查询器，不能为 null
     */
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
        // 旧存档可能缺少总时长，至少采用剩余刻数，避免计算出负进度。
        duration = Math.max(batches[0].remaining, nbt.getInt("Duration"));
        for (int i = 1; i < batches.length; i++) {
            batches[i].read(nbt.getCompound("TraySlot" + i), lookup);
        }
    }
}
