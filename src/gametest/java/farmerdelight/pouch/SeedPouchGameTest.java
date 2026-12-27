package farmerdelight.pouch;

import farmerdelight.core.registry.ModIdentifier;
import farmerdelight.crop.ModCrops;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

import java.util.List;

/** 用真实物品碰撞和菜单操作验证种子袋的容量、拾取和存档。 */
public class SeedPouchGameTest implements FabricGameTest {
    private static ItemStack newPouch() {
        return Registries.ITEM.get(ModIdentifier.of("seed_pouch")).getDefaultStack();
    }

    /**
     * 用工作台实际输入验证配方，确认默认设置和禁用嵌套。
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void craftPouch(TestContext test) {
        var world = test.getWorld();
        var canvas = Registries.ITEM.get(Identifier.of("farmersdelight", "canvas"));
        var input = CraftingRecipeInput.create(3, 3, List.of(
                ItemStack.EMPTY, Items.STRING.getDefaultStack(), ItemStack.EMPTY,
                canvas.getDefaultStack(), Items.WHEAT_SEEDS.getDefaultStack(), canvas.getDefaultStack(),
                ItemStack.EMPTY, canvas.getDefaultStack(), ItemStack.EMPTY));
        var matches = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world);
        test.assertEquals(matches.size(), 1, "种子袋合成配方唯一");
        var pouch = matches.getFirst().value().craft(input, world.getRegistryManager());
        test.assertTrue(ItemStack.areEqual(pouch, newPouch()), "合成一个空袋");
        test.assertTrue(pouch.getMaxCount() == 1 && !pouch.getItem().canBeNested(), "袋子不能堆叠或嵌套");
        test.assertTrue(SeedPouchContents.of(pouch).automatic(), "默认开启自动入袋");
        test.complete();
    }

    /**
     * 验证背包已满时的拾取、禁用开关、副手收纳和打开菜单时的同步。
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void collectSeeds(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var pouch = newPouch();
        player.setStackInHand(Hand.MAIN_HAND, pouch);
        var handler = new SeedPouchScreenHandler(1, inventory);
        player.currentScreenHandler = handler;
        // 背包没有空位仍应拾取，地面堆栈处理后由原版移除实体。
        for (int i = 1; i < inventory.main.size(); i++) inventory.setStack(i, new ItemStack(Items.STONE, 64));
        var drop = new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.WHEAT_SEEDS, 63));
        drop.onPlayerCollision(player);
        test.assertTrue(drop.isRemoved(), "满背包拾取后移除掉落物");
        test.assertEquals(handler.getSlot(0).getStack().getCount(), 63, "开袋期间显示新种子");
        new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.WHEAT_SEEDS, 3)).onPlayerCollision(player);
        test.assertEquals(handler.getSlot(0).getStack().getCount(), 64, "优先合并同类");
        test.assertEquals(handler.getSlot(1).getStack().getCount(), 2, "超量另起一组");
        handler.onButtonClick(player, SeedPouchScreenHandler.TOGGLE);
        inventory.setStack(1, ItemStack.EMPTY);
        new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.WHEAT_SEEDS, 4)).onPlayerCollision(player);
        test.assertEquals(inventory.getStack(1).getCount(), 4, "关闭后正常入包");
        var second = newPouch();
        player.setStackInHand(Hand.OFF_HAND, second);
        new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.PUMPKIN_SEEDS)).onPlayerCollision(player);
        test.assertEquals(SeedPouchContents.of(second).occupied(), 1, "副手独立收纳");
        test.assertTrue(!SeedPouchContents.of(pouch).automatic(), "开关互不影响");
        test.assertTrue(!SeedPouchContents.accepts(second) && !SeedPouchContents.accepts(Items.STONE.getDefaultStack()),
                "拒绝容器和杂物");
        // 共用食材的豆粒和粟米同样应当能放入袋子。
        for (var crop : ModCrops.all()) {
            test.assertTrue(SeedPouchContents.accepts(crop.seeds().getDefaultStack()), "缺少种子标签 " + crop.seeds());
        }
        test.complete();
    }

    /**
     * 模拟满袋快速转移及快捷栏交换，验证格子、空位和开关同步。
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chestOperations(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var pouch = newPouch();
        player.setStackInHand(Hand.MAIN_HAND, pouch);
        var handler = new SeedPouchScreenHandler(1, inventory);
        // 填满全部 54 格，验证额外的种子仍留在背包。
        for (int i = 0; i < 54; i++) {
            inventory.setStack(9, new ItemStack(Items.MELON_SEEDS, 64));
            handler.onSlotClick(54, 0, SlotActionType.QUICK_MOVE, player);
        }
        inventory.setStack(9, new ItemStack(Items.MELON_SEEDS, 5));
        handler.onSlotClick(54, 0, SlotActionType.QUICK_MOVE, player);
        test.assertEquals(inventory.getStack(9).getCount(), 5, "第 55 组不能入袋");
        test.assertEquals(SeedPouchContents.of(pouch).occupied(), 54, "按占用格计数");
        test.assertTrue(!handler.onButtonClick(player, 2), "旧版翻页操作不再生效");
        inventory.setStack(9, ItemStack.EMPTY);
        handler.onSlotClick(0, inventory.selectedSlot, SlotActionType.SWAP, player);
        test.assertTrue(player.getMainHandStack() == pouch, "禁止数字键换走袋子");
        handler.onSlotClick(0, 1, SlotActionType.PICKUP, player);
        test.assertEquals(handler.getCursorStack().getCount(), 32, "右键取半组");
        handler.onSlotClick(54, 0, SlotActionType.PICKUP, player);
        handler.onSlotClick(1, 0, SlotActionType.QUICK_MOVE, player);
        test.assertEquals(inventory.count(Items.MELON_SEEDS), 96, "手动取出的种子留在背包");
        handler.onButtonClick(player, SeedPouchScreenHandler.TOGGLE);
        var registries = test.getWorld().getRegistryManager();
        var restored = ItemStack.fromNbt(registries, pouch.encode(registries)).orElseThrow();
        test.assertTrue(ItemStack.areEqual(pouch, restored), "顺序、空格、数量和开关存档还原");
        var buffer = new RegistryByteBuf(Unpooled.buffer(), registries);
        // 用客户端同步使用的物品包再往返一次，确保中间的空槽不导致错位。
        try {
            ItemStack.PACKET_CODEC.encode(buffer, restored);
            test.assertTrue(ItemStack.areEqual(pouch, ItemStack.PACKET_CODEC.decode(buffer)), "袋内网络同步");
        } finally {
            buffer.release();
        }
        player.setStackInHand(Hand.MAIN_HAND, restored);
        test.assertTrue(!handler.canUse(player), "主手被替换后旧菜单失效");
        var reopened = new SeedPouchScreenHandler(2, inventory);
        test.assertTrue(!reopened.automatic() && !reopened.getSlot(1).hasStack(), "保留开关和空格");
        test.assertEquals(reopened.getSlot(0).getStack().getCount(), 32, "保留半组种子");
        test.complete();
    }

    /**
     * 验证同一堆掉落物依次分给多只袋子、背包或保留在地面。
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fullPouchPickup(TestContext test) {
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var first = newPouch();
        var second = newPouch();
        inventory.setStack(0, first);
        inventory.setStack(1, second);
        // 两袋各只剩一粒同类种子的空间。
        for (var pouch : List.of(first, second)) {
            SeedPouchContents.of(pouch).insert(pouch, new ItemStack(Items.WHEAT_SEEDS, 54 * 64 - 1));
        }
        var drop = new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.WHEAT_SEEDS, 7));
        drop.onPlayerCollision(player);
        test.assertTrue(drop.isRemoved(), "背包接收两袋剩余的种子");
        test.assertEquals(inventory.count(Items.WHEAT_SEEDS), 5, "两袋各接收一粒，不重复拾取");
        // 填满背包，清出第二只袋子的一粒空间，剩余掉落物应继续留在地面。
        for (int i = 2; i < inventory.main.size(); i++) inventory.setStack(i, new ItemStack(Items.STONE, 64));
        var last = newPouch();
        inventory.setStack(1, last);
        SeedPouchContents.of(last).insert(last, new ItemStack(Items.WHEAT_SEEDS, 54 * 64 - 1));
        var partial = new ItemEntity(test.getWorld(), 0, 0, 0, new ItemStack(Items.WHEAT_SEEDS, 4));
        partial.onPlayerCollision(player);
        test.assertTrue(!partial.isRemoved() && partial.getStack().getCount() == 3, "只收走能放下的一粒");
        partial.onPlayerCollision(player);
        test.assertEquals(partial.getStack().getCount(), 3, "满袋满背包时不吞物品");
        test.complete();
    }

    /**
     * 模拟旧袋多出的第 55 组，取出一组后应补入可见格子且不产生副本。
     * @param test 服务端测试上下文，不能为 null
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void legacyPouch(TestContext test) {
        var registries = test.getWorld().getRegistryManager();
        var pouch = newPouch();
        SeedPouchContents.of(pouch).insert(pouch, new ItemStack(Items.MELON_SEEDS, 54 * 64));
        // 用旧存档组件格式构造超额袋子，正常操作不能创建这种库存。
        var encoded = (NbtCompound) pouch.encode(registries);
        var component = encoded.getCompound("components").getCompound("harvestkit:seed_pouch");
        var stacks = (NbtList) component.get("stacks");
        stacks.add(new ItemStack(Items.WHEAT_SEEDS, 8).encode(registries));
        var restored = ItemStack.fromNbt(registries, encoded).orElseThrow();
        var player = test.createMockPlayer(GameMode.SURVIVAL);
        player.setStackInHand(Hand.MAIN_HAND, restored);
        var handler = new SeedPouchScreenHandler(1, player.getInventory());
        test.assertTrue(!handler.getSlot(0).canInsert(Items.WHEAT_SEEDS.getDefaultStack()), "超额时只允许取出");
        handler.onSlotClick(0, 0, SlotActionType.QUICK_MOVE, player);
        test.assertEquals(player.getInventory().count(Items.MELON_SEEDS), 64, "每次只转移选中一组");
        test.assertEquals(SeedPouchContents.of(restored).occupied(), 54, "回到正常容量");
        test.assertEquals(handler.getSlot(53).getStack().getCount(), 8, "旧袋多出的种子进入可见格子");
        test.assertTrue(handler.getSlot(53).canInsert(Items.WHEAT_SEEDS.getDefaultStack()), "恢复手动存入");
        test.complete();
    }
}
