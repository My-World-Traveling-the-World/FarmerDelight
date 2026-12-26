package farmerdelight.processing;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;

final class BarrelScreenDrawing {
    private BarrelScreenDrawing() {}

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

    static void progress(DrawContext ctx, int x, int y, int percent, boolean bottling) {
        int width = 70 * percent / 100;
        int color = bottling ? 0xffffb32d : 0xff96b652;
        ctx.fill(x + 52, y + 34, x + 124, y + 42, 0xff593625);
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 41, color);
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 37, 0x66ffffff);
    }

    static void status(DrawContext ctx, TextRenderer textRenderer, Text label) {
        ctx.drawText(textRenderer, label, 88 - textRenderer.getWidth(label) / 2, 52, 0x482d1c, false);
    }
}
