package farmerdelight;

import farmerdelight.core.registry.ModBlocks;
import farmerdelight.core.registry.ModIdentifier;
import farmerdelight.crop.CropCategory;
import farmerdelight.crop.ModCrops;
import farmerdelight.crop.TallCropBlock;
import farmerdelight.crop.TrellisCropBlock;
import farmerdelight.food.CheeseWheelBlock;
import farmerdelight.food.DishBlock;
import farmerdelight.food.DishItem;
import farmerdelight.food.PlaceableDrinkItem;
import farmerdelight.processing.CoffeeMachineBlockEntity;
import farmerdelight.processing.CoffeeMachineScreenHandler;
import farmerdelight.processing.CoffeeRecipe;
import farmerdelight.processing.DryingRackBlock;
import farmerdelight.processing.PreservingBlockEntity;
import farmerdelight.processing.BarrelScreenHandler;
import farmerdelight.processing.FermentationScreenHandler;
import farmerdelight.processing.FermentationBarrelBlock;
import farmerdelight.processing.FermentationBarrelPartBlock;
import farmerdelight.processing.PreservingRecipe;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.BoneMealItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipeInput;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT;
import static vectorwing.farmersdelight.common.registry.ModBlocks.SKILLET;
import static vectorwing.farmersdelight.common.registry.ModBlocks.STOVE;

/** 在服务端测试世界中用实际注册表、配方和方块交互验证本模组与农夫乐事的兼容性。 */
public class HarvestKitGameTest implements FabricGameTest {
    /** 测试结构内的相对坐标，设备下方预留两格放置水锅和热源。 */
    private static final BlockPos POS = new BlockPos(2, 2, 2);
    /** 炸制小食直接进输出格，不用容器；炸鱿鱼圈仍按碗装餐食盛出。 */
    private static final java.util.Set<String> FRIED_SNACKS = java.util.Set.of(
            "cooking/french_fries", "cooking/chicken_nuggets", "cooking/fried_chicken", "cooking/spring_roll",
            "cooking/onion_rings", "cooking/fried_fish", "cooking/eggplant_tempura");
    /** 可直接从厨锅取出的甜点，不消耗餐具。 */
    private static final java.util.Set<String> UNPLATED_DESSERTS = java.util.Set.of(
            "cooking/chocolate_bar", "cooking/dark_chocolate", "cooking/white_chocolate", "cooking/brownie");
    /** 厨锅饮品配方路径，盛装时必须使用玻璃瓶。 */
    private static final java.util.Set<String> COOKING_DRINKS = java.util.Set.of(
            "cooking/juice", "cooking/ginger_tea", "cooking/eggnog", "cooking/golden_milk",
            "cooking/green_tea", "cooking/black_tea", "cooking/dandelion_tea", "cooking/hibiscus_tea",
            "cooking/rose_hip_tea", "cooking/chorus_tea");

    /**
     * 按本模组路径查找测试物品，缺失时立即中止用例。
     *
     * @param path 物品资源路径或旧版别名，不能为 null
     * @return 已注册的物品实例
     * @throws java.util.NoSuchElementException 指定路径未注册且没有可解析的别名时抛出
     */
    private static Item item(String path) {
        return Registries.ITEM.getOrEmpty(ModIdentifier.of(path)).orElseThrow();
    }

    /**
     * 用游戏实际生成的创造栏检查分类，确保每件物品恰好展示一次且可搜索。
     *
     * @param test 提供已加载物品标签的测试世界和断言，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void creativeTabsCoverAllItems(TestContext test) {
        var world = test.getWorld();
        var context = new ItemGroup.DisplayContext(world.getEnabledFeatures(), false, world.getRegistryManager());
        var tabs = new HashMap<Item, String>();
        // 只检查丰饶自己的分类，其他模组和原版标签页可以重复收录相同物品。
        for (var id : Registries.ITEM_GROUP.getIds()) {
            if (!id.getNamespace().equals(ModIdentifier.NAMESPACE)) continue;
            var group = Registries.ITEM_GROUP.getOrEmpty(id).orElseThrow();
            group.updateEntries(context);
            test.assertTrue(group.getDisplayStacks().stream()
                    .anyMatch(stack -> stack.isOf(group.getIcon().getItem())), "Missing tab icon: " + id);
            // 同时检查跨页重复和被排除在搜索栏外的条目。
            for (var stack : group.getDisplayStacks()) {
                test.assertTrue(tabs.put(stack.getItem(), id.getPath()) == null, "Duplicate entry: " + stack);
                test.assertTrue(group.contains(stack), "Missing from search: " + stack);
            }
        }
        // 以物品注册表为准，防止分类逻辑和预期清单同时漏掉新物品。
        for (var id : Registries.ITEM.getIds()) {
            // 外部物品由各自模组安排展示位置。
            if (!id.getNamespace().equals(ModIdentifier.NAMESPACE)) continue;
            test.assertTrue(tabs.containsKey(Registries.ITEM.get(id)), "Missing creative entry: " + id);
        }
        test.assertEquals(tabs.get(item("copper_knife")), "main", "Knife");
        test.assertEquals(tabs.get(item("spinach_seeds")), "farming", "Seeds");
        test.assertEquals(tabs.get(item("soybean")), "ingredients", "Plantable harvest");
        test.assertEquals(tabs.get(item("lotus_pork_soup")), "meals", "Soup");
        test.assertEquals(tabs.get(item("berry_ice_cream")), "snacks", "Bowl dessert");
        test.assertEquals(tabs.get(item("berry_shake")), "drinks", "Sweet drink");
        test.assertEquals(tabs.get(item("sake_mash")), "drinks", "Brewing ingredient");
        test.complete();
    }

    /**
     * 逐个使用真正的食物堆放置，检查物品映射、支撑、朝向和生存掉落。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void placeAndRecoverDishes(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var pos = test.getAbsolutePos(POS);
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos.down(), false);
        test.setBlockState(POS.down(), Blocks.OAK_PLANKS);
        int placed = 0;
        int drinks = 0;
        // 餐食和饮品使用不同物品基类，共用同一套摆放和掉落检查。
        for (var food : farmerdelight.core.registry.ModItems.all()) {
            // 跳过没有摆放模型的普通食材和茶饮。
            if (!(food instanceof DishItem || food instanceof PlaceableDrinkItem)) continue;
            // 单独计数，避免新增饮品掩盖原有餐食缺失。
            if (food instanceof PlaceableDrinkItem) drinks++;
            var id = Registries.ITEM.getId(food);
            var stack = new ItemStack(food, 2);
            test.assertTrue(stack.contains(DataComponentTypes.FOOD), "Meal lost food component: " + id);
            test.assertTrue(food.getTranslationKey().equals(id.toTranslationKey("item")), "Dish name: " + id);
            player.setYaw(90 * (placed % 4));
            player.setStackInHand(Hand.MAIN_HAND, stack);
            var result = stack.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var state = world.getBlockState(pos);
            test.assertTrue(result.isAccepted() && stack.getCount() == 1, "Place one serving: " + id);
            test.assertTrue(state.getBlock() instanceof DishBlock && state.isOf(Registries.BLOCK.get(id))
                    && state.getBlock().asItem() == food, "Dish mapping: " + id);
            test.assertTrue(state.get(DishBlock.FACING) == player.getHorizontalFacing().getOpposite(), "Facing: " + id);
            test.assertTrue(!state.canPlaceAt(world, pos.up()), "Cannot stack dishes: " + id);
            var drops = Block.getDroppedStacks(state, world, pos, null);
            test.assertTrue(drops.size() == 1 && drops.getFirst().isOf(food) && drops.getFirst().getCount() == 1,
                    "Break must return one serving: " + id);
            test.setBlockState(POS, Blocks.AIR);
            placed++;
        }
        test.assertEquals(placed - drinks, 161, "Placeable dishes");
        test.assertEquals(drinks, 60, "Placeable drinks");
        test.assertEquals(player.getInventory().count(Items.GLASS_BOTTLE), 0, "Placement returned a bottle");
        test.assertEquals(player.getInventory().count(Items.BOWL), 0, "Placement returned an empty bowl");
        for (String slice : List.of("pineapple_pie_slice", "chorus_pie_slice")) {
            test.assertTrue(!(item(slice) instanceof DishItem) && !Registries.BLOCK.containsId(ModIdentifier.of(slice)),
                    "Slices are food only: " + slice);
        }
        test.setBlockState(POS, ((DishItem) item("pickle_sandwich")).getBlock());
        test.setBlockState(POS.down(), Blocks.AIR);
        test.assertTrue(test.getBlockState(POS).isAir(), "Unsupported sandwich stayed in midair");
        test.expectItemsAt(item("pickle_sandwich"), POS, 1.5, 1);
        test.complete();
    }

    /**
     * 摆放和进食是两条独立路径，吃掉一份只归还一个容器。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eatPlaceableDishes(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var soup = new ItemStack(item("lotus_pork_soup"), 2);
        player.setStackInHand(Hand.MAIN_HAND, soup);
        player.getHungerManager().setFoodLevel(1);
        test.assertTrue(soup.use(test.getWorld(), player, Hand.MAIN_HAND).getResult().isAccepted(), "Eat in air");
        player.stopUsingItem();
        var remaining = soup.finishUsing(test.getWorld(), player);
        test.assertTrue(remaining.isOf(item("lotus_pork_soup")) && remaining.getCount() == 1, "Soup stack");
        test.assertEquals(player.getInventory().count(Items.BOWL), 1, "One empty bowl");
        test.assertTrue(remaining.finishUsing(test.getWorld(), player).isOf(Items.BOWL), "Last serving");
        // 满饱食度下仍能饮用，喝完最后一份才在手里留下玻璃瓶。
        player.getHungerManager().setFoodLevel(20);
        for (String id : List.of("latte", "beer")) {
            var drink = item(id).getDefaultStack();
            player.setStackInHand(Hand.MAIN_HAND, drink);
            test.assertTrue(drink.use(test.getWorld(), player, Hand.MAIN_HAND).getResult().isAccepted()
                    && drink.getUseAction() == net.minecraft.util.UseAction.DRINK, "Drink action: " + id);
            player.stopUsingItem();
            test.assertTrue(drink.finishUsing(test.getWorld(), player).isOf(Items.GLASS_BOTTLE), "Bottle: " + id);
        }
        var snack = item("pickle_sandwich").getDefaultStack();
        test.assertTrue(snack.finishUsing(test.getWorld(), player).isEmpty(), "Snack returned a container");
        test.complete();
    }

    /**
     * 用实际掉落和放置验证搬运保留阶段，切分和拆除不会重复结算。
     *
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cheeseWheelAging(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var pos = test.getAbsolutePos(POS);
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos, false);
        var place = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos.down(), false);
        var random = Random.create(37);
        var knife = item("copper_knife").getDefaultStack();
        test.setBlockState(POS.down(), Blocks.OAK_PLANKS);
        // 分别验证第一次熟成即开轮与继续陈年的分支。
        for (int age = 1; age <= 2; age++) {
            test.setBlockState(POS, Registries.BLOCK.get(ModIdentifier.of("cheese_wheel")));
            player.setStackInHand(Hand.MAIN_HAND, knife);
            world.getBlockState(pos).onUseWithItem(knife, world, player, Hand.MAIN_HAND, hit);
            test.assertEquals(world.getBlockState(pos).get(CheeseWheelBlock.CUTS), 0, "Fresh wheel cut");
            var outline = world.getBlockState(pos).getOutlineShape(world, pos);
            // 逐格核对顶面，四个外角各缺一像素，直边和中心都应保留。
            for (int x = 2; x < 14; x++) {
                for (int z = 2; z < 14; z++) {
                    boolean corner = (x == 2 || x == 13) && (z == 2 || z == 13);
                    var center = new Vec3d((x + 0.5) / 16, 5.5 / 16, (z + 0.5) / 16);
                    test.assertTrue(outline.getBoundingBoxes().stream().anyMatch(box -> box.contains(center)) != corner,
                            "Unexpected wheel outline at " + x + ", " + z);
                }
            }
            // 从正上方下落，应停在奶酪顶面，随后移开以免阻挡重新摆放。
            player.setPosition(Vec3d.ofBottomCenter(pos.up()));
            player.move(net.minecraft.entity.MovementType.SELF, new Vec3d(0, -1, 0));
            test.assertTrue(player.isOnGround() && player.getY() == pos.getY() + 6.0 / 16,
                    "Player did not land on the wheel");
            player.setPosition(Vec3d.ofBottomCenter(pos.up()));
            // 固定种子并限制轮数，避免熟成逻辑失效时测试挂起。
            for (int tick = 0; tick < 128 && world.getBlockState(pos).get(CheeseWheelBlock.AGE) < age; tick++) {
                world.getBlockState(pos).randomTick(world, pos, random);
            }
            var wheel = Block.getDroppedStacks(world.getBlockState(pos), world, pos, null).getFirst();
            test.setBlockState(POS, Blocks.AIR);
            player.setStackInHand(Hand.MAIN_HAND, wheel);
            wheel.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, place));
            test.assertEquals(world.getBlockState(pos).get(CheeseWheelBlock.AGE), age, "Lost age on placement");
            player.setStackInHand(Hand.MAIN_HAND, knife);
            // 普通轮与陈年轮必须各自产出对应食材。
            var cheese = item(age == 1 ? "cheese" : "vintage_cheese");
            // 每切一份都检查残轮的掉落，最后一刀应当直接清空。
            for (int cut = 1; cut <= 4; cut++) {
                world.getBlockState(pos).onUseWithItem(knife, world, player, Hand.MAIN_HAND, hit);
                test.assertEquals(player.getInventory().count(cheese), cut, "Portion count");
                if (cut < 4) {
                    var state = world.getBlockState(pos);
                    test.assertTrue(!state.hasRandomTicks(), "Open wheel still aging");
                    // 每次切分后，只有剩余的奶酪能托住实体。
                    test.assertEquals(state.getCollisionShape(world, pos).getBoundingBoxes(),
                            state.getOutlineShape(world, pos).getBoundingBoxes(), "Incorrect wheel collision");
                    var drops = Block.getDroppedStacks(state, world, pos, null);
                    test.assertTrue(drops.size() == 1 && drops.getFirst().isOf(cheese)
                            && drops.getFirst().getCount() == 4 - cut, "Incorrect remainder");
                }
            }
            test.assertTrue(world.isAir(pos), "Empty wheel remained");
        }
        test.assertEquals(knife.getDamage(), 8, "One durability per successful cut");
        test.complete();
    }

    /**
     * 核对内置配方、设备和作物注册，检查代表性输入的匹配冲突、容器及成熟前后的掉落。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recipesAndCrops(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var ours = recipes.values().stream().filter(r -> r.id().getNamespace().equals("harvestkit")).toList();
        // 用当前内置配方总数检查是否有资源漏装；下方的匹配检查还会考虑其他命名空间。
        test.assertEquals(ours.size(), 529, "Recipe count");
        var pork = new SingleStackRecipeInput(Items.PORKCHOP.getDefaultStack());
        var lunch = recipes.getFirstMatch(PreservingRecipe.Method.SMOKE_CURING.type(), pork, world).orElseThrow();
        test.assertTrue(lunch.value().craft(pork, world.getRegistryManager()).isOf(item("luncheon_meat")),
                "Smokehouse should produce luncheon meat");
        var mite = CraftingRecipeInput.create(2, 1, List.of(
                Items.ROTTEN_FLESH.getDefaultStack(), Items.ENDER_PEARL.getDefaultStack()));
        test.assertTrue(recipes.getFirstMatch(RecipeType.CRAFTING, mite, world).orElseThrow().value()
                .craft(mite, world.getRegistryManager()).isOf(item("raw_endermite")), "Missing raw endermite");
        for (var entry : ours) {
            var recipe = entry.value();
            test.assertTrue(!recipe.isEmpty(), "Unresolved ingredients: " + entry.id());
            // 无序合成每个配料取首个候选，构造一组实际可放入工作台的输入。
            if (recipe instanceof ShapelessRecipe shapeless) {
                List<ItemStack> stacks = new ArrayList<>();
                for (var ingredient : shapeless.getIngredients()) stacks.add(ingredient.getMatchingStacks()[0].copy());
                // 只补齐 3×3 工作台的空位，不额外复制任何原料。
                while (stacks.size() < 9) stacks.add(ItemStack.EMPTY);
                var input = CraftingRecipeInput.create(3, 3, stacks);
                var matches = recipes.getAllMatches(RecipeType.CRAFTING, input, world);
                test.assertTrue(matches.size() == 1 && matches.getFirst().id().equals(entry.id()),
                        "Conflicting crafting recipe: " + entry.id() + " -> " + matches);
            }
            // 单原料配方可穷举标签中的所有物品，防止同一设备存在相互覆盖的配方。
            if (recipe instanceof PreservingRecipe batch) {
                for (ItemStack stack : batch.getIngredients().getFirst().getMatchingStacks()) {
                    var input = new SingleStackRecipeInput(stack);
                    var matches = recipes.getAllMatches(batch.getType(), input, world);
                    test.assertTrue(matches.size() == 1 && matches.getFirst().id().equals(entry.id()),
                            "Conflicting batch: " + entry.id() + " for " + stack);
                }
            }
            // 厨锅有六个原料槽；重复食材也必须分槽，才能模拟实际投料。
            if (recipe instanceof CookingPotRecipe pot) {
                var slots = new ItemStackHandler(6);
                for (int i = 0; i < pot.getIngredients().size(); i++) {
                    slots.setStackInSlot(i, pot.getIngredients().get(i).getMatchingStacks()[0].copy());
                }
                var matches = recipes.getAllMatches(ModRecipeTypes.COOKING.get(), new RecipeWrapper(slots), world);
                test.assertTrue(matches.size() == 1 && matches.getFirst().id().equals(entry.id()),
                        "Conflicting pot recipe: " + entry.id() + " -> " + matches);
                if (FRIED_SNACKS.contains(entry.id().getPath())) {
                    test.assertTrue(pot.getOutputContainer().isEmpty(), "Snack needs a container: " + entry.id());
                    long oil = pot.getIngredients().stream().filter(i -> i.test(item("cooking_oil").getDefaultStack())).count();
                    test.assertEquals(oil, 1L, "Oil per batch: " + entry.id());
                    test.assertEquals(pot.getCookTime(), 200, "Frying time: " + entry.id());
                    var raw = CraftingRecipeInput.create(3, 2, java.util.stream.IntStream.range(0, 6)
                            .mapToObj(slots::getStackInSlot).toList());
                    test.assertTrue(recipes.getFirstMatch(RecipeType.CRAFTING, raw, world).isEmpty(),
                            "Frying bypassed heat: " + entry.id());
                    continue;
                }
                // 巧克力和布朗尼在锅中直接成型，无需碗或瓶。
                if (UNPLATED_DESSERTS.contains(entry.id().getPath())) {
                    test.assertTrue(pot.getOutputContainer().isEmpty(), "Unexpected container: " + entry.id());
                    test.assertEquals(pot.getCookTime(), 100, "Dessert time: " + entry.id());
                    continue;
                }
                // 豆腐是继续烹饪的固体原料，直接出锅；两份大豆须分别占槽。
                if (entry.id().equals(ModIdentifier.of("cooking/tofu"))) {
                    test.assertTrue(pot.getOutputContainer().isEmpty(), "Tofu must not require a bowl");
                    test.assertEquals(pot.getResult(world.getRegistryManager()).getCount(), 2, "Tofu per batch");
                    test.assertEquals(pot.getCookTime(), 200, "Tofu cooking time");
                    continue;
                }
                // 厨锅饮品用玻璃瓶盛装，其余餐食使用碗。
                Item container = COOKING_DRINKS.contains(entry.id().getPath()) ? Items.GLASS_BOTTLE : Items.BOWL;
                test.assertTrue(pot.getOutputContainer().isOf(container), "Container: " + entry.id());
            }
        }
        // 逐台检查设备的物品绑定和空设备掉落，避免拆除时丢失设备或重复掉落。
        for (var method : PreservingRecipe.Method.values()) {
            var block = method.station();
            test.assertTrue(block.asItem() != Items.AIR, "Missing station item: " + method);
            var drops = Block.getDroppedStacks(block.getDefaultState(), world, test.getAbsolutePos(POS), null);
            test.assertTrue(drops.size() == 1 && drops.getFirst().isOf(block.asItem()), "Station loot: " + method);
        }
        // 作物总数按品种计，不把种子和野生变体另算作新品种。
        test.assertEquals(ModCrops.all().size(), 62, "Crop count");
        for (var crop : ModCrops.all()) {
            var state = crop.block().getDefaultState();
            test.assertTrue((crop.seeds() == crop.fruit()) == (crop.category() == CropCategory.LEGUME),
                    "Only legumes should be their own seeds: " + crop.id());
            test.assertTrue(crop.block().asItem() == crop.seeds(), crop.id().toString());
            test.assertTrue(crop.block().getPickStack(world, test.getAbsolutePos(POS), state).isOf(crop.seeds()),
                    "Pick block should return this crop's own seed: " + crop.id());
            var unripe = Block.getDroppedStacks(state, world, test.getAbsolutePos(POS), null);
            test.assertTrue(unripe.size() == 1 && unripe.getFirst().isOf(crop.seeds()), "Unripe: " + crop.id());
            // 原版作物年龄从 0 到 7，最后一阶段才应掉落成熟收获物。
            var ripe = Block.getDroppedStacks(state.with(CropBlock.AGE, 7), world, test.getAbsolutePos(POS), null);
            test.assertTrue(ripe.stream().anyMatch(stack -> stack.isOf(crop.fruit())), "Ripe: " + crop.id());
            // 成熟豆类只掉豆粒，至少两粒才能留种后仍有收成。
            if (crop.category() == CropCategory.LEGUME) {
                test.assertTrue(ripe.stream().allMatch(stack -> stack.isOf(crop.fruit()))
                        && ripe.stream().mapToInt(ItemStack::getCount).sum() >= 2, "Ripe beans: " + crop.id());
            } else {
                // 其他作物的收获物不能直接播种，必须另有种子掉落。
                test.assertTrue(ripe.stream().anyMatch(stack -> stack.isOf(crop.seeds())), "No seeds: " + crop.id());
            }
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

    /**
     * 所有作物的播种物都能单粒压榨；油不再允许用两份种子直接合成。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oilSources(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var pressParts = CraftingRecipeInput.create(3, 3, List.of(
                Items.STICK.getDefaultStack(), Items.IRON_INGOT.getDefaultStack(), Items.STICK.getDefaultStack(),
                ItemStack.EMPTY, Items.OAK_PLANKS.getDefaultStack(), ItemStack.EMPTY,
                ItemStack.EMPTY, Items.BARREL.getDefaultStack(), ItemStack.EMPTY));
        var presses = recipes.getAllMatches(RecipeType.CRAFTING, pressParts, world);
        test.assertEquals(presses.size(), 1, "Oil press crafting conflict");
        test.assertTrue(presses.getFirst().value().craft(pressParts, world.getRegistryManager())
                .isOf(ModBlocks.OIL_PRESS.asItem()), "Oil press cannot be crafted");
        List<Item> sources = new ArrayList<>(List.of(Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.MELON_SEEDS,
                Items.BEETROOT_SEEDS, Items.TORCHFLOWER_SEEDS, Items.COCOA_BEANS, item("coffee"),
                ModItems.CABBAGE_SEEDS.get(), ModItems.TOMATO_SEEDS.get(), ModItems.RICE.get()));
        ModCrops.all().forEach(crop -> sources.add(crop.seeds()));
        for (Item source : sources) {
            var one = new SingleStackRecipeInput(source.getDefaultStack());
            var press = recipes.getFirstMatch(PreservingRecipe.Method.PRESSING.type(), one, world).orElseThrow();
            var pressed = press.value().craft(one, world.getRegistryManager());
            test.assertTrue(pressed.isOf(item("cooking_oil")) && pressed.getCount() == 1, "Press: " + source);
            var two = CraftingRecipeInput.create(2, 1, List.of(source.getDefaultStack(), Items.WHEAT_SEEDS.getDefaultStack()));
            test.assertTrue(recipes.getAllMatches(RecipeType.CRAFTING, two, world).stream()
                    .noneMatch(entry -> entry.id().getPath().equals("cooking_oil")),
                    "Two seeds must not craft oil: " + source);
        }
        test.complete();
    }

    /**
     * 榨油机拒收非油料，投入后自动加工，取消可退还豆粒，成品只可取一次。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 180)
    public void pressOilAutomatically(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.OIL_PRESS);
        player.setStackInHand(Hand.MAIN_HAND, Items.STONE.getDefaultStack());
        test.useBlock(POS, player);
        test.assertTrue(player.getMainHandStack().isOf(Items.STONE), "Press accepted stone");
        player.setStackInHand(Hand.MAIN_HAND, item("soybean").getDefaultStack());
        test.useBlock(POS, player);
        test.assertTrue(player.getMainHandStack().isEmpty(), "Bean not consumed");
        test.runAtTick(80, () -> test.assertEquals(player.getInventory().count(item("cooking_oil")), 0,
                "Press finished early"));
        test.runAtTick(100, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("cooking_oil")), 1, "Oil per bean");
            test.complete();
        });
    }

    /**
     * 先冷锅放油，再点火；一批消耗一份油，鸡块直接出锅两份。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void deepFryChicken(TestContext test) {
        var stove = STOVE.get().getDefaultState();
        test.setBlockState(POS.down(), stove.with(Properties.LIT, false));
        test.setBlockState(POS, COOKING_POT.get());
        CookingPotBlockEntity pot = test.getBlockEntity(POS);
        var slots = pot.getInventory();
        slots.setStackInSlot(0, ModItems.CHICKEN_CUTS.get().getDefaultStack());
        slots.setStackInSlot(1, Items.WHEAT.getDefaultStack());
        test.assertTrue(test.getWorld().getRecipeManager().getFirstMatch(ModRecipeTypes.COOKING.get(),
                new RecipeWrapper(slots), test.getWorld()).isEmpty(), "Nuggets without oil");
        slots.setStackInSlot(2, new ItemStack(item("cooking_oil"), 2));
        test.runAtTick(220, () -> {
            test.assertEquals(slots.getStackInSlot(2).getCount(), 2, "Cold pot consumed oil");
            test.setBlockState(POS.down(), stove.with(Properties.LIT, true));
        });
        test.runAtTick(440, () -> {
            var snack = slots.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
            test.assertTrue(snack.isOf(item("chicken_nuggets")) && snack.getCount() == 2, "Nuggets without bowl");
            test.assertEquals(slots.getStackInSlot(2).getCount(), 1, "Oil cost");
            test.assertTrue(slots.getStackInSlot(0).isEmpty() && slots.getStackInSlot(1).isEmpty(), "Unused ingredients");
            test.complete();
        });
    }

    /**
     * 从实际播种开始验证限高、骨粉跳级、上下同步、留株采摘和拆除。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void tallCrops(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var base = test.getAbsolutePos(POS);
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(base), Direction.UP, base.down(), false);
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        int count = 0;
        for (var crop : ModCrops.all()) {
            if (!(crop.block() instanceof TallCropBlock plant)) continue;
            player.setYaw(90 * (count++ % 2));
            var seeds = crop.seeds().getDefaultStack();
            player.setStackInHand(Hand.MAIN_HAND, seeds);
            seeds.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var seedling = world.getBlockState(base);
            test.assertTrue(seedling.isOf(plant) && seeds.isEmpty(), "Plant: " + crop.id());
            // 骨粉一次可能跨过多个阶段，低棚下最多只能长到第 3 阶段。
            test.setBlockState(POS.up(), Blocks.GLASS);
            for (int i = 0; i < 3; i++) plant.applyGrowth(world, base, world.getBlockState(base));
            test.assertTrue(world.getBlockState(base).get(CropBlock.AGE) == 3
                    && !plant.isFertilizable(world, base, world.getBlockState(base))
                    && world.getBlockState(base.up()).isOf(Blocks.GLASS), "Blocked: " + crop.id());
            var meal = new ItemStack(Items.BONE_MEAL, 3);
            test.assertTrue(!BoneMealItem.useOnFertilizable(meal, world, base) && meal.getCount() == 3,
                    "Wasted bone meal: " + crop.id());
            if (plant instanceof TrellisCropBlock) {
                var frame = new ItemStack(ModBlocks.TRELLIS, 2);
                player.setStackInHand(Hand.MAIN_HAND, frame);
                test.useBlock(POS, player);
                test.assertTrue(frame.getCount() == 2 && test.getBlockState(POS.up()).isOf(Blocks.GLASS),
                        "Cannot install through ceiling");
                test.setBlockState(POS.up(), Blocks.AIR);
                test.assertTrue(!BoneMealItem.useOnFertilizable(meal, world, base) && meal.getCount() == 3,
                        "Missing trellis: " + crop.id());
                test.useBlock(POS, player);
                test.assertTrue(frame.getCount() == 1 && test.getBlockState(POS).get(CropBlock.AGE) == 3,
                        "Install without resetting crop: " + crop.id());
            } else {
                test.setBlockState(POS.up(), Blocks.AIR);
            }
            test.assertTrue(BoneMealItem.useOnFertilizable(meal, world, base), "Grow: " + crop.id());
            for (int i = 0; i < 2; i++) BoneMealItem.useOnFertilizable(meal, world, base.up());
            var root = world.getBlockState(base);
            var top = world.getBlockState(base.up());
            test.assertTrue(plant.isMature(root) && !root.hasRandomTicks() && !top.hasRandomTicks()
                    && root.get(TallCropBlock.PART) == TallCropBlock.Part.LOWER
                    && top == root.with(TallCropBlock.PART, TallCropBlock.Part.UPPER), "Growth: " + crop.id());
            if (plant instanceof TrellisCropBlock) {
                test.assertEquals(top.get(Properties.HORIZONTAL_AXIS),
                        player.getHorizontalFacing().rotateYClockwise().getAxis(), "Trellis: " + crop.id());
            }
            test.assertTrue(Block.getDroppedStacks(top, world, base.up(), null).isEmpty(), "Extra loot: " + crop.id());
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            test.useBlock(POS.up(), player);
            int age = plant.isPickable() ? 4 : 7;
            test.assertTrue(world.getBlockState(base) == root.with(CropBlock.AGE, age)
                    && world.getBlockState(base.up()) == top.with(CropBlock.AGE, age), "Picking: " + crop.id());
            // 从任意一端拆除都要清理另一端，下一轮播种不得残留顶部。
            world.breakBlock(count % 2 == 0 ? base : base.up(), true);
            test.assertTrue(world.isAir(base) && world.isAir(base.up()), "Orphan: " + crop.id());
        }
        test.assertEquals(count, 16, "Tall crop count");
        test.complete();
    }

    /**
     * 沿两个轴各连续摆两架，检查上下朝向，并模拟旧版错位架的校正和播种。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void trellisRows(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        for (var along : List.of(Direction.EAST, Direction.SOUTH)) {
            player.setYaw(along == Direction.EAST ? 0 : 90);
            var frames = new ItemStack(ModBlocks.TRELLIS, 2);
            player.setStackInHand(Hand.MAIN_HAND, frames);
            for (int i = 0; i < 2; i++) {
                var base = test.getAbsolutePos(POS.offset(along, i));
                world.setBlockState(base.down(), Blocks.FARMLAND.getDefaultState());
                var hit = new BlockHitResult(Vec3d.ofBottomCenter(base), Direction.UP, base.down(), false);
                frames.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
                var lower = world.getBlockState(base);
                test.assertTrue(lower.isOf(ModBlocks.TRELLIS) && lower.get(Properties.HORIZONTAL_AXIS) == along.getAxis()
                        && world.getBlockState(base.up()) == lower.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                        "Misaligned frame " + along + " at " + i);
            }
            var second = POS.offset(along);
            var top = test.getBlockState(second.up());
            test.setBlockState(second.up(), top.cycle(Properties.HORIZONTAL_AXIS));
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            test.useBlock(second, player);
            test.assertEquals(test.getBlockState(second.up()), top, "Repair old frame");
            test.setBlockState(second.up(), top.cycle(Properties.HORIZONTAL_AXIS));
            player.setStackInHand(Hand.MAIN_HAND, item("grape_seeds").getDefaultStack());
            test.useBlock(second.up(), player);
            var vine = test.getBlockState(second);
            test.assertTrue(vine.getBlock() instanceof TrellisCropBlock && vine.get(Properties.HORIZONTAL_AXIS) == along.getAxis()
                    && test.getBlockState(second.up()) == vine.with(TallCropBlock.PART, TallCropBlock.Part.UPPER),
                    "Seeding must keep the lower axis");
            test.setBlockState(second, Blocks.AIR);
            test.setBlockState(POS, Blocks.AIR);
        }
        test.complete();
    }

    /**
     * 检查合成、先搭架再播种、上下两端拆除和空架回收。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void placeTrellis(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var base = test.getAbsolutePos(POS);
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(base), Direction.UP, base.down(), false);
        var stick = Items.STICK.getDefaultStack();
        var string = Items.STRING.getDefaultStack();
        var input = CraftingRecipeInput.create(3, 3, List.of(
                stick, string, stick, stick, ItemStack.EMPTY, stick, stick, string, stick));
        var recipes = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world);
        test.assertEquals(recipes.size(), 1, "Trellis recipe conflict");
        var frames = recipes.getFirst().value().craft(input, world.getRegistryManager());
        test.assertTrue(frames.isOf(ModBlocks.TRELLIS.asItem()) && frames.getCount() == 2, "Craft two trellises");
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        for (int i = 0; i < 2; i++) {
            player.setStackInHand(Hand.MAIN_HAND, frames);
            frames.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var lower = world.getBlockState(base);
            test.assertTrue(lower.isOf(ModBlocks.TRELLIS) && world.getBlockState(base.up()).isOf(ModBlocks.TRELLIS)
                    && frames.getCount() == 1 - i, "Place standalone trellis");
            if (i == 1) {
                player.setYaw(player.getYaw() + 90);
                var seeds = new ItemStack(item("grape_seeds"), 2);
                player.setStackInHand(Hand.MAIN_HAND, seeds);
                test.useBlock(POS.up(), player);
                var vine = world.getBlockState(base);
                test.assertTrue(seeds.getCount() == 1 && vine.getBlock() instanceof TrellisCropBlock
                        && vine.get(Properties.HORIZONTAL_AXIS) == lower.get(Properties.HORIZONTAL_AXIS)
                        && vine.get(CropBlock.AGE) == 0, "Seed a frame without turning it");
                test.assertTrue(BoneMealItem.useOnFertilizable(Items.BONE_MEAL.getDefaultStack(), world, base.up())
                        && world.getBlockState(base.up()).isOf(vine.getBlock()), "Keep frame during early growth");
            }
            world.breakBlock(i == 0 ? base.up() : base, true);
            int drops = world.getEntitiesByClass(ItemEntity.class, new Box(base).expand(2),
                    entity -> entity.getStack().isOf(ModBlocks.TRELLIS.asItem())).stream()
                    .mapToInt(entity -> entity.getStack().getCount()).sum();
            test.assertTrue(world.isAir(base) && world.isAir(base.up()) && drops == i + 1, "One frame per removal");
        }
        test.complete();
    }

    /**
     * 山药在低棚下也能成熟，挖出块茎时不会产出藤架。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void yamUnderCover(TestContext test) {
        var world = test.getWorld();
        var base = test.getAbsolutePos(POS);
        var yam = (CropBlock) Registries.BLOCK.get(ModIdentifier.of("yam"));
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        test.setBlockState(POS.up(), Blocks.GLASS);
        test.setBlockState(POS, yam);
        for (int i = 0; i < 4; i++) yam.applyGrowth(world, base, world.getBlockState(base));
        var root = world.getBlockState(base);
        test.assertTrue(yam.isMature(root) && !root.contains(TallCropBlock.PART)
                && world.getBlockState(base.up()).isOf(Blocks.GLASS), "Yam must stay at ground level");
        var drops = Block.getDroppedStacks(root, world, base, null);
        test.assertTrue(drops.stream().anyMatch(s -> s.isOf(item("yam")))
                && drops.stream().noneMatch(s -> s.isOf(ModBlocks.TRELLIS.asItem())), "Harvest tuber");
        test.complete();
    }

    /**
     * 验证随机刻长高、耕地失效时的清理以及旧版单格植株的首次采摘。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grapeGrowth(TestContext test) {
        var world = test.getWorld();
        var base = test.getAbsolutePos(POS);
        var grape = (TallCropBlock) Registries.BLOCK.get(ModIdentifier.of("grape"));
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        test.setBlockState(POS.east(), Blocks.GLOWSTONE);
        test.setBlockState(POS, grape.withAge(7));
        test.useBlock(POS, test.createMockPlayer(GameMode.SURVIVAL));
        test.assertTrue(test.getBlockState(POS) == grape.withAge(3), "Legacy single crop");
        test.runAtTick(10, () -> {
            var random = Random.create(37);
            for (int i = 0; i < 512; i++) world.getBlockState(base).randomTick(world, base, random);
            test.assertTrue(test.getBlockState(POS) == grape.withAge(3) && world.isAir(base.up()),
                    "Natural growth created a trellis");
            var player = test.createMockPlayer(GameMode.SURVIVAL);
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModBlocks.TRELLIS));
            test.useBlock(POS, player);
            for (int i = 0; i < 512 && !grape.isMature(world.getBlockState(base)); i++) {
                world.getBlockState(base).randomTick(world, base, random);
            }
            test.assertTrue(grape.isMature(world.getBlockState(base)) && world.getBlockState(base.up()).isOf(grape)
                    && grape.isMature(world.getBlockState(base.up())), "Natural growth");
            test.setBlockState(POS.down(), Blocks.DIRT);
            test.assertTrue(world.isAir(base) && world.isAir(base.up()), "Vine left without farmland");
            test.complete();
        });
    }

    /**
     * 上方采摘、重复点击和从顶部破坏时，每轮只能掉一份葡萄。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grapeHarvest(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var base = test.getAbsolutePos(POS);
        var grape = (TallCropBlock) Registries.BLOCK.get(ModIdentifier.of("grape"));
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        test.setBlockState(POS, grape.withAge(3));
        for (int round = 1; round <= 3; round++) {
            if (round != 2) {
                test.setBlockState(POS, grape.withAge(3));
                player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModBlocks.TRELLIS));
                test.useBlock(POS, player);
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            }
            for (int i = 0; i < 3; i++) grape.applyGrowth(world, base, world.getBlockState(base));
            if (round == 1) {
                test.useBlock(POS.up(), player);
                test.useBlock(POS, player);
            } else if (round == 2) {
                world.breakBlock(base.up(), true);
            } else {
                // 按原版玩家挖掘顺序检查工具结算用的状态和实际物品数。
                var root = world.getBlockState(base);
                var broken = grape.onBreak(world, base.up(), world.getBlockState(base.up()), player);
                test.assertTrue(broken == root && world.isAir(base) && world.removeBlock(base.up(), false),
                        "Breaking the top must pass the root to afterBreak");
                grape.afterBreak(world, player, base.up(), broken, null, new ItemStack(Items.IRON_HOE));
            }
            int grapes = world.getEntitiesByClass(ItemEntity.class, new Box(base).expand(2),
                    entity -> entity.getStack().isOf(item("grape"))).stream()
                    .mapToInt(entity -> entity.getStack().getCount()).sum();
            test.assertEquals(grapes, round, "Grapes per harvest");
            int frames = world.getEntitiesByClass(ItemEntity.class, new Box(base).expand(2),
                    entity -> entity.getStack().isOf(ModBlocks.TRELLIS.asItem())).stream()
                    .mapToInt(entity -> entity.getStack().getCount()).sum();
            test.assertEquals(frames, round - 1, "Only return a frame on removal");
        }
        test.complete();
    }

    /**
     * 验证旧种子 ID 指向可食用的豆粒，且生存模式每次在耕地上只消耗一粒。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantAndEatBeans(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS.down(), Blocks.FARMLAND);
        var soil = test.getAbsolutePos(POS.down());
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(soil.up()), Direction.UP, soil, false);
        for (var crop : ModCrops.all()) {
            // 独立种子没有食用和旧 ID 兼容要求，只检查豆类。
            if (crop.category() != CropCategory.LEGUME) continue;
            test.assertTrue(item(crop.id().getPath() + "_seeds") == crop.fruit(), "Legacy seed: " + crop.id());
            // 从两粒开始，便于区分未消耗、恰好消耗一粒和误扣整组。
            var beans = new ItemStack(crop.fruit(), 2);
            test.assertTrue(beans.contains(DataComponentTypes.FOOD), "Not edible: " + crop.id());
            test.assertTrue(beans.isIn(TagKey.of(RegistryKeys.ITEM, ModIdentifier.of("seeds"))), "Seed tag: " + crop.id());
            player.setStackInHand(Hand.MAIN_HAND, beans);
            beans.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            test.assertTrue(test.getBlockState(POS).isOf(crop.block()) && beans.getCount() == 1,
                    "Plant one bean: " + crop.id());
            test.setBlockState(POS, Blocks.AIR);
        }
        test.complete();
    }

    /**
     * 验证野生植株的移植条件、兼容标签、采集方式和各栖息地的生成配置。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wildCrops(TestContext test) {
        var world = test.getWorld();
        var pos = test.getAbsolutePos(POS);
        var registries = world.getRegistryManager();
        var biomes = registries.get(RegistryKeys.BIOME);
        var patch = registries.get(RegistryKeys.PLACED_FEATURE).get(ModIdentifier.of("wild_crop_patch"));
        var wildTag = Identifier.of("farmersdelight", "wild_crops");
        test.setBlockState(POS.down(), Blocks.GRASS_BLOCK);
        for (var crop : ModCrops.all()) {
            var state = crop.wild().getDefaultState();
            test.assertTrue(state.canPlaceAt(world, pos), "Cannot transplant: " + crop.id());
            test.assertTrue(state.isIn(TagKey.of(RegistryKeys.BLOCK, wildTag)), "Wild block tag: " + crop.id());
            test.assertTrue(crop.wild().asItem().getDefaultStack().isIn(TagKey.of(RegistryKeys.ITEM, wildTag)),
                    "Wild item tag: " + crop.id());
            var drops = Block.getDroppedStacks(state, world, pos, null);
            // 野生豆类的一份食材和一份播种物合并为一栈两粒。
            if (crop.category() == CropCategory.LEGUME) {
                test.assertTrue(drops.size() == 1 && drops.getFirst().isOf(crop.fruit())
                        && drops.getFirst().getCount() == 2, "Wild beans: " + crop.id());
            } else {
                // 非豆类分别掉落种子与食材，剪取整株则另行验证。
                test.assertTrue(drops.size() == 2 && drops.stream().anyMatch(s -> s.isOf(crop.seeds()))
                        && drops.stream().anyMatch(s -> s.isOf(crop.fruit())), "Harvest: " + crop.id());
            }
            var sheared = Block.getDroppedStacks(state, world, pos, null, null, Items.SHEARS.getDefaultStack());
            test.assertTrue(sheared.size() == 1 && sheared.getFirst().isOf(crop.wild().asItem()), "Shear: " + crop.id());
            test.assertTrue(crop.habitat() != null, "Missing habitat: " + crop.id());
        }
        // 所有注册群系都应挂上共享特征；实际能不能生成由落点环境判断。
        for (var biome : biomes) {
            test.assertTrue(biome.getGenerationSettings().isFeatureAllowed(patch), "Missing shared wild patch");
        }
        test.complete();
    }

    private static RegistryKey<Biome> testBiome(String path) {
        return RegistryKey.of(RegistryKeys.BIOME, Identifier.of("harvestkit_test", path));
    }

    /**
     * 未知群系无分类标签，实际相同的环境应产生相同的首株作物。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true)
    public void wildUnknownBiome(TestContext test) {
        var world = test.getWorld();
        var feature = world.getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE)
                .get(ModIdentifier.of("wild_crop_patch"));
        var generator = world.getChunkManager().getChunkGenerator();
        var origin = test.getAbsolutePos(new BlockPos(4, 3, 4));

        // 粘土由测试数据包加入可支撑野生植株的土壤标签。
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) test.setBlockState(x, 2, z, Blocks.CLAY);
        }
        test.assertEquals(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin), origin,
                "Field must be at the surface");

        var first = testBiome("unknown_a");
        var second = testBiome("unknown_b");
        test.setBiome(first);
        test.assertTrue(world.getBiome(origin).matchesKey(first), "Wrong first biome");
        test.assertTrue(world.getBiome(origin).streamTags().findAny().isEmpty(), "Fixture must have no biome tags");
        test.assertTrue(feature.generate(world, generator, Random.create(42), origin), "No crop in an untagged biome");
        var initial = world.getBlockState(origin);
        var crop = ModCrops.all().stream().filter(c -> initial.isOf(c.wild())).findFirst().orElseThrow();
        test.assertTrue(initial.canPlaceAt(world, origin), "Crop must survive on the custom soil");
        test.assertTrue(crop.habitat().matches(0.7F, true, 0.65F, false), "Crop does not match the initial environment");

        test.setBlockState(4, 3, 4, Blocks.AIR);
        test.setBiome(second);
        test.assertTrue(world.getBiome(origin).matchesKey(second), "Wrong second biome");
        test.assertTrue(world.getBiome(origin).streamTags().findAny().isEmpty(), "Renamed biome must also have no tags");
        test.assertTrue(feature.generate(world, generator, Random.create(42), origin), "No crop after changing biome ID");
        test.assertEquals(world.getBlockState(origin), initial, "Biome ID changed the selected crop");

        // 温度与降水开关不变，仅降低气候降水参数，湿润型作物应被排除。
        test.setBlockState(4, 3, 4, Blocks.AIR);
        test.setBiome(testBiome("low_rain"));
        test.assertTrue(feature.generate(world, generator, Random.create(42), origin), "Low rainfall must allow hardy crops");
        var lowRainState = world.getBlockState(origin);
        var lowRainCrop = ModCrops.all().stream().filter(c -> lowRainState.isOf(c.wild())).findFirst().orElseThrow();
        test.assertTrue(lowRainCrop.habitat().matches(0.7F, true, 0.05F, false), "Rainfall selected an unsuitable crop");
        test.assertTrue(!farmerdelight.crop.WildHabitat.COOL_OPEN.matches(0.7F, true, 0.05F, false),
                "Moisture-demanding cool crops should reject low rainfall");

        // 气候改变后仍保持同一种土壤、相同位置和同一个随机种子。
        test.setBlockState(4, 3, 4, Blocks.AIR);
        test.setBiome(testBiome("dry_warm"));
        test.assertTrue(feature.generate(world, generator, Random.create(42), origin), "Dry warm soil must support hardy crops");
        var dryState = world.getBlockState(origin);
        var dryCrop = ModCrops.all().stream().filter(c -> dryState.isOf(c.wild())).findFirst().orElseThrow();
        test.assertTrue(dryCrop.habitat().matches(1.4F, false, 0.0F, false), "Dry climate selected an unsuitable crop");

        test.setBlockState(4, 3, 4, Blocks.AIR);
        test.setBiome(testBiome("unknown_a"));
        // 在保持气候不变的情况下增加实际树冠，地表高度仍应指向泥土上方。
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(Properties.PERSISTENT, true);
        test.setBlockState(4, 5, 4, leaves);
        test.assertEquals(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin), origin,
                "Canopy must not obscure the soil height");
        test.assertTrue(feature.generate(world, generator, Random.create(42), origin), "No crop beside a canopy");
        var shadedState = world.getBlockState(origin);
        var shadedCrop = ModCrops.all().stream().filter(c -> shadedState.isOf(c.wild())).findFirst().orElseThrow();
        test.assertTrue(shadedCrop.habitat().matches(0.7F, true, 0.65F, true), "Canopy selected a sun-demanding crop");

        test.setBlockState(4, 3, 4, Blocks.AIR);
        test.setBiome(testBiome("frozen"));
        for (int seed = 0; seed < 8; seed++) feature.generate(world, generator, Random.create(seed), origin);
        test.assertTrue(world.isAir(origin), "Crop grew on frozen ground");
        test.complete();
    }

    /**
     * 在固定的无标签群系维度中生成新区块，验证普通世界生成流程能找到野生植株。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void wildGeneratedChunks(TestContext test) {
        var dimension = RegistryKey.of(RegistryKeys.WORLD, Identifier.of("harvestkit_test", "wild_generation"));
        var world = test.getWorld().getServer().getWorld(dimension);
        test.assertTrue(world != null, "Missing world generation test dimension");

        var wild = TagKey.of(RegistryKeys.BLOCK, Identifier.of("farmersdelight", "wild_crops"));
        // 测试服务器使用固定种子，且这个维度只生成未知群系与标准土壤。
        int found = 0;
        for (int cx = 0; cx < 6 && found == 0; cx++) {
            for (int cz = 0; cz < 6 && found == 0; cz++) {
                var chunk = world.getChunk(cx, cz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        var pos = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                                new BlockPos(cx * 16 + x, 0, cz * 16 + z));
                        if (chunk.getBlockState(pos).isIn(wild)) {
                            test.assertTrue(world.getBiome(pos).matchesKey(testBiome("unknown_a")),
                                    "Generated crop in wrong biome");
                            found++;
                        }
                    }
                }
            }
        }
        test.assertTrue(found > 0, "No wild crops in normally generated unknown-biome chunks");
        test.complete();
    }

    /**
     * 在无群系标签的干热环境中用沙岸隔离邻水条件。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true)
    public void wildRiverbank(TestContext test) {
        var world = test.getWorld();
        var origin = test.getAbsolutePos(new BlockPos(4, 3, 4));
        var feature = world.getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE)
                .get(ModIdentifier.of("wild_crop_patch"));
        var generator = world.getChunkManager().getChunkGenerator();
        test.setBiome(testBiome("dry_warm"));
        test.assertTrue(world.getBiome(origin).matchesKey(testBiome("dry_warm")), "Wrong test biome");
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) test.setBlockState(x, 2, z, Blocks.SAND);
        }
        test.assertEquals(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin), origin,
                "Bank must be at the surface");
        for (int seed = 0; seed < 8; seed++) feature.generate(world, generator, Random.create(seed), origin);
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                test.assertTrue(test.getBlockState(new BlockPos(x, 3, z)).isAir(), "Wild crop on dry sand");
            }
        }

        // 开挖一格水道后才允许邻水作物生成，仍保持群系 ID、气候和沙土不变。
        for (int z = 1; z <= 6; z++) test.setBlockState(4, 2, z, Blocks.WATER);
        for (int seed = 0; seed < 16; seed++) feature.generate(world, generator, Random.create(seed), origin);
        var waterside = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("waterside_crops"));
        int plants = 0;
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                var state = test.getBlockState(new BlockPos(x, 3, z));
                if (!state.isAir()) {
                    plants++;
                    test.assertTrue(state.isIn(waterside), "Non-waterside crop on sand");
                    test.assertTrue(Math.abs(x - 4) == 1, "Waterside crop away from the bank");
                }
            }
        }
        test.assertTrue(plants > 0, "No waterside crop on a sandy bank");
        test.complete();
    }

    /**
     * 用点燃的炉灶和厨锅煮莲藕排骨汤，验证盛装限制以及食用、饮用后的容器返还。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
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
        // 汤需 200 游戏刻，额外留 20 刻给厨锅启动和更新，再尝试两种容器。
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

    /**
     * 连续制作豆腐和麻婆豆腐，验证冷锅不加工、固体出锅和餐食盛装之间的转换。
     *
     * @param test 框架提供的独立服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 700)
    public void tofuToHomestyleMeal(TestContext test) {
        var stove = STOVE.get().getDefaultState();
        test.setBlockState(POS.down(), stove.with(Properties.LIT, false));
        test.setBlockState(POS, COOKING_POT.get());
        CookingPotBlockEntity pot = test.getBlockEntity(POS);
        var inventory = pot.getInventory();
        inventory.setStackInSlot(0, item("soybean").getDefaultStack());
        inventory.setStackInSlot(1, item("soybean").getDefaultStack());
        inventory.setStackInSlot(2, item("brine").getDefaultStack());
        // 先等待超过配方时长，确认冷锅没有消耗两份分槽的大豆。
        test.runAtTick(220, () -> {
            test.assertTrue(inventory.getStackInSlot(0).isOf(item("soybean"))
                    && inventory.getStackInSlot(1).isOf(item("soybean")), "Cold pot consumed soybeans");
            test.assertTrue(inventory.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(), "Cold pot made tofu");
            test.setBlockState(POS.down(), stove.with(Properties.LIT, true));
        });
        // 固体豆腐不经过碗槽；取一份继续下锅，另一份保留以检查产量。
        test.runAtTick(440, () -> {
            var tofu = inventory.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
            test.assertTrue(tofu.isOf(item("tofu")) && tofu.getCount() == 2, "Tofu batch without container");
            var ingredient = tofu.split(1);
            inventory.setStackInSlot(0, ingredient);
            inventory.setStackInSlot(1, ModItems.MINCED_BEEF.get().getDefaultStack());
            inventory.setStackInSlot(2, item("chili_paste").getDefaultStack());
            inventory.setStackInSlot(3, item("garlic").getDefaultStack());
        });
        // 麻婆豆腐保留在餐食格等待盛装，不能以空瓶带走，食用后只返还一个碗。
        test.runAtTick(660, () -> {
            test.assertTrue(pot.getMeal().isOf(item("mapo_tofu")), "Tofu was not cooked into mapo tofu");
            test.assertTrue(pot.useHeldItemOnMeal(Items.GLASS_BOTTLE.getDefaultStack()).isEmpty(), "Bottled mapo tofu");
            var bowl = Items.BOWL.getDefaultStack();
            var meal = pot.useHeldItemOnMeal(bowl);
            test.assertTrue(meal.isOf(item("mapo_tofu")) && bowl.isEmpty() && pot.getMeal().isEmpty(), "Serve mapo tofu");
            test.assertEquals(inventory.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).getCount(), 1, "Unused tofu serving");
            var player = test.createMockPlayer(GameMode.SURVIVAL);
            test.assertTrue(meal.finishUsing(test.getWorld(), player).isOf(Items.BOWL), "Mapo tofu bowl remainder");
            test.complete();
        });
    }

    /**
     * 验证酿酒桶真实占据 3×3×3 空间，26 个部件与中心共用加工阶段和批次。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void fermentationBarrelFootprint(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        player.setStackInHand(Hand.MAIN_HAND, ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack());
        test.useStackOnBlock(player, player.getMainHandStack(), POS.down(), Direction.UP);
        test.assertTrue(test.getBlockState(POS).isOf(ModBlocks.FERMENTATION_BARREL), "Barrel placement failed");
        for (var cell : BlockPos.iterate(POS.add(-1, 0, -1), POS.add(1, 2, 1))) {
            test.assertTrue(test.getBlockState(cell).isOf(cell.equals(POS)
                    ? ModBlocks.FERMENTATION_BARREL : ModBlocks.FERMENTATION_BARREL_PART),
                    "Missing barrel cell: " + cell);
        }
        player.setStackInHand(Hand.MAIN_HAND, Items.WHEAT.getDefaultStack());
        test.useBlock(POS.east(), player);
        test.assertTrue(!player.getMainHandStack().isEmpty(), "Body click must not load an ingredient");
        BlockPos lid = test.getAbsolutePos(POS.up(2));
        test.useBlock(POS.up(2), player, new BlockHitResult(Vec3d.ofCenter(lid), Direction.UP, lid, false));
        test.runAtTick(1220, () -> {
            PreservingBlockEntity barrel = test.getBlockEntity(POS);
            test.assertTrue(barrel.wine().isOf(item("beer")), "Lid must forward brewing input");
            test.assertEquals(test.getBlockState(POS.add(1, 0, 0)).get(
                    farmerdelight.processing.FermentationBarrelPartBlock.STAGE), 2,
                    "Part must show stored beer");
            test.setBlockState(POS.up(2), Blocks.STONE);
            for (var cell : BlockPos.iterate(POS.add(-1, 0, -1), POS.add(1, 2, 1))) {
                test.assertTrue(cell.equals(POS.up(2)) ? test.getBlockState(cell).isOf(Blocks.STONE)
                        : test.getBlockState(cell).isAir(), "Unsafe cleanup at " + cell);
            }
            test.complete();
        });
    }

    /**
     * 验证顶层被占用时整桶放置失败。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelNeedsHeadroom(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS.add(1, 2, -1), Blocks.STONE);
        player.setStackInHand(Hand.MAIN_HAND, ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack());
        test.useStackOnBlock(player, player.getMainHandStack(), POS.down(), Direction.UP);
        test.assertTrue(test.getBlockState(POS).isAir(), "Barrel must reject blocked top layer");
        test.assertEquals(player.getMainHandStack().getCount(), 1, "Failed placement consumed barrel");
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        test.setBlockState(POS.east(), Blocks.STONE);
        test.setBlockState(POS, Blocks.AIR);
        test.assertTrue(test.getBlockState(POS.east()).isOf(Blocks.STONE), "Old barrel removed neighbor");
        test.complete();
    }

    /**
     * 检查葡萄酒配方的原料和产物。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grapeWineRecipes(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var extras = java.util.Map.of("grape", Items.AIR, "rose_grape", Items.ROSE_BUSH,
                "ice_grape", Items.ICE, "berry_grape", Items.SWEET_BERRIES);
        extras.forEach((name, extra) -> {
            List<ItemStack> ingredients = new ArrayList<>();
            for (int i = 0; i < 6; i++) ingredients.add(item("grape").getDefaultStack());
            ingredients.add(Items.SUGAR.getDefaultStack());
            ingredients.add(extra.getDefaultStack());
            ingredients.add(ItemStack.EMPTY);
            var grid = CraftingRecipeInput.create(3, 3, ingredients);
            var must = recipes.getFirstMatch(RecipeType.CRAFTING, grid, world).orElseThrow()
                    .value().craft(grid, world.getRegistryManager());
            test.assertTrue(must.isOf(item(name + "_must")) && must.getCount() == 1, "Must recipe: " + name);
            var input = new SingleStackRecipeInput(must);
            var wine = recipes.getFirstMatch(PreservingRecipe.Method.BREWING.type(), input, world)
                    .orElseThrow().value().craft(input, world.getRegistryManager());
            test.assertTrue(wine.isOf(item(name + "_wine")) && wine.getCount() == 3, "Wine yield: " + name);
            var food = wine.get(DataComponentTypes.FOOD);
            test.assertTrue(food != null && food.effects().stream().noneMatch(entry ->
                    entry.effect().getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL),
                    "Wine has a harmful effect: " + name);
        });
        test.complete();
    }

    /**
     * 检查酒谱的每款成品都能入桶、饮用、返瓶，浸料在工作台只返一个基酒瓶。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cellarRecipes(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var drinks = TagKey.of(RegistryKeys.ITEM, Identifier.of("farmersdelight", "drinks"));
        var results = new java.util.HashSet<Item>();
        int infusions = 0;
        // 枚举实际加载的酒款，重复产物不能掩盖漏装的酒谱。
        for (var entry : recipes.listAllOfType(PreservingRecipe.Method.BREWING.type())) {
            // 外部模组也可以添加酒款，只统计丰饶自带的配方。
            if (!entry.id().getNamespace().equals(ModIdentifier.NAMESPACE)) continue;
            var recipe = entry.value();
            var input = recipe.getIngredients().getFirst().getMatchingStacks()[0];
            var result = recipe.craft(new SingleStackRecipeInput(input), world.getRegistryManager());
            test.assertTrue(results.add(result.getItem()), "Duplicate drink: " + entry.id());
            test.assertTrue(result.isIn(drinks) && result.getItem() instanceof PlaceableDrinkItem
                    && result.getRecipeRemainder().isOf(Items.GLASS_BOTTLE), "Drink container: " + entry.id());
            test.assertTrue(recipe.getCookingTime() % 20 == 0 && result.getCount() <= 3, "Batch: " + entry.id());
            var path = Registries.ITEM.getId(input.getItem()).getPath();
            // 浸料必须能合成，且不可在酿造结束时再次返瓶。
            if (path.endsWith("_infusion")) {
                var crafting = (ShapelessRecipe) recipes.get(ModIdentifier.of("crafting/" + path)).orElseThrow().value();
                var stacks = crafting.getIngredients().stream().map(part -> part.getMatchingStacks()[0].copy()).toList();
                var grid = CraftingRecipeInput.create(2, 2, stacks);
                test.assertTrue(crafting.craft(grid, world.getRegistryManager()).isOf(input.getItem())
                        && input.getRecipeRemainder().isEmpty(), "Invalid infusion: " + path);
                test.assertEquals(crafting.getRemainder(grid).stream().filter(s -> s.isOf(Items.GLASS_BOTTLE)).count(),
                        1L, "Base bottle: " + path);
                infusions++;
            }
        }
        test.assertEquals(results.size(), 36, "Cellar size");
        test.assertEquals(infusions, 6, "Infusion count");
        test.complete();
    }

    /**
     * 从成瓶红茶酿康普茶，并验证探索用酒实际饮用后的效果与返瓶。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 980)
    public void cellarTeaAndDrinking(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, item("black_tea").getDefaultStack());
        menu.quickMove(player, 2);
        test.runAtTick(880, () -> {
            test.assertTrue(barrel.wine().isEmpty(), "Tea finished too early");
            test.dontExpectItemAt(Items.GLASS_BOTTLE, POS.north(2), 2);
        });
        test.runAtTick(910, () -> {
            test.expectItemsAt(Items.GLASS_BOTTLE, POS.north(2), 2, 1);
            test.assertTrue(barrel.wine().isOf(item("kombucha")), "Missing kombucha");
            // 两瓶叠放时首瓶的容器进入背包，末瓶直接替换手中物品。
            var drinks = new ItemStack(item("void_wine"), 2);
            var remaining = drinks.finishUsing(test.getWorld(), player);
            test.assertEquals(remaining.getCount(), 1, "Stacked drink consumption");
            test.assertEquals(player.getInventory().count(Items.GLASS_BOTTLE), 1, "First bottle");
            test.assertTrue(player.hasStatusEffect(StatusEffects.SLOW_FALLING), "Missing slow falling");
            test.assertTrue(remaining.finishUsing(test.getWorld(), player).isOf(Items.GLASS_BOTTLE), "Last bottle");
            test.complete();
        });
    }

    /**
     * 复酿时撤回整瓶，读档不把基酒误作散酒，完工只退一次瓶并可装出陈酒。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2500)
    public void cellarAging(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        var sake = item("sake");
        player.getInventory().setStack(9, new ItemStack(sake, 2));
        menu.quickMove(player, 2);
        menu.quickMove(player, 0);
        test.assertEquals(player.getInventory().count(sake), 2, "Cancelled sake lost");
        test.dontExpectItemAt(Items.GLASS_BOTTLE, POS.north(2), 2);
        menu.quickMove(player, 2);
        var lookup = test.getWorld().getRegistryManager();
        barrel.read(barrel.createNbt(lookup), lookup);
        test.assertTrue(barrel.wine().isEmpty() && menu.getSlot(0).getStack().isOf(sake), "Premature maturation");
        player.getInventory().setStack(10, Items.GLASS_BOTTLE.getDefaultStack());
        menu.quickMove(player, 3);
        test.runAtTick(2406, () -> {
            test.expectItemsAt(Items.GLASS_BOTTLE, POS.north(2), 2, 1);
            test.assertEquals(menu.amount(), 1, "Aging yield");
        });
        test.runAtTick(2450, () -> {
            menu.quickMove(player, 1);
            test.assertEquals(player.getInventory().count(item("koshu")), 1, "Missing koshu");
            test.assertEquals(menu.amount(), 0, "Duplicate koshu");
            test.complete();
        });
    }

    /**
     * 验证旧版成酒迁入储酒区后可在续酿期间灌装。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void barrelLegacyWineDuringFermentation(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var lookup = test.getWorld().getRegistryManager();
        var legacy = barrel.createNbt(lookup);
        legacy.put("Stack", item("grape_wine").getDefaultStack().encodeAllowEmpty(lookup));
        barrel.read(legacy, lookup);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        test.assertEquals(menu.amount(), 1, "Legacy wine disappeared");
        test.assertTrue(!menu.getSlot(0).hasStack(), "Old wine must not be directly collectible");
        player.setStackInHand(Hand.MAIN_HAND, item("grape_must").getDefaultStack());
        test.useBlock(POS, player);
        player.setStackInHand(Hand.MAIN_HAND, Items.GLASS_BOTTLE.getDefaultStack());
        test.useBlock(POS, player);
        test.runAtTick(50, () -> {
            test.assertEquals(menu.amount(), 0, "Previous wine was not bottled while fermenting");
            test.assertTrue(menu.getSlot(1).getStack().isOf(item("grape_wine")), "Legacy bottle lost");
            test.assertTrue(menu.getSlot(0).getStack().isOf(item("grape_must")), "Pour interrupted fermentation");
        });
        test.runAtTick(1220, () -> {
            test.assertEquals(menu.amount(), 3, "Expected one new batch");
            test.complete();
        });
    }

    /**
     * 检查连续酿造时的储酒上限。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 5000)
    public void wineBarrelCapacity(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        var must = item("grape_must");
        var wine = item("grape_wine");
        player.setStackInHand(Hand.MAIN_HAND, must.getDefaultStack());
        test.useBlock(POS, player);
        player.getInventory().setStack(9, new ItemStack(must, 4));
        for (int batch = 1; batch <= 4; batch++) {
            int expected = batch * 3;
            test.runAtTick(batch * 1220L, () -> {
                test.assertEquals(menu.amount(), expected, "Stored bottles after fermentation");
                test.assertTrue(barrel.wine().isOf(wine), "Stored wine type");
                test.assertTrue(!menu.getSlot(0).canInsert(item("ice_grape_must").getDefaultStack()),
                        "Cannot mix wines in a partially filled barrel");
                if (expected < 12) {
                    menu.quickMove(player, 2);
                    test.assertEquals(menu.amount(), expected, "New batch replaced existing wine");
                } else {
                    test.assertTrue(menu.quickMove(player, 2).isEmpty(), "Full barrel accepted more must");
                    test.assertEquals(player.getInventory().count(must), 1, "Rejected batch consumed an ingredient");
                    player.setStackInHand(Hand.MAIN_HAND, Items.GLASS_BOTTLE.getDefaultStack());
                    test.useBlock(POS, player);
                }
            });
        }
        test.runAtTick(4930, () -> {
            test.assertEquals(menu.amount(), 11, "One pour should consume one serving");
            test.assertTrue(menu.getSlot(1).getStack().isOf(wine), "Wrong wine dispensed");
            test.assertTrue(!menu.getSlot(0).canInsert(must.getDefaultStack()), "Too little room for a whole batch");
            var lookup = test.getWorld().getRegistryManager();
            var restored = ModBlocks.FERMENTATION_BARREL.createBlockEntity(barrel.getPos(), barrel.getCachedState());
            restored.read(barrel.createNbt(lookup), lookup);
            test.assertTrue(restored.wine().isOf(wine) && restored.wine().getCount() == 11, "Stored wine lost on load");
            menu.quickMove(player, 1);
            test.assertEquals(player.getInventory().count(wine), 1, "Filled bottle pickup failed");
            test.assertEquals(menu.amount(), 11, "Bottle pickup charged twice");
            test.complete();
        });
    }

    /**
     * 验证桶的朝向与龙头位置一致。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelFacing(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        for (Direction front : Direction.Type.HORIZONTAL) {
            player.setYaw(front.getOpposite().asRotation());
            player.setStackInHand(Hand.MAIN_HAND, ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack());
            test.useStackOnBlock(player, player.getMainHandStack(), POS.down(), Direction.UP);
            BlockPos tap = POS.offset(front);
            var state = test.getBlockState(tap);
            test.assertEquals(state.get(FermentationBarrelPartBlock.PART), 3, "Spout location " + front);
            for (var cell : BlockPos.iterate(POS.add(-1, 0, -1), POS.add(1, 2, 1))) {
                test.assertEquals(test.getBlockState(cell).get(FermentationBarrelBlock.FACING), front,
                        "Inconsistent direction at " + cell);
            }
            var world = test.getWorld();
            var actual = test.getAbsolutePos(tap);
            var point = Vec3d.ofCenter(actual).add(Vec3d.of(front.getVector()).multiply(.39)).add(0, -.25, 0);
            var start = point.add(Vec3d.of(front.getVector()).multiply(.3));
            test.assertTrue(state.getOutlineShape(world, actual).raycast(start, point, actual) == null,
                    "Empty tray obstructed " + front);
            player.setStackInHand(Hand.MAIN_HAND, Items.GLASS_BOTTLE.getDefaultStack());
            test.useBlock(tap, player);
            test.assertTrue(player.getMainHandStack().isEmpty(), "Bottle not placed " + front);
            test.assertTrue(state.getOutlineShape(world, actual).raycast(start, point, actual) != null,
                    "Bottle missing from outline " + front);
            test.useBlock(tap, player);
            test.assertEquals(player.getInventory().count(Items.GLASS_BOTTLE), 1, "Pickup failed " + front);
            player.getInventory().clear();
            test.setBlockState(tap.up(), Blocks.AIR);
            for (var cell : BlockPos.iterate(POS.add(-1, 0, -1), POS.add(1, 2, 1))) {
                test.assertTrue(test.getBlockState(cell).isAir(), "Orphaned barrel part at " + cell);
            }
        }
        test.complete();
    }

    /**
     * 验证取走瓶装酒时可用手中空瓶接续灌装。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1400)
    public void barrelTapSwap(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        player.setYaw(Direction.WEST.asRotation());
        player.setStackInHand(Hand.MAIN_HAND, ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack());
        test.useStackOnBlock(player, player.getMainHandStack(), POS.down(), Direction.UP);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, item("grape_must").getDefaultStack());
        menu.quickMove(player, 2);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 4));
        test.useBlock(POS.west(), player);
        test.assertEquals(player.getMainHandStack().getCount(), 4, "Body click should not consume a bottle");
        test.useBlock(POS.east(), player);
        test.useBlock(POS.east(), player);
        test.assertEquals(player.getMainHandStack().getCount(), 3, "Repeated clicks must not remove an empty bottle");
        for (int i = 1; i <= 3; i++) {
            int expected = i;
            test.runAtTick(1210 + 50L * i, () -> {
                test.useBlock(POS.east(), player);
                test.assertEquals(player.getInventory().count(item("grape_wine")), expected, "One bottle per click");
                test.assertEquals(menu.amount(), 3 - expected, "Wrong remaining wine");
                test.assertEquals(player.getMainHandStack().getCount(), Math.max(1, 3 - expected), "Wrong bottle cost");
                if (expected == 3) {
                    test.assertTrue(menu.getSlot(1).getStack().isEmpty(), "Last serving consumed an extra bottle");
                    test.complete();
                }
            });
        }
    }

    /**
     * 验证没有空瓶时无法取走桶内散酒。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void barrelRequiresBottle(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        player.setStackInHand(Hand.MAIN_HAND, ModBlocks.FERMENTATION_BARREL.asItem().getDefaultStack());
        test.useStackOnBlock(player, player.getMainHandStack(), POS.down(), Direction.UP);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, new ItemStack(Items.WHEAT, 2));
        menu.quickMove(player, 2);
        test.assertEquals(player.getInventory().count(Items.WHEAT), 1, "GUI must take one ingredient");
        test.assertTrue(!menu.getSlot(0).canInsert(Items.WHEAT.getDefaultStack()), "Batch already occupied");
        test.runAtTick(1220, () -> {
            test.useBlock(POS.east(), player);
            test.assertEquals(player.getInventory().count(item("beer")), 0, "Cannot take loose beer");
            test.assertTrue(menu.getSlot(0).getStack().isEmpty(), "Unbottled beer leaked into GUI");
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
            test.useBlock(POS.north(), player);
            test.assertEquals(player.getMainHandStack().getCount(), 1, "Only one bottle may be placed");
            test.assertTrue(!menu.getSlot(1).canTakeItems(player), "Cannot remove bottle during pour");
            var lookup = test.getWorld().getRegistryManager();
            var saved = barrel.createNbt(lookup);
            var restored = ModBlocks.FERMENTATION_BARREL.createBlockEntity(barrel.getPos(), barrel.getCachedState());
            restored.read(saved, lookup);
            test.assertEquals(restored.createNbt(lookup), saved, "Must persist a running pour");
        });
        test.runAtTick(1265, () -> {
            test.assertTrue(menu.getSlot(1).getStack().isOf(item("beer")), "Tap must fill bottle");
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            test.useBlock(POS.north(), player);
            test.assertEquals(player.getInventory().count(item("beer")), 1, "Collect at tap");
            test.assertTrue(menu.getSlot(1).getStack().isEmpty(), "Bottle still present after pickup");
            test.complete();
        });
    }

    /**
     * 验证菜单取酒与桶内库存同步。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void barrelMenuCollection(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, Items.GLASS_BOTTLE.getDefaultStack());
        player.getInventory().setStack(10, Items.HONEY_BOTTLE.getDefaultStack());
        menu.quickMove(player, 2);
        menu.quickMove(player, 3);
        test.runAtTick(1206, () -> test.expectItemsAt(Items.GLASS_BOTTLE, POS.north(2), 2, 1));
        test.runAtTick(1250, () -> {
            menu.quickMove(player, 1);
            test.assertEquals(player.getInventory().count(item("mead")), 1, "Missing mead in inventory");
            test.assertTrue(menu.quickMove(player, 1).isEmpty(), "Collected a second bottle");
            test.assertTrue(menu.getSlot(0).canInsert(Items.WHEAT.getDefaultStack()), "Barrel still occupied");
            test.complete();
        });
    }

    /**
     * 验证提前放入的空瓶会在出酒后开始灌装。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void preloadedBottle(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, Items.GLASS_BOTTLE.getDefaultStack());
        menu.quickMove(player, 2);
        player.setStackInHand(Hand.MAIN_HAND, item("grape_must").getDefaultStack());
        test.useBlock(POS, player);
        test.runAtTick(1220, () -> {
            test.assertTrue(menu.quickMove(player, 1).isEmpty(), "Pour lock bypassed");
            test.setBlockState(POS, Blocks.AIR);
            test.expectItemsAt(Items.GLASS_BOTTLE, POS, 2, 1);
            test.dontExpectItemAt(item("grape_wine"), POS, 2);
            test.complete();
        });
    }

    /**
     * 检查酿酒桶对投料和容器的限制。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelInputs(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new BarrelScreenHandler(1, player.getInventory(), barrel);
        var cabbage = ModItems.CABBAGE.get().getDefaultStack();
        player.getInventory().setStack(9, cabbage);
        test.assertTrue(!menu.getSlot(0).canInsert(cabbage) && menu.quickMove(player, 2).isEmpty(),
                "Brewing slot accepted food");
        player.setStackInHand(Hand.MAIN_HAND, cabbage.copy());
        test.useBlock(POS, player);
        test.assertEquals(player.getInventory().count(ModItems.CABBAGE.get()), 2, "Brewing lid took cabbage");
        test.setBlockState(POS, ModBlocks.FOOD_FERMENTATION_BARREL);
        PreservingBlockEntity food = test.getBlockEntity(POS);
        var fermentation = new FermentationScreenHandler(2, player.getInventory(), food);
        test.assertTrue(!fermentation.getSlot(0).canInsert(Items.WHEAT.getDefaultStack()), "Food barrel accepted wheat");
        fermentation.quickMove(player, 2);
        test.assertEquals(fermentation.amount(), 1, "Food barrel did not start");
        fermentation.quickMove(player, 0);
        test.assertEquals(player.getInventory().count(ModItems.CABBAGE.get()), 2, "Cancellation lost cabbage");
        test.assertTrue(!fermentation.getSlot(1).hasStack(), "Cancellation exposed a duplicate");
        test.complete();
    }

    /**
     * 验证食物发酵完成后不会把产物再次当作原料。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void fermentOnce(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FOOD_FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new FermentationScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, new ItemStack(ModItems.CABBAGE.get(), 2));
        menu.quickMove(player, 2);
        test.assertEquals(player.getInventory().count(ModItems.CABBAGE.get()), 0, "Input duplicated");
        test.assertEquals(menu.amount(), 2, "Batch size");
        player.getInventory().offerOrDrop(menu.getSlot(0).takeStack(1));
        test.assertEquals(menu.amount(), 1, "Partial withdrawal cancelled the batch");
        test.runAtTick(1220, () -> {
            test.assertTrue(!menu.getSlot(0).canInsert(ModItems.CABBAGE.get().getDefaultStack()), "Output overwritten");
            menu.quickMove(player, 1);
            test.assertTrue(menu.quickMove(player, 1).isEmpty(), "Collected twice");
            test.assertEquals(player.getInventory().count(item("sauerkraut")), 1, "One finished serving");
            test.assertEquals(player.getInventory().count(ModItems.CABBAGE.get()), 1, "Incorrect input consumption");
            test.complete();
        });
    }

    /**
     * 核对整批发酵产量与原料数量的关系。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void fermentationBatchYield(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FOOD_FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new FermentationScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, new ItemStack(item("soybean"), 3));
        menu.quickMove(player, 2);
        player.getInventory().setStack(9, new ItemStack(item("soybean"), 2));
        menu.quickMove(player, 2);
        test.assertEquals(menu.amount(), 5, "Batch did not merge");
        test.runAtTick(1220, () -> {
            menu.quickMove(player, 1);
            test.assertEquals(player.getInventory().count(item("fermented_beans")), 5, "Expected beans, not soy sauce");
            test.complete();
        });
    }

    /**
     * 验证投料上限能保证产物装入一个槽位。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void fermentationOutputCapacity(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FOOD_FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new FermentationScreenHandler(1, player.getInventory(), barrel);
        var beans = item("fermented_beans");
        int capacity = item("soy_sauce").getDefaultStack().getMaxCount() / 2;
        player.getInventory().setStack(9, new ItemStack(beans, capacity + 1));
        menu.quickMove(player, 2);
        test.assertEquals(menu.amount(), capacity, "Output would overflow");
        test.assertEquals(player.getInventory().count(beans), 1, "Excess input lost");
        test.assertTrue(menu.quickMove(player, 2).isEmpty(), "Full batch accepted more input");
        test.runAtTick(1220, () -> {
            menu.quickMove(player, 1);
            test.assertEquals(player.getInventory().count(item("soy_sauce")), capacity * 2, "Incorrect recipe yield");
            test.complete();
        });
    }

    /**
     * 验证风干架支持取消退料，并按统一的投入、等待、领取流程完成加工。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 700)
    public void dryAutomatically(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.DRYING_RACK);
        player.setStackInHand(Hand.MAIN_HAND, ModItems.TOMATO.get().getDefaultStack());
        test.useBlock(POS, player);
        player.setSneaking(true);
        test.useBlock(POS, player);
        test.assertEquals(player.getInventory().count(ModItems.TOMATO.get()), 1, "Cancel should return input");
        player.setSneaking(false);
        test.useBlock(POS, player);
        PreservingBlockEntity rack = test.getBlockEntity(POS);
        test.assertTrue(rack.displayStack(0).isOf(ModItems.TOMATO.get()), "Rack must show tomato");
        test.runAtTick(620, () -> {
            test.assertTrue(rack.displayStack(0).isOf(item("dried_tomato")), "Rack must show result");
            test.useBlock(POS, player);
            test.assertTrue(rack.displayStack(0).isEmpty(), "Rack must clear after pickup");
            test.assertEquals(player.getInventory().count(item("dried_tomato")), 1,
                    "Drying rack should finish automatically");
            test.complete();
        });
    }

    /**
     * 验证单层风干架叠放为双层时的状态。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void stackDryingTrays(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.DRYING_RACK);
        PreservingBlockEntity rack = test.getBlockEntity(POS);
        var pos = test.getAbsolutePos(POS);
        var top = new BlockHitResult(Vec3d.ofBottomCenter(pos).add(0, 1, 0), Direction.UP, pos, false);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(item("grape"), 5));
        for (int i = 0; i < 5; i++) test.useBlock(POS, player);
        test.assertEquals(player.getMainHandStack().getCount(), 1, "Fifth input must stay in hand");
        for (int i = 0; i < 4; i++) test.assertTrue(rack.displayStack(i).isOf(item("grape")), "Lower tray");

        test.runAtTick(60, () -> {
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModBlocks.DRYING_RACK, 2));
            test.useBlock(POS, player, new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
            test.assertEquals(test.getBlockState(POS).get(DryingRackBlock.LAYERS), 2, "Second layer");
            test.assertEquals(player.getMainHandStack().getCount(), 1, "Stacking cost");
            test.assertTrue(test.getBlockEntity(POS) == rack, "Stacking reset the batch");
            test.useBlock(POS, player, top);
            test.assertTrue(test.getBlockState(POS.up()).isOf(ModBlocks.DRYING_RACK), "Third tray above");
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(item("brine"), 2));
            test.useBlock(POS, player, top);
            test.useBlock(POS, player, top);
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.TOMATO.get(), 2));
            test.useBlock(POS, player, top);
            test.useBlock(POS, player, top);
            test.assertTrue(rack.displayStack(4).isOf(item("brine")) && rack.displayStack(7).isOf(ModItems.TOMATO.get()),
                    "Upper tray must show mixed ingredients");

            var lookup = test.getWorld().getRegistryManager();
            var saved = rack.createNbt(lookup);
            var restored = ModBlocks.DRYING_RACK.createBlockEntity(pos, rack.getCachedState());
            restored.read(saved, lookup);
            test.assertEquals(restored.createNbt(lookup), saved, "Save and reload all eight slots");
        });
        test.runAtTick(620, () -> {
            test.assertTrue(rack.displayStack(0).isOf(item("raisins")) && rack.displayStack(4).isOf(item("brine")),
                    "Second layer inherited first timer");
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("raisins")), 4, "Collect entire lower tray");
            test.assertTrue(rack.displayStack(4).isOf(item("brine")), "Lower harvest changed upper tray");
        });
        test.runAtTick(680, () -> {
            for (int i = 0; i < 4; i++) test.assertTrue(rack.displayStack(i).isEmpty(), "Lower tray not cleared");
            test.assertTrue(rack.displayStack(4).isOf(item("sea_salt")) && rack.displayStack(7).isOf(item("dried_tomato")),
                    "Upper tray did not finish");
            test.useBlock(POS, player, top);
            test.assertEquals(player.getInventory().count(item("sea_salt")), 8, "Lost multi-count outputs");
            test.assertEquals(player.getInventory().count(item("dried_tomato")), 2, "Missing dried tomatoes");
            test.complete();
        });
    }

    /**
     * 验证风干架各槽位独立处理食材。
     *
     * @param test 本次测试独立的世界和断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 720)
    public void separateTraySlots(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.DRYING_RACK.getDefaultState().with(DryingRackBlock.LAYERS, 2));
        PreservingBlockEntity rack = test.getBlockEntity(POS);
        var pos = test.getAbsolutePos(POS);
        var east = new BlockHitResult(Vec3d.ofCenter(pos).add(.25, 0, -.25), Direction.UP, pos, false);
        player.setStackInHand(Hand.MAIN_HAND, item("grape").getDefaultStack());
        test.useBlock(POS, player);
        test.runAtTick(80, () -> {
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(item("tea"), 2));
            test.useBlock(POS, player, east);
            test.useBlock(POS, player);
            player.setSneaking(true);
            test.useBlock(POS, player, east);
            player.setSneaking(false);
            test.assertEquals(player.getInventory().count(item("tea")), 1, "Return one tea leaf");
            player.getInventory().selectedSlot = 1;
            test.assertTrue(player.getMainHandStack().isEmpty(), "Collect with an empty hand");
            test.assertTrue(rack.displayStack(1).isEmpty() && rack.displayStack(2).isOf(item("tea")),
                    "Cancel must target just one position");
        });
        test.runAtTick(620, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("raisins")), 1, "Collect only ready items");
            test.assertTrue(rack.displayStack(2).isOf(item("tea")), "Younger batch should still be drying");
            test.getWorld().breakBlock(pos, true);
            test.expectItemsAt(item("tea"), POS, 2, 1);
            test.dontExpectItemAt(item("black_tea_leaves"), POS, 2);
            test.expectItemsAt(ModBlocks.DRYING_RACK.asItem(), POS, 2, 2);
            test.complete();
        });
    }

    /**
     * 验证农夫乐事煎锅能接受藕片，并按营火烹饪配方产出脆藕片。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void fryLotus(TestContext test) {
        test.setBlockState(POS.down(), STOVE.get().getDefaultState().with(Properties.LIT, true));
        test.setBlockState(POS, SKILLET.get());
        SkilletBlockEntity skillet = test.getBlockEntity(POS);
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var rest = skillet.addItemToCook(item("lotus_slices").getDefaultStack(), player);
        test.assertTrue(rest.isEmpty(), "Skillet rejected lotus slices");
        // 在 400 刻配方时长后留出出锅时间，在煎锅周围 5 格内检查成品。
        test.runAtTick(450, () -> {
            test.expectItemsAt(item("lotus_chips"), POS, 5, 1);
            test.complete();
        });
    }

    /**
     * 验证加工中的批次能完整读写存档，拆除时只掉原料，不提前掉落成品。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakDuringPreservation(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.FOOD_FERMENTATION_BARREL);
        PreservingBlockEntity barrel = test.getBlockEntity(POS);
        var menu = new FermentationScreenHandler(1, player.getInventory(), barrel);
        player.getInventory().setStack(9, item("cucumber").getDefaultStack());
        menu.quickMove(player, 2);
        test.assertTrue(player.getInventory().getStack(9).isEmpty(), "Input was not taken");
        // 等首次 20 刻进度更新后再保存，避免只验证刚投料时的初始值。
        test.runAtTick(25, () -> {
            var lookup = test.getWorld().getRegistryManager();
            var batch = test.getBlockEntity(POS);
            var saved = batch.createNbt(lookup);
            var restored = ModBlocks.FOOD_FERMENTATION_BARREL.createBlockEntity(batch.getPos(), batch.getCachedState());
            restored.read(saved, lookup);
            test.assertEquals(restored.createNbt(lookup), saved, "Round-trip must preserve remaining time and items");
            test.setBlockState(POS, Blocks.AIR);
            test.expectItemsAt(item("cucumber"), POS, 2, 1);
            test.dontExpectItemAt(item("pickled_cucumber"), POS, 2);
            test.complete();
        });
    }

    /**
     * 验证蒸笼只累计正下方炉灶点燃的时间，断火后可继续蒸制。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 800)
    public void steamRequiresHeat(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.BAMBOO_STEAMER);
        player.setStackInHand(Hand.MAIN_HAND, item("raw_pork_bun").getDefaultStack());
        test.useBlock(POS, player);
        var stove = STOVE.get().getDefaultState();
        // 先空置下方，再加热 5 秒后熄火。
        test.runAtTick(65, () -> test.setBlockState(POS.down(), stove.with(Properties.LIT, true)));
        test.runAtTick(165, () -> test.setBlockState(POS.down(), stove.with(Properties.LIT, false)));
        test.runAtTick(425, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("pork_bun")), 0, "Unlit stove heated steamer");
            test.setBlockState(POS.down(), stove.with(Properties.LIT, true));
        });
        // 复火 13 秒时尚未蒸熟，可排除空置期间也在计时的情况。
        test.runAtTick(685, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("pork_bun")), 0, "Steamer counted time without heat");
        });
        test.runAtTick(745, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("pork_bun")), 1,
                    "Expected one pork bun after reheating");
            test.complete();
        });
    }

    /**
     * 验证木熏柜不再绑定营火类型，投入后按配方时长自动完成。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 700)
    public void smokeAutomatically(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.SMOKEHOUSE);
        player.setStackInHand(Hand.MAIN_HAND, Items.SALMON.getDefaultStack());
        test.useBlock(POS, player);
        test.runAtTick(620, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("smoked_salmon")), 1,
                    "Smokehouse should finish automatically");
            test.complete();
        });
    }

    /**
     * 验证冰桶统一采用投入后自动加工的流程，完成后右键取出成品。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 180)
    public void churnAutomatically(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.ICE_CHURN);
        player.setStackInHand(Hand.MAIN_HAND, item("glow_mix").getDefaultStack());
        test.useBlock(POS, player);
        test.runAtTick(120, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("glow_sorbet")), 1,
                    "Automatic churn did not produce sorbet");
            test.complete();
        });
    }

    /**
     * 检查每种冰淇淋浆都能在冰桶中制成同口味的甜点，食用后返还碗。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void iceCreamFlavors(TestContext test) {
        var world = test.getWorld();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        /** 测试口味对应的成品 ID 和两种原料。 */
        record Flavor(String id, Item first, Item second) {}
        for (var sample : List.of(
                new Flavor("berry", item("blueberry"), Items.SUGAR),
                new Flavor("chocolate", item("cocoa_powder"), Items.SUGAR),
                new Flavor("mint", item("mint"), Items.COCOA_BEANS),
                new Flavor("grape", item("grape"), Items.SUGAR),
                new Flavor("watermelon", Items.MELON_SLICE, Items.SUGAR),
                new Flavor("matcha_red_bean", item("tea"), item("red_bean")),
                new Flavor("coffee_cookie", item("roasted_coffee"), Items.COOKIE),
                new Flavor("salted_honey", item("sea_salt"), Items.HONEY_BOTTLE),
                new Flavor("ube", item("ube"), Items.SUGAR),
                new Flavor("chorus", Items.CHORUS_FRUIT, Items.SUGAR),
                new Flavor("sweet_corn", item("corn"), Items.SUGAR))) {
            String flavor = sample.id();
            var grid = CraftingRecipeInput.create(2, 2, List.of(item("cream").getDefaultStack(),
                    sample.first().getDefaultStack(), sample.second().getDefaultStack(), Items.BOWL.getDefaultStack()));
            var crafting = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world)
                    .orElseThrow().value();
            var mix = crafting.craft(grid, world.getRegistryManager());
            test.assertTrue(mix.isOf(item(flavor + "_mix")) && mix.getCount() == 1, "Mix: " + flavor);
            if (sample.second() == Items.HONEY_BOTTLE) {
                test.assertTrue(crafting.getRemainder(grid).get(2).isOf(Items.GLASS_BOTTLE), "Missing honey bottle");
            }
            var input = new SingleStackRecipeInput(mix);
            var recipe = world.getRecipeManager().getFirstMatch(PreservingRecipe.Method.CHURNING.type(), input, world)
                    .orElseThrow().value();
            var serving = recipe.craft(input, world.getRegistryManager());
            test.assertEquals(recipe.getCookingTime(), 100, "Churn time: " + flavor);
            test.assertTrue(serving.isOf(item(flavor + "_ice_cream")) && serving.getCount() == 1, flavor);
            test.assertTrue(serving.finishUsing(world, player).isOf(Items.BOWL), "Missing bowl: " + flavor);
        }
        test.complete();
    }

    /**
     * 验证两瓶牛奶合成鲜奶油后返还两个空瓶，乳制饮品喝完也会返还玻璃瓶。
     *
     * @param test 框架提供的服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dairyAndContainers(TestContext test) {
        var world = test.getWorld();
        var milk = ModItems.MILK_BOTTLE.get();
        // 两瓶奶分槽放入，才能逐槽检查空瓶是否全部返还。
        var input = CraftingRecipeInput.create(2, 1, List.of(milk.getDefaultStack(), milk.getDefaultStack()));
        var cream = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, input, world).orElseThrow().value();
        test.assertTrue(cream.craft(input, world.getRegistryManager()).isOf(item("cream")), "Wrong cream recipe");
        var remaining = cream.getRemainder(input);
        test.assertTrue(remaining.size() == 2 && remaining.stream().allMatch(s -> s.isOf(Items.GLASS_BOTTLE)),
                "Cream should return both bottles");
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        // 巧克力牛奶另用一个玻璃瓶盛装，原奶瓶在合成时就要返还。
        var grid = CraftingRecipeInput.create(3, 1, List.of(item("cocoa_powder").getDefaultStack(),
                milk.getDefaultStack(), Items.GLASS_BOTTLE.getDefaultStack()));
        var chocolateMilk = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world).orElseThrow().value();
        test.assertTrue(chocolateMilk.craft(grid, world.getRegistryManager()).isOf(item("chocolate_milk"))
                && chocolateMilk.getRemainder(grid).get(1).isOf(Items.GLASS_BOTTLE), "Chocolate milk bottle");
        // 乳饮料喝完后只留下盛装成品的玻璃瓶。
        for (String id : List.of("eggnog", "golden_milk", "mint_milk", "berry_shake", "chocolate_milk")) {
            test.assertTrue(item(id).getDefaultStack().finishUsing(world, player).isOf(Items.GLASS_BOTTLE), id);
        }
        test.complete();
    }

    /**
     * 检查可可豆直磨、三种基础巧克力的出锅数量和两种草莓配方的区分。
     *
     * @param test 提供已加载配方的测试世界和断言，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 80)
    public void chocolateMaking(TestContext test) {
        var world = test.getWorld();
        var recipes = world.getRecipeManager();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.COFFEE_GRINDER);
        player.setStackInHand(Hand.MAIN_HAND, Items.COCOA_BEANS.getDefaultStack());
        test.useBlock(POS, player);
        // 基础配方只改变第三格，黑巧克力的两份可可粉必须分槽放置。
        record Bar(String id, Item extra) {}
        for (var bar : List.of(new Bar("chocolate_bar", ModItems.MILK_BOTTLE.get()),
                new Bar("dark_chocolate", item("cocoa_powder")), new Bar("white_chocolate", item("cream")))) {
            var slots = new ItemStackHandler(6);
            slots.setStackInSlot(0, item("cocoa_powder").getDefaultStack());
            slots.setStackInSlot(1, Items.SUGAR.getDefaultStack());
            slots.setStackInSlot(2, bar.extra().getDefaultStack());
            var input = new RecipeWrapper(slots);
            var pot = recipes.getFirstMatch(ModRecipeTypes.COOKING.get(), input, world).orElseThrow().value();
            var result = pot.craft(input, world.getRegistryManager());
            test.assertTrue(result.isOf(item(bar.id())) && result.getCount() == 3, bar.id());
            var berry = item("strawberry").getDefaultStack();
            var grid = CraftingRecipeInput.create(3, 1, List.of(result.copyWithCount(1), berry, berry.copy()));
            var matches = recipes.getAllMatches(RecipeType.CRAFTING, grid, world);
            test.assertEquals(matches.size(), 1, "Dipped strawberry: " + bar.id());
            var dipped = matches.getFirst().value().craft(grid, world.getRegistryManager());
            test.assertTrue(dipped.isOf(item("chocolate_strawberry")) && dipped.getCount() == 2, bar.id());
        }
        var flavor = CraftingRecipeInput.create(2, 1, List.of(item("white_chocolate").getDefaultStack(),
                item("strawberry").getDefaultStack()));
        test.assertTrue(recipes.getFirstMatch(RecipeType.CRAFTING, flavor, world).orElseThrow().value()
                .craft(flavor, world.getRegistryManager()).isOf(item("strawberry_chocolate")), "Strawberry bar");
        // 研磨耗时两秒，等抽屉伸出后取粉。
        test.runAtTick(45, () -> {
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("cocoa_powder")), 2, "Powder per cocoa bean");
            test.complete();
        });
    }

    /**
     * 用实际预约刻验证研磨产量和单份、双份咖啡粉的配方。
     * @param test 测试世界和断言，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void grindCoffee(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        test.setBlockState(POS, ModBlocks.COFFEE_GRINDER);
        player.setStackInHand(Hand.MAIN_HAND, item("coffee").getDefaultStack());
        test.useBlock(POS, player);
        test.assertTrue(player.getMainHandStack().isOf(item("coffee")), "Raw beans bypassed roasting");
        player.setStackInHand(Hand.MAIN_HAND, item("roasted_coffee").getDefaultStack());
        test.useBlock(POS, player);
        test.assertTrue(player.getMainHandStack().isEmpty(), "Grinder ignored roast");
        test.runAtTick(45, () -> {
            test.useBlock(POS, player);
            test.useBlock(POS, player);
            test.assertEquals(player.getInventory().count(item("ground_coffee")), 2, "Yield per roast");
            var world = test.getWorld();
            // 奶咖用一格咖啡粉做拿铁，分两格放粉则转为澳白。
            var milk = Registries.ITEM.get(Identifier.of("farmersdelight", "milk_bottle")).getDefaultStack();
            var powder = item("ground_coffee").getDefaultStack();
            var bottle = Items.GLASS_BOTTLE.getDefaultStack();
            var singleShot = CraftingRecipeInput.create(3, 1, List.of(powder, bottle, milk));
            var doubleShot = CraftingRecipeInput.create(2, 2, List.of(powder, bottle, milk, powder.copy()));
            var recipes = world.getRecipeManager();
            // 旧配方保留可可豆，同时允许直接使用现磨可可粉。
            for (var cocoa : List.of(Items.COCOA_BEANS, item("cocoa_powder"))) {
                var mocha = CraftingRecipeInput.create(2, 2, List.of(powder, bottle, milk, cocoa.getDefaultStack()));
                test.assertTrue(recipes.getFirstMatch(CoffeeRecipe.TYPE, mocha, world).orElseThrow().value()
                        .craft(mocha, world.getRegistryManager()).isOf(item("mocha")), "Mocha with " + cocoa);
            }
            var latte = recipes.getFirstMatch(CoffeeRecipe.TYPE, singleShot, world).orElseThrow();
            var flatWhite = recipes.getFirstMatch(CoffeeRecipe.TYPE, doubleShot, world).orElseThrow();
            test.assertTrue(latte.value().getResult(world.getRegistryManager()).isOf(item("latte")), "Single shot");
            test.assertTrue(flatWhite.value().getResult(world.getRegistryManager()).isOf(item("flat_white")), "Double shot");
            test.complete();
        });
    }

    /**
     * 用真实菜单逐杯检查配方、点火门槛、返瓶与出杯保护。
     * @param test 测试世界与断言上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void coffeeMachine(TestContext test) {
        var world = test.getWorld();
        var pos = test.getAbsolutePos(POS);
        test.setBlockState(POS, ModBlocks.COFFEE_MACHINE);
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        player.setPosition(Vec3d.ofCenter(pos.up()));
        var hit = new BlockHitResult(Vec3d.ofCenter(pos), Direction.NORTH, pos, false);
        var machine = (CoffeeMachineBlockEntity) world.getBlockEntity(pos);
        var menu = new CoffeeMachineScreenHandler(1, player.getInventory(), machine);
        menu.getSlot(0).setStack(item("ground_coffee").getDefaultStack());
        menu.getSlot(1).setStack(Items.GLASS_BOTTLE.getDefaultStack());
        // 完整配方也不能在冷炉中加工。
        for (int i = 0; i < CoffeeMachineBlockEntity.BREW_TICKS; i++) {
            CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
        }
        test.assertTrue(!menu.canUse(player) && menu.getSlot(0).hasStack(), "Cold burner");
        var lighter = Items.FLINT_AND_STEEL.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, lighter);
        world.getBlockState(pos).onUseWithItem(lighter, world, player, Hand.MAIN_HAND, hit);
        test.assertTrue(menu.canUse(player) && lighter.getDamage() == 1, "Ignition");
        var manager = world.getRecipeManager();
        var drinks = manager.listAllOfType(CoffeeRecipe.TYPE);
        test.assertEquals(drinks.size(), 24, "Coffee menu");
        test.assertEquals(menu.slots.size(), 7 + 36, "Only one output slot");
        // 所有咖啡机成品都应可以饮用且各自拥有独立配方。
        var coffeeResults = new java.util.HashSet<Item>();
        // 模拟旧版回收格中的空桶，读档后第一次点火只应退回一次。
        var legacy = new net.minecraft.inventory.SimpleInventory(8);
        legacy.setStack(7, new ItemStack(Items.BUCKET, 2));
        var oldSave = new net.minecraft.nbt.NbtCompound();
        net.minecraft.inventory.Inventories.writeNbt(oldSave, legacy.getHeldStacks(), world.getRegistryManager());
        machine.read(oldSave, world.getRegistryManager());
        CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
        CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
        var migrated = world.getEntitiesByClass(ItemEntity.class, new Box(pos).expand(1),
                drop -> drop.getStack().isOf(Items.BUCKET));
        test.assertEquals(migrated.stream().mapToInt(drop -> drop.getStack().getCount()).sum(), 2, "Legacy returns");
        migrated.forEach(ItemEntity::discard);
        // 倒序投料，确认只按内容匹配，且无工作台旁路。
        for (var entry : drinks) {
            var recipe = entry.value();
            test.assertTrue(coffeeResults.add(recipe.getResult(world.getRegistryManager()).getItem()),
                    "Duplicate coffee " + entry.id());
            var ingredients = recipe.getIngredients().reversed();
            // 逐杯检查配方候选，确保 JEI 不会显示整豆，也不能跳过研磨。
            test.assertTrue(ingredients.stream().anyMatch(i -> i.test(item("ground_coffee").getDefaultStack())),
                    "Missing grounds " + entry.id());
            test.assertTrue(ingredients.stream().noneMatch(i -> i.test(item("roasted_coffee").getDefaultStack())
                    || i.test(item("coffee").getDefaultStack())), "Whole beans accepted " + entry.id());
            var stacks = ingredients.stream().map(i -> i.getMatchingStacks()[0].copy()).toList();
            var input = CraftingRecipeInput.create(stacks.size(), 1, stacks);
            test.assertEquals(manager.getAllMatches(CoffeeRecipe.TYPE, input, world).size(), 1, "Conflict " + entry.id());
            test.assertTrue(manager.getFirstMatch(RecipeType.CRAFTING, input, world).isEmpty(), "Workbench " + entry.id());
            for (int slot = 0; slot < stacks.size(); slot++) menu.getSlot(slot).setStack(stacks.get(slot));
            // 菜单关闭也要继续萃取，最后一刻前不得扣料。
            menu.onClosed(player);
            for (int tick = 1; tick < CoffeeMachineBlockEntity.BREW_TICKS; tick++) {
                CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
            }
            test.assertTrue(menu.getSlot(0).hasStack() && !menu.getSlot(6).hasStack(), "Early output " + entry.id());
            CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
            var output = menu.getSlot(6).getStack();
            test.assertTrue(output.isOf(recipe.getResult(world.getRegistryManager()).getItem())
                    && output.getItem() instanceof PlaceableDrinkItem, "Output " + entry.id());
            // 每杯逐个核对真实掉落，蜂蜜拿铁需同时退还奶瓶和蜂蜜瓶。
            var returns = world.getEntitiesByClass(ItemEntity.class, new Box(pos).expand(1), drop -> true);
            if (output.isOf(item("latte")) || output.isOf(item("honey_latte"))) {
                int expected = output.isOf(item("latte")) ? 1 : 2;
                int bottles = returns.stream().filter(drop -> drop.getStack().isOf(Items.GLASS_BOTTLE))
                        .mapToInt(drop -> drop.getStack().getCount()).sum();
                test.assertEquals(bottles, expected, "Bottle return " + entry.id());
            }
            if (output.isOf(item("americano")) || output.isOf(item("affogato"))) {
                var container = output.isOf(item("americano")) ? Items.BUCKET : Items.BOWL;
                test.assertTrue(returns.size() == 1 && returns.getFirst().getStack().isOf(container), "Bucket or bowl");
            }
            returns.forEach(ItemEntity::discard);
            menu.getSlot(6).setStack(ItemStack.EMPTY);
        }
        // 错误成品阻塞时不吞料。
        menu.getSlot(0).setStack(item("ground_coffee").getDefaultStack());
        menu.getSlot(1).setStack(Items.GLASS_BOTTLE.getDefaultStack());
        menu.getSlot(6).setStack(item("latte").getDefaultStack());
        for (int tick = 0; tick < CoffeeMachineBlockEntity.BREW_TICKS; tick++) {
            CoffeeMachineBlockEntity.tick(world, pos, world.getBlockState(pos), machine);
        }
        test.assertTrue(menu.getSlot(0).hasStack() && menu.getSlot(6).getStack().isOf(item("latte")), "Blocked");
        // 熄火后旧菜单必须立即失效。
        var shovel = Items.IRON_SHOVEL.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, shovel);
        world.getBlockState(pos).onUseWithItem(shovel, world, player, Hand.MAIN_HAND, hit);
        test.assertTrue(!menu.canUse(player), "Extinguish");
        menu.getSlot(6).setStack(ItemStack.EMPTY);
        // 重新点火后由世界正常调度，验证无需玩家开着界面。
        player.setStackInHand(Hand.MAIN_HAND, lighter);
        world.getBlockState(pos).onUseWithItem(lighter, world, player, Hand.MAIN_HAND, hit);
        test.runAtTick(50, () -> {
            var lookup = world.getRegistryManager();
            var saved = machine.createNbt(lookup);
            test.assertTrue(saved.getInt("BrewTicks") > 0, "Ticker did not resume");
            machine.read(saved, lookup);
        });
        test.runAtTick(CoffeeMachineBlockEntity.BREW_TICKS + 5, () -> {
            test.assertTrue(menu.getSlot(6).getStack().isOf(item("espresso")), "Lost brew after reload");
            test.complete();
        });
    }
}
