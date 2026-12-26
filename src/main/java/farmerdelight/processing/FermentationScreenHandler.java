package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

public final class FermentationScreenHandler extends AbstractBarrelScreenHandler {
    public static final ScreenHandlerType<FermentationScreenHandler> TYPE = new ScreenHandlerType<>(
            (id, inventory) -> new FermentationScreenHandler(id, inventory, null), FeatureFlags.VANILLA_FEATURES);

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("food_fermentation_barrel"), TYPE);
    }

    public FermentationScreenHandler(int id, PlayerInventory player, PreservingBlockEntity barrel) {
        super(TYPE, id, barrel == null ? null : new FermentationInventory(barrel),
                PreservingBlockEntity::progress, entity -> entity.fermentationInput().getCount());
        addSlot(new Slot(inventory, 0, 26, 30) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return !getSlot(1).hasStack() && (!hasStack() || ItemStack.areItemsAndComponentsEqual(getStack(), stack))
                        && getMaxItemCount(stack) > getStack().getCount();
            }

            @Override
            public int getMaxItemCount(ItemStack stack) {
                var world = player.player.getWorld();
                return world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.FERMENTING.type(),
                        new SingleStackRecipeInput(stack), world).map(entry -> {
                    ItemStack result = entry.value().getResult(world.getRegistryManager());
                    return Math.min(stack.getMaxCount(), result.getMaxCount() / result.getCount());
                }).orElse(0);
            }
        });
        addSlot(new Slot(inventory, 1, 134, 30) {
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        addPlayerSlots(player, 0);
    }

    public int progress() { return Math.clamp(data.get(0), 0, 100); }
    public int amount() { return data.get(1); }

    @Override
    protected int destinationSlot(ItemStack stack) { return 0; }

    private static final class FermentationInventory extends BarrelInventory {
        FermentationInventory(PreservingBlockEntity barrel) { super(barrel); }

        public ItemStack getStack(int slot) {
            return slot == 0 ? barrel.fermentationInput() : barrel.fermentationOutput();
        }

        public void setStack(int slot, ItemStack stack) {
            // 两个槽映射同一批次，清空非活动槽不能丢弃另一槽的物品。
            if (slot == 0 && barrel.fermentationOutput().isEmpty()) {
                barrel.setIngredient(server(), PreservingRecipe.Method.FERMENTING, stack);
            } else if (slot == 1 && stack.isEmpty() && barrel.fermentationInput().isEmpty()) {
                barrel.setIngredient(server(), PreservingRecipe.Method.FERMENTING, ItemStack.EMPTY);
            }
        }
    }
}
