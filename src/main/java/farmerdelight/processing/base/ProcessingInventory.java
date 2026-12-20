package farmerdelight.processing.base;

import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;

/**
 * 加工设备物品栏：在 SimpleInventory 上补充输入/输出槽位约定。
 */
public class ProcessingInventory extends SimpleInventory {

    /** 默认输入槽 */
    public static final int INPUT_SLOT = 0;
    /** 默认输出槽，位于末尾 */
    private final int outputSlot;

    /**
     * @param size 槽位数量，必须大于 1
     */
    public ProcessingInventory(int size) {
        super(size);
        this.outputSlot = size - 1;
    }

    /**
     * @return 输出槽索引
     */
    public int getOutputSlot() {
        return outputSlot;
    }

    /**
     * 判断输出槽是否还能放入产物。
     *
     * @param result 产物，不能为 null
     * @return 输出槽为空或可继续堆叠时返回 true
     */
    public boolean canAcceptResult(ItemStack result) {
        ItemStack output = getStack(outputSlot);
        if (output.isEmpty()) {
            return true;
        }
        return ItemStack.areItemsAndComponentsEqual(output, result)
                && output.getCount() + result.getCount() <= output.getMaxCount();
    }
}
