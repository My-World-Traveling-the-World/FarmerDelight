package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** 固定尺寸的厨锅式面板。底火循环跳动，萃取进度条和咖啡滴由实际进度驱动。 */
public final class CoffeeMachineScreen extends HandledScreen<CoffeeMachineScreenHandler> {
    /** 透明底火由 GUI 图集按动画元数据整帧播放。 */
    private static final Identifier FIRE = ModIdentifier.of("coffee_machine_flame");
    /** 进度条相对面板左边的偏移，单位像素，供 JEI 点击区域共用。 */
    public static final int BAR_X = 80;
    /** 进度条相对面板顶部的偏移，单位像素。 */
    public static final int BAR_Y = 27;
    /** 萃取槽含边框的宽度，单位像素。 */
    public static final int BAR_WIDTH = 38;
    /** 萃取槽含边框的高度，单位像素。 */
    public static final int BAR_HEIGHT = 9;

    /**
     * 沿用标准背包高度，与饮品数量无关。
     * @param handler 机器菜单，不能为 null
     * @param inventory 玩家背包，不能为 null
     * @param title 机器标题，不能为 null
     */
    public CoffeeMachineScreen(CoffeeMachineScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    /**
     * 在原料和出杯区之间显示火力及萃取进度。
     * @param ctx 绘制上下文，不能为 null
     * @param delta 当前刻插值，范围 0 到 1
     * @param mouseX 鼠标横坐标，单位像素
     * @param mouseY 鼠标纵坐标，单位像素
     */
    @Override protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        BarrelScreenDrawing.background(ctx, x, y, backgroundHeight, handler);
        int ticks = handler.brewTicks();
        // 双层铜边标记唯一的取杯位置，内侧保留原有槽位与悬停范围。
        var output = handler.getSlot(CoffeeMachineBlockEntity.DRINK);
        ctx.drawBorder(x + output.x - 3, y + output.y - 3, 22, 22, 0xff734126);
        ctx.drawBorder(x + output.x - 2, y + output.y - 2, 20, 20, 0xffefad55);
        // 完整绘制每帧，火根固定在进度条正下方。
        ctx.drawGuiTexture(FIRE, x + 91, y + 43, 16, 16);
        // 直接画出嵌入木面板的槽和琥珀色液面，避免引入熔炉图标的灰色底板。
        int left = x + BAR_X;
        int top = y + BAR_Y;
        ctx.fill(left, top, left + BAR_WIDTH, top + BAR_HEIGHT, 0xffffe9bc);
        ctx.fill(left, top, left + BAR_WIDTH - 1, top + BAR_HEIGHT - 1, 0xff593625);
        ctx.fill(left + 1, top + 1, left + BAR_WIDTH - 2, top + BAR_HEIGHT - 2, 0xff885432);
        // 扣除左侧暗边和右侧两层边框，萃取开始后至少显示一像素。
        if (ticks > 0) {
            int width = Math.ceilDiv((BAR_WIDTH - 3) * ticks, CoffeeMachineBlockEntity.BREW_TICKS);
            ctx.fill(left + 1, top + 1, left + 1 + width, top + BAR_HEIGHT - 2, 0xffed8c26);
            ctx.fill(left + 1, top + 1, left + 1 + width, top + 3, 0xffffdc72);
            // 一秒滴落一次，落点位于出杯槽左下方。
            int dropY = y + 26 + ticks % 20;
            ctx.fill(x + 121, dropY, x + 123, dropY + 5, 0xff51271d);
            ctx.fill(x + 120, dropY + 2, x + 124, dropY + 5, 0xff793820);
            ctx.fill(x + 121, dropY + 2, x + 122, dropY + 3, 0xffffbf74);
        }
    }

    /**
     * 保留原版物品悬停信息，配方浏览交给 JEI。
     * @param ctx 绘制上下文，不能为 null
     * @param mouseX 鼠标横坐标，单位像素
     * @param mouseY 鼠标纵坐标，单位像素
     * @param delta 当前刻插值，范围 0 到 1
     */
    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
