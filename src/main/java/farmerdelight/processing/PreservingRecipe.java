package farmerdelight.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.AbstractCookingRecipe;
import net.minecraft.recipe.CookingRecipeSerializer;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.book.CookingRecipeCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** 单食材加工配方，沿用原版烹饪匹配和网络同步，允许数据包指定每批产物的份数。 */
public final class PreservingRecipe extends AbstractCookingRecipe {
    /** 将每种加工方式绑定到独立的配方类型、序列化器和设备。同一原料在不同设备上可以有不同产物。 */
    public enum Method {
        /** 风干，默认 600 游戏刻（30 秒）。 */
        DRYING("drying", 600),
        /** 酿酒，完成后存入桶内等待装瓶。 */
        BREWING("brewing", 1200),
        /** 食品发酵，默认 1200 游戏刻（60 秒）。 */
        FERMENTING("fermenting", 1200),
        /** 隔水蒸，默认 400 游戏刻（20 秒）。 */
        STEAMING("steaming", 400),
        /** 自动熏制，默认 600 游戏刻（30 秒）。 */
        SMOKE_CURING("smoke_curing", 600),
        /** 制冷，默认 100 游戏刻。投入后自动完成，不再要求重复搅拌。 */
        CHURNING("churning", 100),
        /** 榨油，默认 60 游戏刻。投入后自动完成，不再要求重复下压。 */
        PRESSING("pressing", 60),
        /** 磨豆，默认 40 游戏刻（2 秒），增加时摇柄旋转更久。 */
        GRINDING("grinding", 40);

        private final Identifier id;

        /**
         * 为配方分类提供稳定的注册标识。
         *
         * @return 加工方式与序列化器共用的资源 ID
         */
        public Identifier id() {
            return id;
        }

        private final RecipeType<PreservingRecipe> type = new RecipeType<>() {
            /**
             * 用注册 ID 标识配方类型，便于区分不同设备的匹配结果。
             *
             * @return 包含命名空间的加工方式 ID
             */
            @Override public String toString() { return id.toString(); }
        };
        private final CookingRecipeSerializer<PreservingRecipe> serializer;

        /**
         * 获取投料和悬停提示共用的配方查询类型。
         *
         * @return 仅匹配当前加工方式的配方类型
         */
        public RecipeType<PreservingRecipe> type() {
            return type;
        }

        /**
         * 按需查找加工设备，避免枚举初始化时就触发设备注册。
         *
         * @return 当前加工方式对应的设备方块
         */
        public PreservingBlock station() {
            // 创造栏和食材提示共用这组对应关系，保证展示的设备与配方类型一致。
            return switch (this) {
                case DRYING -> ModBlocks.DRYING_RACK;
                case BREWING -> ModBlocks.FERMENTATION_BARREL;
                case FERMENTING -> ModBlocks.FOOD_FERMENTATION_BARREL;
                case STEAMING -> ModBlocks.BAMBOO_STEAMER;
                case SMOKE_CURING -> ModBlocks.SMOKEHOUSE;
                case CHURNING -> ModBlocks.ICE_CHURN;
                case PRESSING -> ModBlocks.OIL_PRESS;
                case GRINDING -> ModBlocks.COFFEE_GRINDER;
            };
        }

        /**
         * 为加工方式指定数据包省略 {@code cookingtime} 时的默认工作量。
         *
         * @param path 配方类型与序列化器共用的资源路径，不能为 null
         * @param ticks 默认工作量，单位为游戏刻，必须为正；越大则等待越久
         */
        Method(String path, int ticks) {
            id = ModIdentifier.of(path);
            serializer = new BatchSerializer(this, ticks);
        }
    }

    /** 原版烹饪的网络包保留数量，但 JSON 解码忽略数量；这里只替换 JSON 编解码器以保留 {@code result.count}。 */
    private static final class BatchSerializer extends CookingRecipeSerializer<PreservingRecipe> {
        private final MapCodec<PreservingRecipe> codec;

        /**
         * 让数据包加载和网络同步构造的配方归属同一种加工方式。
         *
         * @param method 该序列化器服务的加工方式，不能为 null
         * @param ticks 未指定加工时长时使用的正整数游戏刻数
         */
        BatchSerializer(Method method, int ticks) {
            super((group, category, input, result, xp, time) ->
                    new PreservingRecipe(method, group, category, input, result, xp, time), ticks);
            codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(PreservingRecipe::getGroup),
                    CookingRecipeCategory.CODEC.optionalFieldOf("category", CookingRecipeCategory.MISC)
                            .forGetter(PreservingRecipe::getCategory),
                    Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
                    ItemStack.VALIDATED_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                    Codec.FLOAT.optionalFieldOf("experience", 0F).forGetter(PreservingRecipe::getExperience),
                    Codec.INT.optionalFieldOf("cookingtime", ticks).forGetter(PreservingRecipe::getCookingTime)
            ).apply(instance, (group, category, input, result, xp, time) ->
                    new PreservingRecipe(method, group, category, input, result, xp, time)));
        }

        /**
         * 提供支持多份产物的数据包格式。
         *
         * @return 保留产物数量并校验物品栈的配方编解码器
         */
        @Override public MapCodec<PreservingRecipe> codec() { return codec; }
    }

    private final Method method;

    /**
     * 创建一次投料对应的配方，保留原版烹饪格式中的分组、分类和经验字段。
     *
     * @param method 适用的加工方式，不能为 null
     * @param group 配方分组，允许空字符串，不能为 null
     * @param category 烹饪分类，不能为 null
     * @param input 单份原料的匹配条件，不能为 null 或空配料
     * @param result 整批产物，不能为 null 或空栈
     * @param experience 配方记录的经验值，设备不会据此发放经验
     * @param ticks 每批工作量，单位为游戏刻，小于 1 时按 1 处理
     */
    private PreservingRecipe(Method method, String group, CookingRecipeCategory category,
                             Ingredient input, ItemStack result, float experience, int ticks) {
        // 至少保留一刻工作量，避免零时长配方在投料时就请求立即调度。
        super(method.type, group, category, input, result, experience, Math.max(1, ticks));
        this.method = method;
    }

    /**
     * 供 JEI 和提示界面查询原料。
     *
     * @return 匹配单份输入的配料条件
     */
    public Ingredient ingredient() {
        return ingredient;
    }

    /**
     * 为配方展示复制产物，避免修改配方模板。
     *
     * @return 配方定义的整批产物副本
     */
    public ItemStack resultStack() {
        return result.copy();
    }

    /**
     * 查找 JEI 展示用的工作方块。
     *
     * @return 当前加工方式对应的设备
     */
    public PreservingBlock station() {
        return method.station();
    }

    /** 在数据包加载前调用一次，为每种加工方式用相同的 ID 成对注册配方类型和序列化器。 */
    public static void register() {
        for (Method method : Method.values()) {
            Registry.register(Registries.RECIPE_TYPE, method.id, method.type);
            Registry.register(Registries.RECIPE_SERIALIZER, method.id, method.serializer);
        }
    }

    /**
     * 限定本配方参与匹配的设备。
     *
     * @return 所属加工方式的配方类型
     */
    @Override public RecipeType<PreservingRecipe> getType() { return method.type; }
    /**
     * 指定此配方的数据包读取与网络同步方式。
     *
     * @return 所属加工方式的批次序列化器
     */
    @Override public RecipeSerializer<?> getSerializer() { return method.serializer; }
    /**
     * 加工说明由食材悬停提示提供，不向原版配方书添加条目。
     *
     * @return 始终为 true，表示原版配方书忽略本配方
     */
    @Override public boolean isIgnoredInRecipeBook() { return true; }
}
