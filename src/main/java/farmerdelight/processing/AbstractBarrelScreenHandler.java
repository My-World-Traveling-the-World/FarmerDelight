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
    /** 设备槽占据菜单前两个位置，后续槽位属于玩家背包。 */
    private static final int DEVICE_SLOTS = 2;
    protected final Inventory inventory;
    protected final PropertyDelegate data;

    /**
     * 按相同属性顺序建立服务端库存与客户端镜像。
     *
     * @param type 与注册项一致的类型，不能为 null
     * @param id 两端一致的菜单同步编号
     * @param serverInventory 服务端库存，客户端传 null
     * @param properties 按同步索引排列的属性读取器，各项均不能为 null
     */
    @SafeVarargs
    protected AbstractBarrelScreenHandler(ScreenHandlerType<?> type, int id, BarrelInventory serverInventory,
                                          ToIntFunction<PreservingBlockEntity>... properties) {
        super(type, id);
        // 客户端仅接收槽位与属性快照，服务端从同一桶实体读取实时值。
        inventory = serverInventory == null ? new SimpleInventory(DEVICE_SLOTS) : serverInventory;
        data = serverInventory == null ? new ArrayPropertyDelegate(properties.length) : new PropertyDelegate() {
            /**
             * 读取服务器当前值，供菜单检测变化。
             *
             * @param index 属性下标，从 0 到属性数减 1
             * @return 对应读取器从桶实体取得的整数值
             */
            public int get(int index) { return properties[index].applyAsInt(serverInventory.barrel); }
            /**
             * 忽略反向写入，桶实体是服务端属性的唯一来源。
             *
             * @param index 同步属性下标，从 0 开始
             * @param value 请求写入的整数值
             */
            public void set(int index, int value) {}
            /**
             * 确定两端需要同步的字段数量。
             *
             * @return 构造菜单时传入的属性读取器数
             */
            public int size() { return properties.length; }
        };
        addProperties(data);
    }

    /**
     * 在两个设备槽之后依次追加背包和快捷栏。
     *
     * @param player 当前玩家背包，不能为 null
     * @param offsetY 背包相对标准布局的垂直偏移，单位为像素
     */
    protected final void addPlayerSlots(PlayerInventory player, int offsetY) {
        // 背包索引 0 到 8 留给快捷栏，主背包按每行 9 格、间距 18 像素布局。
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 84 + offsetY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(player, col, 8 + col * 18, 142 + offsetY));
        }
    }

    /**
     * 委托库存检查菜单是否仍然有效。
     *
     * @param player 发起操作的玩家，不能为 null
     * @return 玩家能否继续使用此设备
     */
    @Override
    public final boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }

    /**
     * 根据物品选择快捷移入的设备槽。
     *
     * @param stack 参与操作的物品堆，可为空栈，不能为 null
     * @return 目标槽编号，0 或 1
     */
    protected abstract int destinationSlot(ItemStack stack);

    /**
     * 在设备与玩家背包之间快捷移动，遵守槽位的取放限制。
     *
     * @param player 发起操作的玩家，不能为 null
     * @param index 菜单中的有效槽位下标，从 0 开始
     * @return 移动前的物品副本，无法移动时为空栈
     */
    @Override
    public final ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        // 从设备取出时反向填充玩家栏位，优先送到快捷栏。
        if (index < DEVICE_SLOTS) {
            if (!insertItem(stack, DEVICE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // 从背包移入时只尝试指定设备槽，避免绕过瓶槽或产物槽限制。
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

    /** 直接访问桶实体，确保多人同时打开菜单时共享同一批次。 */
    protected abstract static class BarrelInventory implements Inventory {
        protected final PreservingBlockEntity barrel;

        /**
         * 将菜单操作直接映射到服务端桶实体。
         *
         * @param barrel 当前操作的桶实体，不能为 null
         */
        protected BarrelInventory(PreservingBlockEntity barrel) {
            this.barrel = barrel;
        }

        /**
         * 获取已绑定桶实体的世界。
         *
         * @return 处理库存变更的服务端世界
         */
        protected ServerWorld server() { return (ServerWorld) barrel.getWorld(); }
        /**
         * 确定设备占用的槽位数。
         *
         * @return 不含玩家背包的设备槽数量
         */
        public int size() { return DEVICE_SLOTS; }
        /**
         * 检查输入和输出槽。
         *
         * @return 两个槽是否均为空
         */
        public boolean isEmpty() { return getStack(0).isEmpty() && getStack(1).isEmpty(); }

        /**
         * 从指定槽取走物品并通知库存更新。
         *
         * @param slot 设备槽编号，0 或 1
         * @param amount 最多取出的件数，须为正
         * @return 实际取出的物品，无法取出时为空栈
         */
        public ItemStack removeStack(int slot, int amount) {
            ItemStack stack = getStack(slot);
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack result = stack.split(amount);
            if (stack.isEmpty()) setStack(slot, ItemStack.EMPTY);
            else markDirty();
            return result;
        }

        /**
         * 从指定槽取走物品并通知库存更新。
         *
         * @param slot 设备槽编号，0 或 1
         * @return 实际取出的物品，无法取出时为空栈
         */
        public ItemStack removeStack(int slot) { return removeStack(slot, Integer.MAX_VALUE); }
        /**
         * 保存库存变更并通知跟踪区块的客户端。
         */
        public void markDirty() {
            barrel.markDirty();
            server().getChunkManager().markForUpdate(barrel.getPos());
        }
        /**
         * 通过各槽的取出规则清理库存。
         */
        public void clear() { removeStack(0); removeStack(1); }
        /**
         * 校验桶实体和玩家距离。
         *
         * @param player 发起操作的玩家，不能为 null
         * @return 玩家是否仍可操作该库存
         */
        public boolean canPlayerUse(PlayerEntity player) { return Inventory.canPlayerUse(barrel, player); }
    }
}
