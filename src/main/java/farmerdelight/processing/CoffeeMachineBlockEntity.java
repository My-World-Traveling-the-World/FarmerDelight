package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 咖啡机共享库存，按炉火和配方自动萃取。只在出杯时扣料，熄火时保留进度。 */
public final class CoffeeMachineBlockEntity extends BlockEntity {
    /** 每杯耗时，单位为游戏刻，增大可延长补料时间。 */
    public static final int BREW_TICKS = 100;
    /** 六个投料格共用一个成品槽。 */
    public static final int INPUTS = 6;
    /** 饮品输出槽。 */
    static final int DRINK = INPUTS;
    /** 菜单仅同步六格原料和一格成品，随后是玩家背包。 */
    public static final int SIZE = DRINK + 1;
    /** 旧存档第八格只用于迁移，未点火前保留内容，拆机时随库存掉落。 */
    private static final int LEGACY_CONTAINER = SIZE;

    final SimpleInventory inventory = new SimpleInventory(SIZE + 1);
    final ArrayPropertyDelegate progress = new ArrayPropertyDelegate(1);
    private Identifier activeRecipe;

    /**
     * 所有使用者共享同一库存，取走成品也要触发存档。
     * @param pos 方块坐标，不能为 null
     * @param state 咖啡机状态，不能为 null
     */
    public CoffeeMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.COFFEE_MACHINE_ENTITY, pos, state);
        inventory.addListener(changed -> markDirty());
    }

    /**
     * 只有点火且所有产物都能放下才推进萃取，中途更换配方重新计时。
     * @param world 当前世界，不能为 null
     * @param pos 设备位置，不能为 null
     * @param state 当前方块状态，不能为 null
     * @param machine 对应的咖啡机实体，不能为 null
     */
    public static void tick(World world, BlockPos pos, BlockState state, CoffeeMachineBlockEntity machine) {
        // 客户端仅显示同步进度，空炉不做配方搜索。
        if (!(world instanceof ServerWorld server) || !state.get(Properties.LIT)) return;
        var inventory = machine.inventory;
        // 存档升级后首次点火时退还旧回收槽的全部容器，只处理一次。
        if (!inventory.getStack(LEGACY_CONTAINER).isEmpty()) {
            machine.eject(server, inventory.removeStack(LEGACY_CONTAINER));
            machine.markDirty();
        }
        if (inventory.isEmpty()) {
            machine.reset();
            return;
        }
        var stacks = inventory.getHeldStacks().subList(0, INPUTS);
        // 只剩成品时也视为空闲。
        if (stacks.stream().allMatch(ItemStack::isEmpty)) {
            machine.reset();
            return;
        }
        var input = CraftingRecipeInput.create(3, 2, stacks);
        var match = world.getRecipeManager().getFirstMatch(CoffeeRecipe.TYPE, input, world);
        // 投料不完整时旧配方的进度不能用于下一杯。
        if (match.isEmpty()) {
            machine.reset();
            return;
        }
        var entry = match.get();
        if (!entry.id().equals(machine.activeRecipe)) {
            machine.reset();
            machine.activeRecipe = entry.id();
        }
        var recipe = entry.value();
        var drink = recipe.getResult(world.getRegistryManager());
        // 成品未取走时只允许同种饮品续杯，防止剩余豆子自动换成浓缩。
        if (!fits(inventory.getStack(DRINK), drink)) return;
        int ticks = machine.progress.get(0) + 1;
        // 每半秒从锅盖放出少量蒸汽，随萃取结束停止。
        if (ticks % 10 == 0) {
            var facing = state.get(Properties.HORIZONTAL_FACING);
            server.spawnParticles(ParticleTypes.POOF, pos.getX() + 0.5 - facing.getOffsetX() * 0.125,
                    pos.getY() + 1.02, pos.getZ() + 0.5 - facing.getOffsetZ() * 0.125, 1, 0.03, 0.04, 0.03, 0.012);
        }
        // 一整杯完成前保留原料，关掉菜单也不打断。
        if (ticks < BREW_TICKS) {
            machine.progress.set(0, ticks);
            machine.markDirty();
            return;
        }
        var result = merge(inventory.getStack(DRINK), recipe.craft(input, world.getRegistryManager()));
        // 输入引用将在扣料时改变，先按真实配方算好全部容器，允许同杯同时返还瓶、碗或桶。
        var containers = recipe.getRemainder(input);
        // 所有输出检查通过后一次性结算。
        for (int slot = 0; slot < INPUTS; slot++) inventory.removeStack(slot, 1);
        inventory.setStack(DRINK, result);
        for (var container : containers) {
            if (!container.isEmpty()) machine.eject(server, container);
        }
        machine.reset();
        world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.7F, 1.2F);
    }

    /**
     * 将配料余物轻推到出杯口前方。正面有实体方块时改从顶盖上方送出。
     * @param server 当前服务端世界，不能为 null
     * @param stack 已从机器扣除的非空余物，不能为 null
     */
    private void eject(ServerWorld server, ItemStack stack) {
        var facing = getCachedState().get(Properties.HORIZONTAL_FACING);
        var front = pos.offset(facing);
        boolean blocked = !server.getBlockState(front).getCollisionShape(server, front).isEmpty();
        // 水平方向越过炉身边缘，避免掉入底座。
        double offset = blocked ? 0 : 0.65;
        var entity = new ItemEntity(server, pos.getX() + 0.5 + facing.getOffsetX() * offset,
                pos.getY() + (blocked ? 1.05 : 0.5), pos.getZ() + 0.5 + facing.getOffsetZ() * offset, stack);
        entity.setVelocity(facing.getOffsetX() * offset * 0.1, 0.08, facing.getOffsetZ() * offset * 0.1);
        entity.setToDefaultPickupDelay();
        server.spawnEntity(entity);
    }

    private static boolean fits(ItemStack stack, ItemStack extra) {
        return stack.isEmpty() || ItemStack.areItemsAndComponentsEqual(stack, extra)
                && stack.getCount() + extra.getCount() <= stack.getMaxCount();
    }

    private static ItemStack merge(ItemStack stack, ItemStack extra) {
        return extra.copyWithCount(stack.getCount() + extra.getCount());
    }

    private void reset() {
        if (activeRecipe == null) return;
        activeRecipe = null;
        progress.set(0, 0);
        markDirty();
    }

    /**
     * 按槽号保存原料、成品、空容器和当前配方。
     * @param nbt 目标存档，不能为 null
     * @param lookup 注册表，不能为 null
     */
    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        Inventories.writeNbt(nbt, inventory.getHeldStacks(), lookup);
        if (activeRecipe != null) {
            nbt.putString("Recipe", activeRecipe.toString());
            nbt.putInt("BrewTicks", progress.get(0));
        }
    }

    /**
     * 恢复批次，下次运转时重新匹配数据包。
     * @param nbt 设备存档，不能为 null
     * @param lookup 注册表，不能为 null
     */
    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        inventory.clear();
        Inventories.readNbt(nbt, inventory.getHeldStacks(), lookup);
        activeRecipe = Identifier.tryParse(nbt.getString("Recipe"));
        progress.set(0, activeRecipe == null ? 0 : Math.clamp(nbt.getInt("BrewTicks"), 0, BREW_TICKS - 1));
    }
}
