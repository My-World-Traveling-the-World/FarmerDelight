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

/** 让食品发酵桶的投料上限同时满足原料和产物的堆叠限制。 */
public final class FermentationScreenHandler extends AbstractBarrelScreenHandler {
    /** 食品发酵桶菜单的两端注册类型。 */
    public static final ScreenHandlerType<FermentationScreenHandler> TYPE = new ScreenHandlerType<>(
            (id, inventory) -> new FermentationScreenHandler(id, inventory, null), FeatureFlags.VANILLA_FEATURES);

    /**
     * 注册菜单类型，供服务端打开和客户端重建菜单。
     */
    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("food_fermentation_barrel"), TYPE);
    }

    /**
     * 将同一批次分为互斥的输入和输出槽，并按产量限制投料。
     *
     * @param id 两端一致的菜单同步编号
     * @param player 当前玩家背包，不能为 null
     * @param barrel 服务端桶实体，客户端传 null
     */
    public FermentationScreenHandler(int id, PlayerInventory player, PreservingBlockEntity barrel) {
        super(TYPE, id, barrel == null ? null : new FermentationInventory(barrel),
                PreservingBlockEntity::progress, entity -> entity.fermentationInput().getCount());
        addSlot(new Slot(inventory, 0, 26, 30) {
            /**
             * 只允许向尚有容量的同种原料批次补料。
             *
             * @param stack 待投原料，不能为 null
             * @return 无成品待取且能接纳该原料时为真
             */
            @Override
            public boolean canInsert(ItemStack stack) {
                return !getSlot(1).hasStack() && (!hasStack() || ItemStack.areItemsAndComponentsEqual(getStack(), stack))
                        && getMaxItemCount(stack) > getStack().getCount();
            }

            /**
             * 按单份产量反推投入上限。
             *
             * @param stack 用于查询配方的原料，不能为 null
             * @return 单批最多可放入的件数，无配方时为 0
             */
            @Override
            public int getMaxItemCount(ItemStack stack) {
                var world = player.player.getWorld();
                return world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.FERMENTING.type(),
                        new SingleStackRecipeInput(stack), world).map(entry -> {
                    ItemStack result = entry.value().getResult(world.getRegistryManager());
                    // 按单份产量向下取整，确保整批成品能放进唯一输出槽。
                    return Math.min(stack.getMaxCount(), result.getMaxCount() / result.getCount());
                }).orElse(0);
            }
        });
        addSlot(new Slot(inventory, 1, 134, 30) {
            /**
             * 保护只供领取的产物槽。
             *
             * @param stack 尝试放入的物品，不能为 null
             * @return 始终拒绝手动放入
             */
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        addPlayerSlots(player, 0);
    }

    /**
     * 限制同步值以免进度条越界。
     *
     * @return 当前进度百分比，范围为 0 到 100
     */
    public int progress() { return Math.clamp(data.get(0), 0, 100); }
    /**
     * 读取正在发酵的原料数量。
     *
     * @return 批次中的原料件数，已完成时为 0
     */
    public int amount() { return data.get(1); }

    /**
     * 快捷投料时绕过只读产物槽。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @return 原料槽编号 0
     */
    @Override
    protected int destinationSlot(ItemStack stack) { return 0; }

    /** 将同一批次映射到互斥的原料槽和成品槽。 */
    private static final class FermentationInventory extends BarrelInventory {
        /**
         * 将发酵前后的同一批物品映射到两个槽。
         *
         * @param barrel 当前操作的桶实体，不能为 null
         */
        FermentationInventory(PreservingBlockEntity barrel) { super(barrel); }

        /**
         * 将菜单槽映射到桶内物品。
         *
         * @param slot 设备槽编号，0 或 1
         * @return 对应槽位的当前物品，空槽为空栈
         */
        public ItemStack getStack(int slot) {
            return slot == 0 ? barrel.fermentationInput() : barrel.fermentationOutput();
        }

        /**
         * 将菜单槽的变更写回服务端桶实体。
         *
         * @param slot 设备槽编号，0 或 1
         * @param stack 参与操作的物品堆，可为空栈，不能为 null
         */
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
