package farmerdelight.processing;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;

/** 为酿酒桶和食品发酵桶共用面板、进度条与状态文字布局。 */
final class BarrelScreenDrawing {
    private BarrelScreenDrawing() {}

    /**
     * 按菜单实际槽位布局绘制桶界面底板。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param x 绘制起点横坐标，单位为像素
     * @param y 绘制起点纵坐标，单位为像素
     * @param backgroundHeight 面板总高度，单位为像素，须为正
     * @param handler 与界面绑定的菜单，不能为 null
     */
    static void background(DrawContext ctx, int x, int y, int backgroundHeight, ScreenHandler handler) {
        ctx.fill(x, y, x + 176, y + backgroundHeight, 0xff241911);
        ctx.fill(x + 1, y + 1, x + 175, y + backgroundHeight - 1, 0xff866047);
        ctx.fill(x + 1, y + 1, x + 173, y + backgroundHeight - 3, 0xffffebbd);
        ctx.fill(x + 3, y + 3, x + 173, y + backgroundHeight - 3, 0xffdcb987);
        for (var slot : handler.slots) {
            int left = x + slot.x, top = y + slot.y;
            ctx.fill(left - 1, top - 1, left + 17, top + 17, 0xffffe9bc);
            ctx.fill(left - 1, top - 1, left + 16, top + 16, 0xff674631);
            ctx.fill(left, top, left + 16, top + 16, 0xffa68565);
        }
    }

    /**
     * 将加工或灌装百分比映射到进度条。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param x 绘制起点横坐标，单位为像素
     * @param y 绘制起点纵坐标，单位为像素
     * @param percent 完成百分比，范围为 0 到 100
     * @param bottling 是否使用灌装时的进度样式
     */
    static void progress(DrawContext ctx, int x, int y, int percent, boolean bottling) {
        // 扣除边框后可填充 70 像素，灌装用琥珀色区分普通加工。
        int width = 70 * percent / 100;
        int color = bottling ? 0xffffb32d : 0xff96b652;
        ctx.fill(x + 52, y + 34, x + 124, y + 42, 0xff593625);
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 41, color);
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 37, 0x66ffffff);
    }

    /**
     * 在桶界面显示当前操作提示。
     *
     * @param ctx 本帧界面绘制上下文，不能为 null
     * @param textRenderer 客户端文字渲染器，不能为 null
     * @param label 当前阶段的提示文本，不能为 null
     */
    static void status(DrawContext ctx, TextRenderer textRenderer, Text label) {
        ctx.drawText(textRenderer, label, 88 - textRenderer.getWidth(label) / 2, 52, 0x482d1c, false);
    }
}
