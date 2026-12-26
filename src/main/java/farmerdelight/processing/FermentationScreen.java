package farmerdelight.processing;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** 食品发酵界面，按输入和输出槽区分空闲、加工与待领取状态。 */
public final class FermentationScreen extends HandledScreen<FermentationScreenHandler> {
    /** 尚未投料时的提示。 */
    private static final Text IDLE = Text.translatable("gui.harvestkit.fermentation.idle");
    /** 发酵期间的提示。 */
    private static final Text WORKING = Text.translatable("gui.harvestkit.fermentation.working");
    /** 产物可以取出时的提示。 */
    private static final Text READY = Text.translatable("gui.harvestkit.fermentation.ready");

    /**
     * 将食物发酵菜单绑定到客户端界面。
     *
     * @param handler 与界面绑定的菜单，不能为 null
     * @param inventory 当前玩家背包，不能为 null
     * @param title 菜单显示标题，不能为 null
     */
    public FermentationScreen(FermentationScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    /**
     * 绘制菜单并在最上层显示悬停提示。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     * @param delta 当前游戏刻内的插值比例，范围为 0 到 1
     */
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
        var input = handler.getSlot(0).getStack();
        if (!input.isEmpty() && isPointWithinBounds(52, 34, 72, 27, mouseX, mouseY)) {
            ctx.drawTooltip(textRenderer, Text.translatable("gui.harvestkit.fermentation.batch",
                    input.getName(), handler.amount(), handler.getSlot(0).getMaxItemCount(input)), mouseX, mouseY);
        }
    }

    /**
     * 绘制槽位底板和当前批次的进度条。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param delta 当前游戏刻内的插值比例，范围为 0 到 1
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     */
    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        BarrelScreenDrawing.background(ctx, x, y, backgroundHeight, handler);
        int percent = handler.getSlot(1).hasStack() ? 100 : handler.progress();
        BarrelScreenDrawing.progress(ctx, x, y, percent, false);
    }

    /**
     * 在标题下显示设备状态和批次信息。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     */
    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        super.drawForeground(ctx, mouseX, mouseY);
        Text label = IDLE;
        if (handler.getSlot(1).hasStack()) {
            label = READY;
        } else if (handler.getSlot(0).hasStack()) {
            label = WORKING.copy().append("  " + handler.progress() + "%");
        }
        BarrelScreenDrawing.status(ctx, textRenderer, label);
    }
}
