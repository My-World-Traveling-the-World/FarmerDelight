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

/** 同步酿酒原料、龙头瓶槽和独立储酒区的菜单。 */
public final class BarrelScreenHandler extends AbstractBarrelScreenHandler {
    /** 酿酒桶菜单的两端注册类型。 */
    public static final ScreenHandlerType<BarrelScreenHandler> TYPE =
            new ScreenHandlerType<>((id, inv) -> new BarrelScreenHandler(id, inv, null), FeatureFlags.VANILLA_FEATURES);

    /**
     * 注册菜单类型，供服务端打开和客户端重建菜单。
     */
    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("fermentation_barrel"), TYPE);
    }

    /** 储酒区额外占用的高度，单位为像素，增大时背包整体下移。 */
    static final int STORAGE_HEIGHT = 32;

    /**
     * 绑定酿造原料和瓶槽，按顺序同步状态、进度、余量与酒的物品编号。
     *
     * @param id 两端一致的菜单同步编号
     * @param player 当前玩家背包，不能为 null
     * @param barrel 服务端桶实体，客户端传 null
     */
    public BarrelScreenHandler(int id, PlayerInventory player, PreservingBlockEntity barrel) {
        super(TYPE, id, barrel == null ? null : new BrewingInventory(barrel),
                PreservingBlockEntity::status, PreservingBlockEntity::progress,
                entity -> entity.wine().getCount(), entity -> Item.getRawId(entity.wine().getItem()));
        addSlot(new Slot(inventory, 0, 26, 30) {
            /**
             * 限制单次投料，避免把多份原料当作一次酿造。
             *
             * @return 每批最多一件原料
             */
            @Override public int getMaxItemCount() { return 1; }
            /**
             * 检查配方和剩余储酒空间。
             *
             * @param stack 待投原料，不能为 null
             * @return 原料槽空闲且整批饮品可入桶时为真
             */
            @Override public boolean canInsert(ItemStack stack) {
                var world = player.player.getWorld();
                if (hasStack()) return false;
                // 客户端按同步快照预判，服务端按真实库存复核品种与容量。
                ItemStack stored = barrel == null ? wine() : barrel.wine();
                return world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.BREWING.type(),
                        new SingleStackRecipeInput(stack), world).filter(entry -> PreservingBlockEntity.fits(
                        stored, entry.value().getResult(world.getRegistryManager()))).isPresent();
            }
        });
        addSlot(new Slot(inventory, 1, 134, 30) {
            /**
             * 龙头下同时只能放置一个容器。
             *
             * @return 瓶槽容量为一个瓶子
             */
            @Override public int getMaxItemCount() { return 1; }
            /**
             * 限制灌装容器。
             *
             * @param stack 待放容器，不能为 null
             * @return 瓶槽空闲且放入玻璃瓶时为真
             */
            @Override public boolean canInsert(ItemStack stack) { return !hasStack() && stack.isOf(Items.GLASS_BOTTLE); }
            /**
             * 灌装完成前禁止取瓶。
             *
             * @param player 试图取瓶的玩家，不能为 null
             * @return 当前是否允许取走瓶槽物品
             */
            @Override public boolean canTakeItems(PlayerEntity player) { return status() != 3; }
        });
        addPlayerSlots(player, STORAGE_HEIGHT);
    }

    /**
     * 读取储酒区的余量。
     *
     * @return 尚未装瓶的份数
     */
    public int amount() { return data.get(2); }
    /**
     * 根据同步编号重建界面展示用的酒。
     *
     * @return 用于显示名称和份数的物品，空桶为空栈
     */
    ItemStack wine() {
        // 同步属性按有符号短整型传递，保留低 16 位还原物品编号。
        return amount() == 0 ? ItemStack.EMPTY : new ItemStack(Item.byRawId(data.get(3) & 0xffff), amount());
    }

    /**
     * 读取服务端选择的显示状态。
     *
     * @return 与桶界面翻译键后缀对应的状态码
     */
    int status() { return data.get(0); }
    /**
     * 限制同步值以免进度条越界。
     *
     * @return 当前进度百分比，范围为 0 到 100
     */
    int progress() { return Math.clamp(data.get(1), 0, 100); }

    /**
     * 将空瓶与酿造原料分开投放。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @return 玻璃瓶进入槽 1，其余交给原料槽 0 校验
     */
    @Override
    protected int destinationSlot(ItemStack stack) {
        return stack.isOf(Items.GLASS_BOTTLE) ? 1 : 0;
    }

    /** 将菜单取放操作转交给桶实体，灌装期间保护瓶槽。 */
    private static final class BrewingInventory extends BarrelInventory {
        /**
         * 将原料槽和瓶槽关联到同一酿酒桶。
         *
         * @param barrel 当前操作的桶实体，不能为 null
         */
        BrewingInventory(PreservingBlockEntity barrel) { super(barrel); }

        /**
         * 将菜单槽映射到桶内物品。
         *
         * @param slot 设备槽编号，0 或 1
         * @return 对应槽位的当前物品，空槽为空栈
         */
        public ItemStack getStack(int slot) {
            return slot == 1 ? barrel.bottle() : barrel.displayStack(0);
        }

        /**
         * 灌装期间锁定瓶槽，避免中途取走容器。
         *
         * @param slot 设备槽编号，0 或 1
         * @param amount 最多取出的件数，须为正
         * @return 实际取出的物品，槽位锁定时为空栈
         */
        @Override
        public ItemStack removeStack(int slot, int amount) {
            // 直接操作库存也要遵守灌装锁，防止计时结束前取走瓶子。
            if (slot == 1 && barrel.pourEnd() != 0) return ItemStack.EMPTY;
            return super.removeStack(slot, amount);
        }

        /**
         * 将菜单槽的变更写回服务端桶实体。
         *
         * @param slot 设备槽编号，0 或 1
         * @param stack 参与操作的物品堆，可为空栈，不能为 null
         */
        public void setStack(int slot, ItemStack stack) {
            if (slot == 1) barrel.setBottle(server(), stack);
            else barrel.setIngredient(server(), PreservingRecipe.Method.BREWING, stack);
        }
    }
}
