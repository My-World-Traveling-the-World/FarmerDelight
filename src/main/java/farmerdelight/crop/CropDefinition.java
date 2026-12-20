package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;

import java.util.function.Supplier;

/**
 * 作物定义：只记录注册与数据生成需要的身份信息。
 * 生长与收获不在这里另做规则，一律走原版作物逻辑。
 *
 * @param id        作物 ID
 * @param category  分类
 * @param cropBlock 作物方块
 * @param seedItem  种子物品
 * @param fruitItem 果实物品
 */
public record CropDefinition(
        Identifier id,
        CropCategory category,
        Supplier<Block> cropBlock,
        Supplier<Item> seedItem,
        Supplier<Item> fruitItem
) {
}
