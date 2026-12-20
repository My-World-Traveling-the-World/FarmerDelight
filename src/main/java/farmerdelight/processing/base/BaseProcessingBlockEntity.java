package farmerdelight.processing.base;

import farmerdelight.processing.recipe.HarvestRecipe;
import farmerdelight.processing.recipe.HarvestRecipeInput;
import farmerdelight.processing.recipe.RecipeInputFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.inventory.Inventories;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 加工方块实体基类：统一物品栏、进度、NBT、掉落与服务端 tick。
 */
public abstract class BaseProcessingBlockEntity extends BlockEntity {

    /** 默认加工槽位数：若干输入 + 1 个输出 */
    public static final int DEFAULT_INVENTORY_SIZE = 4;

    protected final ProcessingInventory inventory;
    protected final ProcessingProgress progress = new ProcessingProgress();

    protected BaseProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, DEFAULT_INVENTORY_SIZE);
    }

    protected BaseProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int inventorySize) {
        super(type, pos, state);
        this.inventory = new ProcessingInventory(inventorySize);
        this.inventory.addListener(changed -> markDirty());
    }

    /**
     * @return 设备物品栏
     */
    public ProcessingInventory getInventory() {
        return inventory;
    }

    /**
     * @return 当前加工进度
     */
    public ProcessingProgress getProgress() {
        return progress;
    }

    /**
     * 服务端每 tick 调用。子类可在推进前后补充热源、通风等条件。
     *
     * @param world 世界，不能为 null
     * @param pos   位置，不能为 null
     * @param state 方块状态，不能为 null
     */
    public void tick(World world, BlockPos pos, BlockState state) {
        if (!canProcess()) {
            resetProgress();
            return;
        }
        HarvestRecipe recipe = findCurrentRecipe();
        if (recipe == null) {
            resetProgress();
            return;
        }
        if (progress.getTotalProcessTicks() <= 0) {
            progress.start(recipe.processingTime());
        }
        if (progress.advance()) {
            onProcessComplete(recipe);
            resetProgress();
        }
        markDirty();
    }

    /**
     * 当前是否满足开始加工的最低条件。
     *
     * @return 默认真，子类可要求热源或通风
     */
    protected boolean canProcess() {
        return findCurrentRecipe() != null && inventory.canAcceptResult(findCurrentRecipe().resultItem());
    }

    /**
     * 查找当前输入对应的配方。基类默认找不到，由具体设备查询自己的配方类型。
     *
     * @return 匹配配方；没有则返回 null
     */
    protected HarvestRecipe findCurrentRecipe() {
        return null;
    }

    /**
     * 构造当前输入快照。
     *
     * @return 配方输入
     */
    protected HarvestRecipeInput createRecipeInput() {
        return RecipeInputFactory.fromInventory(inventory);
    }

    /**
     * 配方完成后写入输出并消耗输入。基类只把产物放入输出槽。
     *
     * @param recipe 已完成的配方，不能为 null
     */
    protected void onProcessComplete(HarvestRecipe recipe) {
        int outputSlot = inventory.getOutputSlot();
        ItemStackMerger.mergeIntoSlot(inventory, outputSlot, recipe.resultItem());
    }

    /**
     * 重置进度。
     */
    protected void resetProgress() {
        progress.reset();
    }

    /**
     * 把内容同步到客户端。当前标记脏数据，具体数据包后续接入。
     */
    protected void syncToClient() {
        if (world != null && !world.isClient) {
            markDirty();
        }
    }

    /**
     * 方块被破坏时掉落物品栏内容。
     *
     * @param world 世界，不能为 null
     * @param pos   位置，不能为 null
     */
    public void dropInventory(World world, BlockPos pos) {
        ItemScatterer.spawn(world, pos, inventory);
        inventory.clear();
    }

    /**
     * @return 比较器输出，按填充程度估算
     */
    public int getComparatorOutput() {
        return net.minecraft.screen.ScreenHandler.calculateComparatorOutput(inventory);
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        Inventories.writeNbt(nbt, inventory.getHeldStacks(), registryLookup);
        nbt.putInt("progress", progress.getProgressTicks());
        nbt.putInt("total_process_time", progress.getTotalProcessTicks());
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        Inventories.readNbt(nbt, inventory.getHeldStacks(), registryLookup);
        progress.restore(nbt.getInt("progress"), nbt.getInt("total_process_time"));
    }

    /**
     * 输出槽合并辅助，避免基类直接依赖 util 包中的插入细节。
     */
    private static final class ItemStackMerger {
        private ItemStackMerger() {
        }

        private static void mergeIntoSlot(ProcessingInventory inventory, int slot, net.minecraft.item.ItemStack result) {
            net.minecraft.item.ItemStack output = inventory.getStack(slot);
            if (output.isEmpty()) {
                inventory.setStack(slot, result);
                return;
            }
            output.increment(result.getCount());
        }
    }
}
