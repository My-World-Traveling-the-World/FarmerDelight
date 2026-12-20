package farmerdelight.processing.base;

import farmerdelight.processing.recipe.HarvestRecipe;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;

/**
 * 定时配方方块实体：在基类之上强调“匹配配方 → 计时 → 完成”的流程。
 */
public abstract class TimedRecipeBlockEntity extends BaseProcessingBlockEntity {

    protected TimedRecipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected TimedRecipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int inventorySize) {
        super(type, pos, state, inventorySize);
    }

    /**
     * 读取当前配方时长；没有配方时返回 0。
     *
     * @return 加工时长，单位 tick
     */
    protected int getRecipeDuration() {
        HarvestRecipe recipe = findCurrentRecipe();
        return recipe == null ? 0 : recipe.processingTime();
    }

    /**
     * 当前输入是否仍匹配已开始的配方。
     *
     * @return 仍匹配时返回 true
     */
    protected boolean matchesCurrentRecipe() {
        return findCurrentRecipe() != null;
    }
}
