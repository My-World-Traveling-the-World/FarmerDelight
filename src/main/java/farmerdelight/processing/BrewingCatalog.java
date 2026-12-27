package farmerdelight.processing;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;

/** 从客户端收到的酿酒配方构建只读酒谱，翻页不触碰服务端库存。 */
final class BrewingCatalog {
    /** 每页六款，保证面板能在背包高度内完整展示。 */
    private static final int PAGE_SIZE = 6;
    /** 面板宽度，单位为界面像素，覆盖两列物品名称和耗时。 */
    private static final int WIDTH = 300;
    /** 相邻条目的纵向间距，单位为界面像素。 */
    private static final int ROW_HEIGHT = 24;

    /** 一行酒谱保留标签的所有候选原料，以便轮播展示。 */
    private record Entry(ItemStack[] inputs, ItemStack drink, int seconds) {}

    private final List<Entry> entries;
    private int page;

    /**
     * 打开桶时按创造栏物品顺序整理酒谱，忽略数据包里无法解析的配料。
     *
     * @param world 玩家打开桶时所在的客户端世界，不能为 null
     */
    BrewingCatalog(World world) {
        entries = world.getRecipeManager().listAllOfType(PreservingRecipe.Method.BREWING.type()).stream()
                .map(recipe -> recipe.value())
                .filter(recipe -> !recipe.isEmpty())
                // 设备每秒推进 20 刻，不足一秒的尾数向上取整。
                .map(recipe -> new Entry(recipe.getIngredients().getFirst().getMatchingStacks(),
                        recipe.getResult(world.getRegistryManager()), Math.ceilDiv(recipe.getCookingTime(), 20)))
                .filter(entry -> entry.inputs.length > 0)
                .sorted(Comparator.comparingInt(entry -> Item.getRawId(entry.drink.getItem())))
                .toList();
    }

    private int pages() {
        // 即使外部数据包移除全部酒款，空页也能安全处理滚动。
        return Math.max(1, Math.ceilDiv(entries.size(), PAGE_SIZE));
    }

    /**
     * 在首尾相接的酒谱中翻页。
     *
     * @param direction 页码增量，向前为 -1，向后为 1
     */
    void turn(int direction) {
        page = Math.floorMod(page + direction, pages());
    }

    /**
     * 在酒谱入口下方绘制当前页，物品与文字都置于库存槽之上。
     *
     * @param ctx 本帧绘制上下文，不能为 null
     * @param font 客户端文字渲染器，不能为 null
     * @param centerX 菜单水平中心，单位为界面像素
     * @param top 纸张顶边纵坐标，单位为界面像素
     * @param ticks 客户端世界时间，单位为游戏刻，非负
     */
    void draw(DrawContext ctx, TextRenderer font, int centerX, int top, long ticks) {
        int left = centerX - WIDTH / 2;
        int start = page * PAGE_SIZE;
        int count = Math.min(PAGE_SIZE, entries.size() - start);
        // 页眉占 18 像素，末行下方留出 3 像素装订边。
        int bottom = top + 21 + ROW_HEIGHT * count;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, 0, 350);
        ctx.fill(left, top, left + WIDTH, bottom, 0xff47291e);
        ctx.fill(left + 2, top + 2, left + WIDTH - 2, bottom - 2, 0xff70412b);
        Text header = Text.translatable("screen.harvestkit.barrel.page", page + 1, pages());
        ctx.drawCenteredTextWithShadow(font, header, centerX, top + 5, 0xffffe4ab);
        // 每行只展示一款成酒，标签原料每秒切换一次，末页允许不足六行。
        for (int index = 0; index < count; index++) {
            Entry entry = entries.get(start + index);
            int row = top + 18 + index * ROW_HEIGHT;
            ItemStack input = entry.inputs[(int) ((ticks / 20) % entry.inputs.length)];
            ctx.fill(left + 3, row, left + WIDTH - 3, row + ROW_HEIGHT - 1, 0xffffe7bd);
            ctx.fill(left + 3, row, left + 6, row + ROW_HEIGHT - 1, BarrelRenderer.color(entry.drink));
            ctx.drawItem(input, left + 9, row + 3);
            drawName(ctx, font, input, left + 27, row, 99, 0xff573629);
            ctx.drawText(font, "→", left + 128, row + 7, 0xff975329, false);
            ctx.drawItem(entry.drink, left + 140, row + 3);
            ctx.drawItemInSlot(font, entry.drink, left + 140, row + 3);
            drawName(ctx, font, entry.drink, left + 160, row, 101, 0xff452818);
            Text time = Text.translatable("screen.harvestkit.barrel.time", entry.seconds);
            ctx.drawText(font, time, left + WIDTH - 7 - font.getWidth(time), row + 7, 0xff905428, false);
        }
        ctx.getMatrices().pop();
    }

    /**
     * 较长的译名分两行展示，保留区分酒醪和成酒的英文后缀。
     *
     * @param ctx 本帧绘制上下文，不能为 null
     * @param font 客户端文字渲染器，不能为 null
     * @param stack 酒谱中的原料或产物，不能为 null
     * @param left 名称左边缘横坐标，单位为界面像素
     * @param top 所在行的顶边纵坐标，单位为界面像素
     * @param width 文字列宽，单位为界面像素，须为正
     * @param color 文字的 ARGB 颜色
     */
    private static void drawName(DrawContext ctx, TextRenderer font, ItemStack stack,
                                 int left, int top, int width, int color) {
        var lines = font.wrapLines(stack.getName(), width);
        // 最多画两行并整体垂直居中，避免资源包中的超长译名挤进下一款酒。
        int count = Math.min(lines.size(), 2);
        int start = top + (ROW_HEIGHT - count * font.fontHeight) / 2;
        for (int index = 0; index < count; index++) {
            ctx.drawText(font, lines.get(index), left, start + index * font.fontHeight, color, false);
        }
    }
}
