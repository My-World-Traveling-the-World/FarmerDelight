package farmerdelight.processing;

import com.mojang.serialization.MapCodec;
import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

/**
 * 复用无序合成的数据格式和匹配算法，独立类型让工作台无法绕过点火。
 * @param blend 含玻璃瓶在内的完整配方，不能为 null
 */
public record CoffeeRecipe(ShapelessRecipe blend) implements Recipe<CraftingRecipeInput> {
    /** 咖啡机独占的配方索引。 */
    public static final RecipeType<CoffeeRecipe> TYPE = new RecipeType<>() {};
    /** 客户端菜单与服务端使用相同的配方内容。 */
    private static final RecipeSerializer<CoffeeRecipe> SERIALIZER = new RecipeSerializer<>() {
        /** @return 数据包中咖啡配方的读写规则 */
        @Override public MapCodec<CoffeeRecipe> codec() {
            return SHAPELESS.codec().xmap(CoffeeRecipe::new, CoffeeRecipe::blend);
        }

        /** @return 同步到客户端的配方编解码器 */
        @Override public PacketCodec<RegistryByteBuf, CoffeeRecipe> packetCodec() {
            return SHAPELESS.packetCodec().xmap(CoffeeRecipe::new, CoffeeRecipe::blend);
        }
    };

    /** 在加载数据包之前登记配方类型和序列化器。 */
    public static void register() {
        var id = ModIdentifier.of("coffee_machine");
        Registry.register(Registries.RECIPE_TYPE, id, TYPE);
        Registry.register(Registries.RECIPE_SERIALIZER, id, SERIALIZER);
    }

    /**
     * 每个非空格只计一份，同种食材可分格。
     * @param input 当前投料快照，不能为 null
     * @param world 设备所在世界，不能为 null
     * @return 是否恰好匹配全部用料
     */
    @Override public boolean matches(CraftingRecipeInput input, World world) {
        return blend.matches(input, world);
    }

    /**
     * 生成可安全放入出杯槽的独立成品。
     * @param input 已匹配的原料，不能为 null
     * @param registries 世界注册表，不能为 null
     * @return 本次制作的饮品副本
     */
    @Override public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        return blend.craft(input, registries);
    }

    /**
     * 检查投料空间。
     * @param width 正整数列数
     * @param height 正整数行数
     * @return 空间能否容纳该配方
     */
    @Override public boolean fits(int width, int height) { return blend.fits(width, height); }

    /**
     * 展示菜单中的成品。
     * @param registries 世界注册表，不能为 null
     * @return 只读的成品样本
     */
    @Override public ItemStack getResult(RegistryWrapper.WrapperLookup registries) {
        return blend.getResult(registries);
    }

    /** @return 菜单提示使用的原料列表 */
    @Override public DefaultedList<Ingredient> getIngredients() { return blend.getIngredients(); }

    /** @return 咖啡机数据格式 */
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }

    /** @return 咖啡机专用类型 */
    @Override public RecipeType<?> getType() { return TYPE; }
}
