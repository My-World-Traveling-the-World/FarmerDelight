package farmerdelight.processing;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public final class BarrelScreen extends HandledScreen<BarrelScreenHandler> {
    public BarrelScreen(BarrelScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight += BarrelScreenHandler.STORAGE_HEIGHT;
        playerInventoryTitleY += BarrelScreenHandler.STORAGE_HEIGHT;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        BarrelScreenDrawing.background(ctx, x, y, backgroundHeight, handler);
        // 十二个刻度分别代表一瓶，和发酵、灌装的进度条分开。
        ctx.fill(x + 8, y + 66, x + 168, y + 94, 0xffffdfaa);
        ctx.fill(x + 8, y + 65, x + 168, y + 93, 0xff573629);
        int tint = BarrelRenderer.AMBER;
        for (int i = 0; i < PreservingBlockEntity.CAPACITY; i++) {
            int left = x + 11 + 13 * i;
            ctx.fill(left, y + 83, left + 11, y + 90, 0xff301f1c);
            if (i < handler.amount()) {
                ctx.fill(left, y + 83, left + 11, y + 90, tint);
                ctx.fill(left, y + 83, left + 11, y + 85, 0x65ffffff);
            }
        }
        if (!handler.getSlot(1).hasStack()) {
            ctx.drawItem(Items.GLASS_BOTTLE.getDefaultStack(), x + 134, y + 30);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 200);
            ctx.fill(x + 134, y + 30, x + 150, y + 46, 0x99a68565);
            ctx.getMatrices().pop();
        }
        int percent = switch (handler.status()) {
            case 2, 4 -> 100;
            default -> handler.progress();
        };
        BarrelScreenDrawing.progress(ctx, x, y, percent, handler.status() == 3);
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        super.drawForeground(ctx, mouseX, mouseY);
        Text contents = handler.amount() == 0 ? Text.translatable("screen.harvestkit.barrel.empty")
                : handler.wine().getName();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(contents.getString(), 150), 13, 70, 0xffffdfab, false);
        Text label = Text.translatable("screen.harvestkit.barrel." + handler.status());
        if (handler.status() == 1 || handler.status() == 3) {
            label = label.copy().append("  " + handler.progress() + "%");
        }
        if ((handler.status() == 0 || handler.status() == 2) && handler.getSlot(1).hasStack()
                && !handler.getSlot(1).getStack().isOf(Items.GLASS_BOTTLE)) {
            label = Text.translatable("screen.harvestkit.barrel.filled");
        }
        BarrelScreenDrawing.status(ctx, textRenderer, label);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
        if (handler.amount() > 0 && isPointWithinBounds(8, 65, 160, 28, mouseX, mouseY)) {
            ctx.drawTooltip(textRenderer, handler.wine().getName(), mouseX, mouseY);
        }
    }
}
