package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

public final class BarrelScreenHandler extends AbstractBarrelScreenHandler {
    public static final ScreenHandlerType<BarrelScreenHandler> TYPE =
            new ScreenHandlerType<>((id, inv) -> new BarrelScreenHandler(id, inv, null), FeatureFlags.VANILLA_FEATURES);

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("fermentation_barrel"), TYPE);
    }

    static final int STORAGE_HEIGHT = 32;

    public BarrelScreenHandler(int id, PlayerInventory player, PreservingBlockEntity barrel) {
        super(TYPE, id, barrel == null ? null : new BrewingInventory(barrel),
                PreservingBlockEntity::status, PreservingBlockEntity::progress,
                entity -> entity.wine().getCount(), entity -> Item.getRawId(entity.wine().getItem()));
        addSlot(new Slot(inventory, 0, 26, 30) {
            @Override public int getMaxItemCount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) {
                var world = player.player.getWorld();
                if (hasStack()) return false;
                ItemStack stored = barrel == null ? wine() : barrel.wine();
                return world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.BREWING.type(),
                        new SingleStackRecipeInput(stack), world).filter(entry -> PreservingBlockEntity.fits(
                        stored, entry.value().getResult(world.getRegistryManager()))).isPresent();
            }
        });
        addSlot(new Slot(inventory, 1, 134, 30) {
            @Override public int getMaxItemCount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) { return !hasStack() && stack.isOf(Items.GLASS_BOTTLE); }
            @Override public boolean canTakeItems(PlayerEntity player) { return status() != 3; }
        });
        addPlayerSlots(player, STORAGE_HEIGHT);
    }

    public int amount() { return data.get(2); }
    ItemStack wine() {
        return amount() == 0 ? ItemStack.EMPTY : new ItemStack(Item.byRawId(data.get(3) & 0xffff), amount());
    }

    int status() { return data.get(0); }
    int progress() { return Math.clamp(data.get(1), 0, 100); }

    @Override
    protected int destinationSlot(ItemStack stack) {
        return stack.isOf(Items.GLASS_BOTTLE) ? 1 : 0;
    }

    private static final class BrewingInventory extends BarrelInventory {
        BrewingInventory(PreservingBlockEntity barrel) { super(barrel); }

        public ItemStack getStack(int slot) {
            return slot == 1 ? barrel.bottle() : barrel.displayStack(0);
        }

        @Override
        public ItemStack removeStack(int slot, int amount) {
            if (slot == 1 && barrel.pourEnd() != 0) return ItemStack.EMPTY;
            return super.removeStack(slot, amount);
        }

        public void setStack(int slot, ItemStack stack) {
            if (slot == 1) barrel.setBottle(server(), stack);
            else barrel.setIngredient(server(), PreservingRecipe.Method.BREWING, stack);
        }
    }
}
