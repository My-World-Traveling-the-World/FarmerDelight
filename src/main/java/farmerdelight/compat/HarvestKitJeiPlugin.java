package farmerdelight.compat;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.processing.CoffeeMachineBlockEntity;
import farmerdelight.processing.CoffeeMachineScreen;
import farmerdelight.processing.CoffeeMachineScreenHandler;
import farmerdelight.processing.CoffeeRecipe;
import farmerdelight.processing.PreservingRecipe.Method;
import farmerdelight.processing.PreservingRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.MinecraftClient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.EnumMap;

/** 将单原料设备和咖啡机的加工配方按设备分类展示在 JEI 中。 */
public final class HarvestKitJeiPlugin implements IModPlugin {
    /** 咖啡机独立分类，按服务端同步的无序配方建立索引。 */
    private static final RecipeType<RecipeEntry<CoffeeRecipe>> COFFEE =
            RecipeType.createRecipeHolderType(Identifier.of("harvestkit", "coffee_machine"));
    /** 供 JEI 识别插件的固定 ID。 */
    private static final Identifier UID = Identifier.of("harvestkit", "jei_plugin");
    private final EnumMap<Method, RecipeType<RecipeEntry<PreservingRecipe>>> types = new EnumMap<>(Method.class);

    /**
     * 为每种加工方式建立独立的 JEI 分类，避免同一配方类下的设备互相混用。
     */
    public HarvestKitJeiPlugin() {
        for (Method method : Method.values()) {
            types.put(method, RecipeType.createRecipeHolderType(method.id()));
        }
    }

    /**
     * 标识丰饶的 JEI 插件。
     *
     * @return 插件在 JEI 中的唯一资源标识
     */
    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    /**
     * 按加工方式注册使用统一布局的配方页。
     *
     * @param registration JEI 当前注册阶段的接收器，不能为 null
     */
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new CoffeeCategory(gui));
        types.forEach((method, type) -> registration.addRecipeCategories(new ProcessingCategory(method, type, gui)));
    }

    /**
     * 从客户端世界加载已同步的配方，尚未进入世界时跳过。
     *
     * @param registration JEI 当前注册阶段的接收器，不能为 null
     */
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var world = MinecraftClient.getInstance().world;
        // 尚未连接世界时没有服务端同步的配方，暂不填充分类。
        if (world == null) return;
        // JEI 用配方条目的 ID 创建和恢复收藏，不能只传去掉 ID 的配方内容。
        registration.addRecipes(COFFEE, world.getRecipeManager().listAllOfType(CoffeeRecipe.TYPE));
        types.forEach((method, type) ->
                registration.addRecipes(type, world.getRecipeManager().listAllOfType(method.type())));
    }

    /**
     * 关联设备物品，使玩家能从设备查询对应配方。
     *
     * @param registration JEI 当前注册阶段的接收器，不能为 null
     */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModBlocks.COFFEE_MACHINE.asItem().getDefaultStack(), COFFEE);
        types.forEach((method, type) ->
                registration.addRecipeCatalyst(method.station().asItem().getDefaultStack(), type));
    }

    /**
     * 点击萃取进度条打开设备配方。
     * @param registration JEI 界面注册器，不能为 null
     */
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(CoffeeMachineScreen.class, CoffeeMachineScreen.BAR_X, CoffeeMachineScreen.BAR_Y,
                CoffeeMachineScreen.BAR_WIDTH, CoffeeMachineScreen.BAR_HEIGHT, COFFEE);
    }

    /**
     * 只向六个投料槽填料，跳过成品槽。
     * @param registration JEI 配方转移注册器，不能为 null
     */
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(CoffeeMachineScreenHandler.class, CoffeeMachineScreenHandler.TYPE,
                COFFEE, 0, CoffeeMachineBlockEntity.INPUTS, CoffeeMachineBlockEntity.SIZE, 36);
    }

    /**
     * 按机器槽位排列原料，保留标签候选和重复食材。
     * @param gui JEI 绘图工具，不能为 null
     */
    private record CoffeeCategory(IGuiHelper gui) implements IRecipeCategory<RecipeEntry<CoffeeRecipe>> {
        /** @return 咖啡机配方分类 */
        @Override public RecipeType<RecipeEntry<CoffeeRecipe>> getRecipeType() { return COFFEE; }
        /** @return 随语言切换的设备名称 */
        @Override public Text getTitle() { return ModBlocks.COFFEE_MACHINE.getName(); }
        /** @return 咖啡机物品图标 */
        @Override public IDrawable getIcon() {
            return gui.createDrawableItemStack(ModBlocks.COFFEE_MACHINE.asItem().getDefaultStack());
        }
        /** @return 配方页宽度，单位像素 */
        @Override public int getWidth() { return 128; }
        /** @return 配方页高度，单位像素 */
        @Override public int getHeight() { return 56; }

        /**
         * 每格展示一份配料，右侧为成品。
         * @param layout 布局构建器，不能为 null
         * @param entry 保留注册 ID 的咖啡配方条目，不能为 null
         * @param focuses 当前查询焦点，不能为 null
         */
        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeEntry<CoffeeRecipe> entry, IFocusGroup focuses) {
            var recipe = entry.value();
            // 每排三格，顺序与配方转移后的机器一致。
            for (int i = 0; i < recipe.getIngredients().size(); i++) {
                layout.addInputSlot(4 + i % 3 * 18, 4 + i / 3 * 18).setStandardSlotBackground()
                        .addIngredients(recipe.getIngredients().get(i));
            }
            layout.addOutputSlot(104, 13).setOutputSlotBackground()
                    .addItemStack(recipe.getResult(MinecraftClient.getInstance().world.getRegistryManager()));
        }

        /**
         * 显示设备实际萃取时间。
         * @param extras 附加控件构建器，不能为 null
         * @param entry 保留注册 ID 的咖啡配方条目，不能为 null
         * @param focuses 当前查询焦点，不能为 null
         */
        @Override public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeEntry<CoffeeRecipe> entry, IFocusGroup focuses) {
            extras.addAnimatedRecipeArrow(CoffeeMachineBlockEntity.BREW_TICKS).setPosition(66, 13);
            extras.addText(Text.translatable("recipe_category.harvestkit.time",
                    CoffeeMachineBlockEntity.BREW_TICKS / 20), getWidth(), 11)
                    .setPosition(0, 43).setTextAlignment(HorizontalAlignment.CENTER).setColor(0xff444444);
        }
    }

    /** 用同一套配方布局展示不同设备的加工方式。 */
    private record ProcessingCategory(Method method, RecipeType<RecipeEntry<PreservingRecipe>> type, IGuiHelper gui)
            implements IRecipeCategory<RecipeEntry<PreservingRecipe>> {
        /**
         * 将当前页面关联到相应的加工方式。
         *
         * @return 用于查找本页配方的 JEI 类型
         */
        @Override
        public RecipeType<RecipeEntry<PreservingRecipe>> getRecipeType() {
            return type;
        }

        /**
         * 复用设备的本地化名称。
         *
         * @return 分类页标题
         */
        @Override
        public Text getTitle() {
            return method.station().getName();
        }

        /**
         * 使用设备物品表示配方分类。
         *
         * @return 分类标签上绘制的图标
         */
        @Override
        public IDrawable getIcon() {
            return gui.createDrawableItemStack(method.station().asItem().getDefaultStack());
        }

        /**
         * 为输入、箭头和输出预留横向空间。
         *
         * @return 配方页宽度，单位为像素
         */
        @Override
        public int getWidth() {
            return 116;
        }

        /**
         * 在物品槽下方预留耗时说明行。
         *
         * @return 配方页高度，单位为像素
         */
        @Override
        public int getHeight() {
            return 40;
        }

        /**
         * 展示可选原料和单次加工的完整产物。
         *
         * @param layout 配方槽位布局构建器，不能为 null
         * @param entry 保留注册 ID 的加工配方条目，不能为 null
         * @param focuses JEI 当前查询焦点，不能为 null
         */
        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, RecipeEntry<PreservingRecipe> entry, IFocusGroup focuses) {
            var recipe = entry.value();
            layout.addInputSlot(14, 6).setStandardSlotBackground().addIngredients(recipe.ingredient());
            layout.addOutputSlot(86, 6).setOutputSlotBackground().addItemStack(recipe.resultStack());
        }

        /**
         * 绘制加工箭头，并按整秒向上取整显示耗时。
         *
         * @param extras 箭头和文字的布局构建器，不能为 null
         * @param entry 保留注册 ID 的加工配方条目，不能为 null
         * @param focuses JEI 当前查询焦点，不能为 null
         */
        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeEntry<PreservingRecipe> entry, IFocusGroup focuses) {
            // 箭头动画固定为 40 刻，实际耗时另按每秒 20 刻向上取整。
            extras.addAnimatedRecipeArrow(40).setPosition(46, 6);
            extras.addText(Text.translatable("recipe_category.harvestkit.time",
                    (entry.value().getCookingTime() + 19) / 20), getWidth(), 11)
                    .setPosition(0, 28).setTextAlignment(HorizontalAlignment.CENTER).setColor(0xff444444);
        }
    }
}
