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
        ctx.fill(x, y, x + 176, y + backgroundHeight, 0xff241911);
        ctx.fill(x + 1, y + 1, x + 175, y + backgroundHeight - 1, 0xff866047);
        ctx.fill(x + 1, y + 1, x + 173, y + backgroundHeight - 3, 0xffffebbd);
        ctx.fill(x + 3, y + 3, x + 173, y + backgroundHeight - 3, 0xffdcb987);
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
        for (var slot : handler.slots) {
            int left = x + slot.x, top = y + slot.y;
            ctx.fill(left - 1, top - 1, left + 17, top + 17, 0xffffe9bc);
            ctx.fill(left - 1, top - 1, left + 16, top + 16, 0xff674631);
            ctx.fill(left, top, left + 16, top + 16, 0xffa68565);
        }
        if (!handler.getSlot(1).hasStack()) {
            ctx.drawItem(Items.GLASS_BOTTLE.getDefaultStack(), x + 134, y + 30);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 200);
            ctx.fill(x + 134, y + 30, x + 150, y + 46, 0x99a68565);
            ctx.getMatrices().pop();
        }
        ctx.fill(x + 52, y + 34, x + 124, y + 42, 0xff593625);
        int width = switch (handler.status()) {
            case 2, 4 -> 70;
            default -> 70 * handler.progress() / 100;
        };
        int color = handler.status() == 3 ? 0xffffb32d : 0xff96b652;
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 41, color);
        ctx.fill(x + 53, y + 35, x + 53 + width, y + 37, 0x66ffffff);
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
        ctx.drawText(textRenderer, label, 88 - textRenderer.getWidth(label) / 2, 52, 0x482d1c, false);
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
