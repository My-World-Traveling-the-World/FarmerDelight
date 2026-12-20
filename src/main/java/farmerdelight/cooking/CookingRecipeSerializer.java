package farmerdelight.cooking;

import com.mojang.serialization.MapCodec;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.RecipeSerializer;

import java.util.List;

/**
 * 烹饪配方序列化器。当前使用占位编解码。
 */
public class CookingRecipeSerializer implements RecipeSerializer<CookingRecipe> {

    private static final CookingRecipe EMPTY = new CookingRecipe(
            CookingStation.WOK,
            List.of(),
            List.of(),
            new ItemStack(Items.AIR),
            ItemStack.EMPTY,
            200
    );

    @Override
    public MapCodec<CookingRecipe> codec() {
        return MapCodec.unit(EMPTY);
    }

    @Override
    public PacketCodec<RegistryByteBuf, CookingRecipe> packetCodec() {
        return PacketCodec.unit(EMPTY);
    }
}
