package farmerdelight.processing;

import java.util.function.ToIntFunction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;

/** 两种桶都先声明两个设备槽，再依次追加背包和快捷栏。 */
abstract class AbstractBarrelScreenHandler extends ScreenHandler {
    private static final int DEVICE_SLOTS = 2;
    protected final Inventory inventory;
    protected final PropertyDelegate data;

    @SafeVarargs
    protected AbstractBarrelScreenHandler(ScreenHandlerType<?> type, int id, BarrelInventory serverInventory,
                                          ToIntFunction<PreservingBlockEntity>... properties) {
        super(type, id);
        inventory = serverInventory == null ? new SimpleInventory(DEVICE_SLOTS) : serverInventory;
        data = serverInventory == null ? new ArrayPropertyDelegate(properties.length) : new PropertyDelegate() {
            public int get(int index) { return properties[index].applyAsInt(serverInventory.barrel); }
            public void set(int index, int value) {}
            public int size() { return properties.length; }
        };
        addProperties(data);
    }

    protected final void addPlayerSlots(PlayerInventory player, int offsetY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 84 + offsetY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(player, col, 8 + col * 18, 142 + offsetY));
        }
    }

    @Override
    public final boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }

    protected abstract int destinationSlot(ItemStack stack);

    @Override
    public final ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        if (index < DEVICE_SLOTS) {
            if (!insertItem(stack, DEVICE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = destinationSlot(stack);
            if (!getSlot(target).canInsert(stack) || !insertItem(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        slot.onTakeItem(player, stack);
        return before;
    }

    // 服务端直接读写方块实体，让同时打开菜单的玩家共享同一批次。
    protected abstract static class BarrelInventory implements Inventory {
        protected final PreservingBlockEntity barrel;

        protected BarrelInventory(PreservingBlockEntity barrel) {
            this.barrel = barrel;
        }

        protected ServerWorld server() { return (ServerWorld) barrel.getWorld(); }
        public int size() { return DEVICE_SLOTS; }
        public boolean isEmpty() { return getStack(0).isEmpty() && getStack(1).isEmpty(); }

        public ItemStack removeStack(int slot, int amount) {
            ItemStack stack = getStack(slot);
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack result = stack.split(amount);
            if (stack.isEmpty()) setStack(slot, ItemStack.EMPTY);
            else markDirty();
            return result;
        }

        public ItemStack removeStack(int slot) { return removeStack(slot, Integer.MAX_VALUE); }
        public void markDirty() {
            barrel.markDirty();
            server().getChunkManager().markForUpdate(barrel.getPos());
        }
        public void clear() { removeStack(0); removeStack(1); }
        public boolean canPlayerUse(PlayerEntity player) { return Inventory.canPlayerUse(barrel, player); }
    }
}
