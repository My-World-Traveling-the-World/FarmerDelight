package farmerdelight.crop;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;

public record CropDefinition(Identifier id, Block cropBlock, Item seeds, Item fruit) {
}
