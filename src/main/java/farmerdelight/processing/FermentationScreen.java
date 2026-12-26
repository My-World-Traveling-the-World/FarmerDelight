package farmerdelight.processing;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

public final class FermentationScreen extends HandledScreen<FermentationScreenHandler> {
    private static final Text IDLE = Text.translatable("gui.harvestkit.fermentation.idle");
    private static final Text WORKING = Text.translatable("gui.harvestkit.fermentation.working");
    private static final Text READY = Text.translatable("gui.harvestkit.fermentation.ready");

    public FermentationScreen(FermentationScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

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

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        BarrelScreenDrawing.background(ctx, x, y, backgroundHeight, handler);
        int percent = handler.getSlot(1).hasStack() ? 100 : handler.progress();
        BarrelScreenDrawing.progress(ctx, x, y, percent, false);
    }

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
