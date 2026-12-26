package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;

public final class BarrelScreenHandler extends ScreenHandler {
    public static final ScreenHandlerType<BarrelScreenHandler> TYPE =
            new ScreenHandlerType<>((id, inv) -> new BarrelScreenHandler(id, inv, null), FeatureFlags.VANILLA_FEATURES);

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("fermentation_barrel"), TYPE);
    }

    static final int STORAGE_HEIGHT = 32;
    private final PropertyDelegate data;

    public BarrelScreenHandler(int id, PlayerInventory player, PreservingBlockEntity barrel) {
        super(TYPE, id);
        Inventory slots = barrel == null ? new SimpleInventory(2) : new BarrelInventory(barrel);
        data = barrel == null ? new ArrayPropertyDelegate(4) : new PropertyDelegate() {
            public int get(int index) {
                return switch (index) {
                    case 0 -> barrel.status();
                    case 1 -> barrel.progress();
                    case 2 -> barrel.wine().getCount();
                    default -> Item.getRawId(barrel.wine().getItem());
                };
            }
            public void set(int index, int value) {}
            public int size() { return 4; }
        };
        addProperties(data);
        addSlot(new Slot(slots, 0, 26, 30) {
            @Override public int getMaxItemCount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) {
                var world = player.player.getWorld();
                if (hasStack()) return false;
                ItemStack stored = barrel == null ? wine() : barrel.wine();
                return world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.FERMENTING.type(),
                        new SingleStackRecipeInput(stack), world).filter(entry -> PreservingBlockEntity.fits(
                        stored, entry.value().getResult(world.getRegistryManager()))).isPresent();
            }
        });
        addSlot(new Slot(slots, 1, 134, 30) {
            @Override public int getMaxItemCount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) { return !hasStack() && stack.isOf(Items.GLASS_BOTTLE); }
            @Override public boolean canTakeItems(PlayerEntity player) { return status() != 3; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 84 + STORAGE_HEIGHT + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, 142 + STORAGE_HEIGHT));
    }

    public int amount() { return data.get(2); }
    ItemStack wine() {
        return amount() == 0 ? ItemStack.EMPTY : new ItemStack(Item.byRawId(data.get(3) & 0xffff), amount());
    }

    int status() { return data.get(0); }
    int progress() { return Math.clamp(data.get(1), 0, 100); }

    @Override public boolean canUse(PlayerEntity player) { return getSlot(0).inventory.canPlayerUse(player); }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        if (index < 2) {
            if (!insertItem(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = stack.isOf(Items.GLASS_BOTTLE) ? 1 : 0;
            Slot destination = getSlot(target);
            if (!destination.canInsert(stack)) return ItemStack.EMPTY;
            destination.setStack(stack.split(1));
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        slot.onTakeItem(player, stack);
        return before;
    }

    // 直接操作同一批次，多个玩家同时打开时不复制库存。待装的酒不作为物品暴露。
    private record BarrelInventory(PreservingBlockEntity barrel) implements Inventory {
        private ServerWorld server() { return (ServerWorld) barrel.getWorld(); }
        public int size() { return 2; }
        public boolean isEmpty() { return getStack(0).isEmpty() && getStack(1).isEmpty(); }
        public ItemStack getStack(int slot) {
            if (slot == 1) return barrel.bottle();
            return barrel.displayStack(0);
        }
        public ItemStack removeStack(int slot, int amount) {
            if (slot == 1 && barrel.pourEnd() != 0) return ItemStack.EMPTY;
            ItemStack stack = getStack(slot);
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack result = stack.split(amount);
            if (stack.isEmpty()) setStack(slot, ItemStack.EMPTY);
            else markDirty();
            return result;
        }
        public ItemStack removeStack(int slot) { return removeStack(slot, Integer.MAX_VALUE); }
        public void setStack(int slot, ItemStack stack) {
            if (slot == 1) barrel.setBottle(server(), stack);
            else barrel.setIngredient(server(), stack);
        }
        public void markDirty() {
            barrel.markDirty();
            server().getChunkManager().markForUpdate(barrel.getPos());
        }
        public void clear() { removeStack(0); removeStack(1); }
        public boolean canPlayerUse(PlayerEntity player) { return Inventory.canPlayerUse(barrel, player); }
    }
}
