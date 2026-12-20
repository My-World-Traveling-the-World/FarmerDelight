package farmerdelight.processing.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.RecipeSerializer;

import java.util.List;

/**
 * 轻量预处理配方序列化器。当前使用占位编解码，完整 JSON 解析后续补齐。
 */
public class SimpleProcessingRecipeSerializer implements RecipeSerializer<SimpleProcessingRecipe> {

    private static final SimpleProcessingRecipe EMPTY = new SimpleProcessingRecipe(
            ProcessingKind.DRYING,
            List.of(),
            new ItemStack(Items.AIR),
            200
    );

    @Override
    public MapCodec<SimpleProcessingRecipe> codec() {
        return MapCodec.unit(EMPTY);
    }

    @Override
    public PacketCodec<RegistryByteBuf, SimpleProcessingRecipe> packetCodec() {
        return PacketCodec.unit(EMPTY);
    }
}
