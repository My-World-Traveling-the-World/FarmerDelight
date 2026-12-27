package farmerdelight.pouch;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** 便携种子箱。主手负责打开，拾取只在地面物品进入背包前触发，取出的种子留在背包里。 */
public final class SeedPouchItem extends Item {
    /** 创建不可堆叠、无耐久的空袋。 */
    public SeedPouchItem() {
        super(new Settings().maxCount(1));
    }

    /** 注册种子袋所需的物品组件及双端菜单。 */
    public static void register() {
        SeedPouchContents.register();
        SeedPouchScreenHandler.register();
    }

    /**
     * 阻止袋子进入其他限制嵌套的容器。
     * @return 始终为假
     */
    @Override
    public boolean canBeNested() {
        return false;
    }

    /**
     * 在主手打开种子袋，不提供直接播种操作。
     * @param world 玩家所在世界，不能为 null
     * @param user 使用者，不能为 null
     * @param hand 使用的手，不能为 null
     * @return 副手放行，主手打开菜单并保留原袋
     */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack pouch = user.getStackInHand(hand);
        // 副手只参与自动收纳，不抢占另一只手的交互。
        if (hand != Hand.MAIN_HAND) return TypedActionResult.pass(pouch);
        // 服务端负责绑定真实库存，客户端由开屏包创建对应菜单。
        if (!world.isClient) {
            user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id, inventory, player) -> new SeedPouchScreenHandler(id, inventory), pouch.getName()));
        }
        return TypedActionResult.success(pouch, world.isClient);
    }

    /**
     * 按快捷栏、背包、副手顺序存入已开启的袋子，剩余种子继续尝试下一个袋子。
     * @param inventory 正在拾取的玩家背包，不能为 null
     * @param stack 已通过原版拾取条件的掉落物，不能为 null
     * @return 全部入袋时为真，否则交还原版背包处理
     */
    public static boolean collect(PlayerInventory inventory, ItemStack stack) {
        // 普通掉落物不扫描背包。
        if (!SeedPouchContents.accepts(stack)) return false;
        // 跳过盔甲槽，副手排在主背包之后。
        for (int i = 0; i <= inventory.main.size(); i++) {
            ItemStack pouch = i == inventory.main.size() ? inventory.player.getOffHandStack() : inventory.main.get(i);
            if (!(pouch.getItem() instanceof SeedPouchItem)) continue;
            SeedPouchContents contents = SeedPouchContents.of(pouch);
            // 关闭收集或没有空间的袋子不影响后面的袋子。
            if (!contents.automatic() || !contents.insert(pouch, stack)) continue;
            inventory.markDirty();
            // 打开菜单期间也能拾取，立即刷新库存以免下次点击覆盖新物品。
            if (inventory.player.currentScreenHandler instanceof SeedPouchScreenHandler handler) handler.reload();
            if (stack.isEmpty()) return true;
        }
        return false;
    }

    /**
     * 在名称下空一行，显示占用组数和本袋拾取开关。
     * @param stack 当前种子袋，不能为 null
     * @param context 提示上下文，不能为 null
     * @param tooltip 待追加的提示行，不能为 null
     * @param type 提示详细程度，不能为 null
     */
    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        SeedPouchContents contents = SeedPouchContents.of(stack);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.harvestkit.seed_pouch.stored", contents.occupied()).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(contents.automatic() ? "tooltip.harvestkit.seed_pouch.on"
                : "tooltip.harvestkit.seed_pouch.off").formatted(Formatting.GRAY));
    }
}
