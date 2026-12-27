package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.state.property.Properties;
import net.minecraft.inventory.Inventory;

import static farmerdelight.processing.CoffeeMachineBlockEntity.*;

/** 同步机器共享库存和萃取进度，客户端仅保留镜像。 */
public final class CoffeeMachineScreenHandler extends ScreenHandler {
    /** 双端共用的咖啡机菜单类型。 */
    public static final ScreenHandlerType<CoffeeMachineScreenHandler> TYPE = new ScreenHandlerType<>(
            (id, player) -> new CoffeeMachineScreenHandler(id, player, null), FeatureFlags.VANILLA_FEATURES);
    private final CoffeeMachineBlockEntity machine;
    private final ArrayPropertyDelegate progress;

    /** 注册服务端与客户端共用的菜单。 */
    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("coffee_machine"), TYPE);
    }

    /**
     * 绑定设备位置并建立原料、成品和背包槽位。
     * @param id 菜单同步编号
     * @param player 操作者背包，不能为 null
     * @param machine 服务端方块实体，客户端传 null
     */
    public CoffeeMachineScreenHandler(int id, PlayerInventory player, CoffeeMachineBlockEntity machine) {
        super(TYPE, id);
        this.machine = machine;
        // 客户端没有服务端的实体库存，只接收同步快照。
        var inventory = machine == null ? new SimpleInventory(SIZE) : machine.inventory;
        progress = machine == null ? new ArrayPropertyDelegate(1) : machine.progress;
        addProperties(progress);
        // 两排各三格，对应 JEI 无序投料区域。
        for (int index = 0; index < INPUTS; index++) {
            addSlot(new Slot(inventory, index, 19 + index % 3 * 18, 20 + index / 3 * 18));
        }
        // 右侧仅保留一个对准进度条的成品槽，空容器直接从机身送出。
        addSlot(new Slot(inventory, DRINK, 137, 23) {
            /**
             * 成品槽仅允许机器写入。
             * @param stack 待放物品，不能为 null
             * @return 始终禁止手动放入
             */
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        // 背包与快捷栏沿用标准容器坐标。
        for (int index = 0; index < 27; index++) {
            addSlot(new Slot(player, index + 9, 8 + index % 9 * 18, 84 + index / 9 * 18));
        }
        for (int index = 0; index < 9; index++) addSlot(new Slot(player, index, 8 + index * 18, 142));
    }

    /**
     * 检查方块、距离和炉火，客户端等待服务端关闭通知。
     * @param player 使用者，不能为 null
     * @return 是否仍能操作
     */
    @Override public boolean canUse(PlayerEntity player) {
        return machine == null || Inventory.canPlayerUse(machine, player)
                && machine.getCachedState().isOf(ModBlocks.COFFEE_MACHINE)
                && machine.getCachedState().get(Properties.LIT);
    }

    /** @return 当前一杯已经萃取的游戏刻数，空闲为零 */
    int brewTicks() { return progress.get(0); }

    /**
     * 快捷移入仅指向原料区，成品和余料均可快捷取回。
     * @param player 操作者，不能为 null
     * @param index 有效菜单槽下标，从 0 起
     * @return 移动前的物品副本，失败为空栈
     */
    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack before = stack.copy();
        // 从机器取出时优先填快捷栏。
        boolean moved = index < SIZE ? insertItem(stack, SIZE, slots.size(), true)
                : insertItem(stack, 0, INPUTS, false);
        if (!moved) return ItemStack.EMPTY;
        slot.setStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        slot.onTakeItem(player, stack);
        return before;
    }
}
