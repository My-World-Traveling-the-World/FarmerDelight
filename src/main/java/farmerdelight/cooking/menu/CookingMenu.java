package farmerdelight.cooking.menu;

import farmerdelight.core.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * 烹饪菜单：加热设备共用同一套槽位布局。
 */
public class CookingMenu extends ScreenHandler {

    private final Inventory inventory;

    /**
     * 客户端构造：使用空物品栏占位。
     *
     * @param syncId          同步 ID
     * @param playerInventory 玩家物品栏，不能为 null
     */
    public CookingMenu(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(4));
    }

    /**
     * 服务端构造。
     *
     * @param syncId          同步 ID
     * @param playerInventory 玩家物品栏，不能为 null
     * @param inventory       设备物品栏，不能为 null
     */
    public CookingMenu(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(ModScreenHandlers.COOKING, syncId);
        this.inventory = inventory;
        checkSize(inventory, 4);
        inventory.onOpen(playerInventory.player);
        addSlot(new Slot(inventory, 0, 44, 17));
        addSlot(new Slot(inventory, 1, 62, 17));
        addSlot(new Slot(inventory, 2, 80, 17));
        addSlot(new Slot(inventory, 3, 116, 35));
        addPlayerSlots(playerInventory);
    }

    private void addPlayerSlots(PlayerInventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }
}
