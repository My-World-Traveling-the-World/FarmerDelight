package farmerdelight.pouch;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

import static farmerdelight.pouch.SeedPouchContents.SLOT_COUNT;

/** 与大型箱子同布局的固定容量菜单。服务端每次操作后写回袋子，不依赖关闭界面时结算。 */
public final class SeedPouchScreenHandler extends ScreenHandler {
    /** 注册在两端的种子袋菜单类型。 */
    public static final ScreenHandlerType<SeedPouchScreenHandler> TYPE =
            new ScreenHandlerType<>(SeedPouchScreenHandler::new, FeatureFlags.VANILLA_FEATURES);
    /** 切换自动拾取的按钮编号。 */
    static final int TOGGLE = 0;

    private final SimpleInventory visible = new SimpleInventory(SLOT_COUNT);
    private final Property automatic = Property.create();
    private final ItemStack pouch;
    private final int heldSlot;

    /** 在公共初始化阶段注册菜单。 */
    static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ModIdentifier.of("seed_pouch"), TYPE);
    }

    /**
     * 绑定打开时的主手槽位，将袋内库存和玩家背包放在原版箱子对应的位置。
     * @param id 本次开屏的同步编号，非负
     * @param playerInventory 玩家背包，不能为 null
     */
    public SeedPouchScreenHandler(int id, PlayerInventory playerInventory) {
        super(TYPE, id);
        heldSlot = playerInventory.selectedSlot;
        pouch = playerInventory.getStack(heldSlot);
        addProperty(automatic);
        // 箱子左上角在 (8,18)，每行九格，格距为 18 像素。
        for (int i = 0; i < SLOT_COUNT; i++) {
            addSlot(new Slot(visible, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                /**
                 * 限制手动放置、拖动及交换操作。
                 * @param stack 待放入的物品，不能为 null
                 * @return 仅允许收纳种子
                 */
                @Override
                public boolean canInsert(ItemStack stack) {
                    // 旧袋超额时只允许取物，客户端也按当前同步的袋子判断。
                    return SeedPouchContents.of(playerInventory.getStack(heldSlot)).occupied() <= SLOT_COUNT
                            && SeedPouchContents.accepts(stack);
                }
            });
        }
        // 下方先排背包三行，最后一行为快捷栏；打开的袋子必须留在原槽。
        for (int i = 0; i < 36; i++) {
            int index = (i + 9) % 36;
            int y = i < 27 ? 140 + i / 9 * 18 : 198;
            addSlot(new Slot(playerInventory, index, 8 + i % 9 * 18, y) {
                /**
                 * 阻止取走或双击收集当前袋子。
                 * @param player 操作者，不能为 null
                 * @return 非打开袋子的槽位可以取物
                 */
                @Override
                public boolean canTakeItems(PlayerEntity player) {
                    return index != heldSlot;
                }

                /**
                 * 防止交换或拖动覆盖当前袋子。
                 * @param stack 待放物品，不能为 null
                 * @return 非打开袋子的槽位可以放物
                 */
                @Override
                public boolean canInsert(ItemStack stack) {
                    return index != heldSlot;
                }
            });
        }
        reload();
    }

    /** 自动拾取或旧袋补位后，同步实际库存和开关。 */
    void reload() {
        SeedPouchContents contents = SeedPouchContents.of(pouch);
        automatic.set(contents.automatic() ? 1 : 0);
        contents.load(visible);
    }

    /**
     * 查询服务端同步的自动收集状态。
     * @return 开启自动收集时为真
     */
    boolean automatic() {
        return automatic.get() != 0;
    }

    /**
     * 防止主手更换后继续操作已经丢弃或转移的袋子。
     * @param player 菜单操作者，不能为 null
     * @return 主手仍为原袋时为真
     */
    @Override
    public boolean canUse(PlayerEntity player) {
        return pouch.getItem() instanceof SeedPouchItem && player.getMainHandStack() == pouch;
    }

    /**
     * 仅处理当前袋子的自动拾取开关。
     * @param player 发起请求的玩家，不能为 null
     * @param id 请求的按钮编号，其他值忽略
     * @return 已执行有效操作时为真
     */
    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        // 只允许仍持有原袋的玩家切换开关。
        if (id != TOGGLE || !canUse(player)) return false;
        SeedPouchContents.of(pouch).toggle(pouch);
        automatic.set(SeedPouchContents.of(pouch).automatic() ? 1 : 0);
        sendContentUpdates();
        return true;
    }

    /**
     * 保留原版分堆、拖动及双击操作，完成后将库存写回组件。
     * @param slot 槽位编号，负值由原版处理界面外操作
     * @param button 按键编号，快捷交换时为目标栏位
     * @param action 原版槽位操作，不能为 null
     * @param player 菜单操作者，不能为 null
     */
    @Override
    public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity player) {
        // 数字键可绕过目标槽的取物检查，另行锁定持袋的快捷键。
        if (action == SlotActionType.SWAP && button == heldSlot) return;
        if (!player.getWorld().isClient && !canUse(player)) return;
        super.onSlotClick(slot, button, action, player);
        // 客户端只预演槽位，组件以服务端为准。
        if (!player.getWorld().isClient) {
            SeedPouchContents before = SeedPouchContents.of(pouch);
            before.save(pouch, visible);
            // 等原版完成整次点击后再补位，防止一次 Shift 点击连续取走多个旧堆栈。
            if (before.occupied() > SLOT_COUNT) reload();
        }
    }

    /**
     * Shift 快速转移一组，双向都只转移目标库存装得下的数量。
     * @param player 操作者，不能为 null
     * @param index 菜单中的有效槽位编号，从零开始
     * @return 成功时返回转移前的副本，不能转移时返回空堆栈
     */
    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getStack();
        ItemStack before = source.copy();
        if (index < SLOT_COUNT) {
            // 背包已满时保留袋中的原堆栈。
            if (!insertItem(source, SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // 快速合并前也检查准入，避免绕开槽位对旧袋和非种子的限制。
            if (!slots.getFirst().canInsert(source) || !insertItem(source, 0, SLOT_COUNT, false)) return ItemStack.EMPTY;
        }
        if (source.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return before;
    }
}
