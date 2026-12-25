package farmerdelight.compat;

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
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.MinecraftClient;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.EnumMap;

/** JEI integration for all of Harvest Kit's single-input work blocks. */
public final class HarvestKitJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.of("harvestkit", "jei_plugin");
    private final EnumMap<Method, RecipeType<PreservingRecipe>> types = new EnumMap<>(Method.class);

    public HarvestKitJeiPlugin() {
        for (Method method : Method.values()) {
            types.put(method, RecipeType.create("harvestkit", method.id().getPath(), PreservingRecipe.class));
        }
    }

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        types.forEach((method, type) -> registration.addRecipeCategories(new ProcessingCategory(method, type, gui)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var world = MinecraftClient.getInstance().world;
        if (world == null) return;
        types.forEach((method, type) -> registration.addRecipes(type,
                world.getRecipeManager().listAllOfType(method.type()).stream().map(entry -> entry.value()).toList()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        types.forEach((method, type) ->
                registration.addRecipeCatalyst(method.station().asItem().getDefaultStack(), type));
    }

    private record ProcessingCategory(Method method, RecipeType<PreservingRecipe> type, IGuiHelper gui)
            implements IRecipeCategory<PreservingRecipe> {
        @Override
        public RecipeType<PreservingRecipe> getRecipeType() {
            return type;
        }

        @Override
        public Text getTitle() {
            return method.station().getName();
        }

        @Override
        public IDrawable getIcon() {
            return gui.createDrawableItemStack(method.station().asItem().getDefaultStack());
        }

        @Override
        public int getWidth() {
            return 116;
        }

        @Override
        public int getHeight() {
            return 40;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, PreservingRecipe recipe, IFocusGroup focuses) {
            layout.addInputSlot(14, 6).setStandardSlotBackground().addIngredients(recipe.ingredient());
            layout.addOutputSlot(86, 6).setOutputSlotBackground().addItemStack(recipe.resultStack());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras, PreservingRecipe recipe, IFocusGroup focuses) {
            extras.addAnimatedRecipeArrow(40).setPosition(46, 6);
            extras.addText(Text.translatable("recipe_category.harvestkit.time",
                    (recipe.getCookingTime() + 19) / 20), getWidth(), 11)
                    .setPosition(0, 28).setTextAlignment(HorizontalAlignment.CENTER).setColor(0xff444444);
        }
    }
}
