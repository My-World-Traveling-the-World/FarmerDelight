package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModIdentifier;
import farmerdelight.crop.ModCrops;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipeInput;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

import static vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT;
import static vectorwing.farmersdelight.common.registry.ModBlocks.SKILLET;
import static vectorwing.farmersdelight.common.registry.ModBlocks.STOVE;

public class HarvestKitGameTest implements FabricGameTest {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    private static Item item(String path) {
        return Registries.ITEM.getOrEmpty(ModIdentifier.of(path)).orElseThrow();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recipesAndCrops(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var ours = recipes.values().stream().filter(r -> r.id().getNamespace().equals("harvestkit")).toList();
        test.assertEquals(ours.size(), 36, "Recipe count");
        for (var entry : ours) {
            var recipe = entry.value();
            test.assertTrue(!recipe.isEmpty(), "Unresolved ingredients: " + entry.id());
            if (recipe instanceof CookingPotRecipe pot) {
                var slots = new ItemStackHandler(6);
                for (int i = 0; i < pot.getIngredients().size(); i++) {
                    slots.setStackInSlot(i, pot.getIngredients().get(i).getMatchingStacks()[0].copy());
                }
                var matches = recipes.getAllMatches(ModRecipeTypes.COOKING.get(), new RecipeWrapper(slots), world);
                test.assertTrue(matches.size() == 1 && matches.getFirst().id().equals(entry.id()),
                        "Conflicting pot recipe: " + entry.id() + " -> " + matches);
                Item container = entry.id().getPath().matches("cooking/(juice|ginger_tea)") ? Items.GLASS_BOTTLE : Items.BOWL;
                test.assertTrue(pot.getOutputContainer().isOf(container), "Container: " + entry.id());
            }
        }
        test.assertEquals(ModCrops.all().size(), 50, "Crop count");
        for (var crop : ModCrops.all()) {
            var state = crop.cropBlock().getDefaultState();
            test.assertTrue(crop.cropBlock().asItem() == crop.seeds(), crop.id().toString());
            var unripe = Block.getDroppedStacks(state, world, test.getAbsolutePos(POS), null);
            test.assertTrue(unripe.size() == 1 && unripe.getFirst().isOf(crop.seeds()), "Unripe: " + crop.id());
            var ripe = Block.getDroppedStacks(state.with(CropBlock.AGE, 7), world, test.getAbsolutePos(POS), null);
            test.assertTrue(ripe.stream().anyMatch(stack -> stack.isOf(crop.fruit())), "Ripe: " + crop.id());
            test.assertTrue(ripe.stream().anyMatch(stack -> stack.isOf(crop.seeds())), "No seeds: " + crop.id());
        }
        var cutting = (CuttingBoardRecipe) recipes.get(ModIdentifier.of("cutting/lotus_slices")).orElseThrow().value();
        var input = new CuttingBoardRecipeInput(item("lotus_root").getDefaultStack(), ModItems.IRON_KNIFE.get().getDefaultStack());
        test.assertTrue(cutting.matches(input, world), "Knife must slice lotus root");
        ItemStack slices = cutting.getResults().getFirst();
        test.assertEquals(slices.getCount(), 2, "Slices per root");
        var grilling = recipes.getFirstMatch(RecipeType.CAMPFIRE_COOKING, new SingleStackRecipeInput(slices), world);
        test.assertTrue(grilling.orElseThrow().value().getResult(world.getRegistryManager()).isOf(item("lotus_chips")), "Grill slices");
        test.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 250)
    public void cookAndServe(TestContext test) {
        test.setBlockState(POS.down(), STOVE.get().getDefaultState().with(Properties.LIT, true));
        test.setBlockState(POS, COOKING_POT.get());
        CookingPotBlockEntity pot = test.getBlockEntity(POS);
        var inventory = pot.getInventory();
        inventory.setStackInSlot(0, item("ginger").getDefaultStack());
        inventory.setStackInSlot(1, Items.PORKCHOP.getDefaultStack());
        inventory.setStackInSlot(2, ModItems.ONION.get().getDefaultStack());
        inventory.setStackInSlot(3, item("lotus_slices").getDefaultStack());
        test.runAtTick(220, () -> {
            test.assertTrue(pot.getMeal().isOf(item("lotus_pork_soup")), "Pot did not cook the soup");
            test.assertTrue(pot.useHeldItemOnMeal(Items.GLASS_BOTTLE.getDefaultStack()).isEmpty(), "Wrong container accepted");
            var bowl = Items.BOWL.getDefaultStack();
            var meal = pot.useHeldItemOnMeal(bowl);
            test.assertTrue(bowl.isEmpty() && pot.getMeal().isEmpty(), "One bowl and serving consumed");
            var player = test.createMockPlayer(GameMode.SURVIVAL);
            test.assertTrue(meal.finishUsing(test.getWorld(), player).isOf(Items.BOWL), "Bowl not returned");
            test.assertTrue(item("juice").getDefaultStack().finishUsing(test.getWorld(), player).isOf(Items.GLASS_BOTTLE), "Bottle not returned");
            test.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void fermentOnce(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.CABBAGE.get(), 2));
        test.useBlock(POS, player);
        test.useBlock(POS, player);
        test.assertEquals(player.getMainHandStack().getCount(), 1, "A batch must take one item");
        test.runAtTick(1220, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("sauerkraut")), 1, "One finished serving");
            test.assertEquals(player.getInventory().count(ModItems.CABBAGE.get()), 1, "Incorrect input consumption");
            test.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1350)
    public void dryUnderOpenSky(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.DRYING_RACK);
        test.setBlockState(POS.up(), Blocks.STONE);
        player.setStackInHand(Hand.MAIN_HAND, ModItems.TOMATO.get().getDefaultStack());
        test.useBlock(POS, player);
        player.setSneaking(true);
        test.useBlock(POS, player);
        test.assertEquals(player.getInventory().count(ModItems.TOMATO.get()), 1, "Cancel should return input");
        player.setSneaking(false);
        test.useBlock(POS, player);
        test.runAtTick(620, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("dried_tomato")), 0, "Covered rack must pause");
            test.setBlockState(POS.up(), Blocks.AIR);
        });
        test.runAtTick(1260, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("dried_tomato")), 1, "Open rack should finish");
            test.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void fryLotus(TestContext test) {
        test.setBlockState(POS.down(), STOVE.get().getDefaultState().with(Properties.LIT, true));
        test.setBlockState(POS, SKILLET.get());
        SkilletBlockEntity skillet = test.getBlockEntity(POS);
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var rest = skillet.addItemToCook(item("lotus_slices").getDefaultStack(), player);
        test.assertTrue(rest.isEmpty(), "Skillet rejected lotus slices");
        test.runAtTick(450, () -> {
            test.expectItemsAt(item("lotus_chips"), POS, 5, 1);
            test.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakDuringPreservation(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        player.setStackInHand(Hand.MAIN_HAND, item("cucumber").getDefaultStack());
        test.useBlock(POS, player);
        test.assertTrue(player.getMainHandStack().isEmpty(), "Input was not taken");
        test.runAtTick(25, () -> {
            var lookup = test.getWorld().getRegistryManager();
            var batch = test.getBlockEntity(POS);
            var saved = batch.createNbt(lookup);
            var restored = ModBlocks.FERMENTATION_BARREL.createBlockEntity(batch.getPos(), batch.getCachedState());
            restored.read(saved, lookup);
            test.assertEquals(restored.createNbt(lookup), saved, "Round-trip must preserve remaining time and items");
            test.setBlockState(POS, Blocks.AIR);
            test.expectItemsAt(item("cucumber"), POS, 2, 1);
            test.dontExpectItemAt(item("pickled_cucumber"), POS, 2);
            test.complete();
        });
    }
}
