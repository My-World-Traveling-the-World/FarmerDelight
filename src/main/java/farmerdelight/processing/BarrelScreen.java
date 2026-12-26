package farmerdelight.processing;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** 酿酒桶界面，分开显示储酒量和当前酿造或灌装进度。 */
public final class BarrelScreen extends HandledScreen<BarrelScreenHandler> {
    /**
     * 为储酒刻度预留空间，并同步下移背包标题。
     *
     * @param handler 与界面绑定的菜单，不能为 null
     * @param inventory 当前玩家背包，不能为 null
     * @param title 菜单显示标题，不能为 null
     */
    public BarrelScreen(BarrelScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight += BarrelScreenHandler.STORAGE_HEIGHT;
        playerInventoryTitleY += BarrelScreenHandler.STORAGE_HEIGHT;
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
        Text contents = handler.amount() == 0 ? Text.translatable("screen.harvestkit.barrel.empty")
                : handler.wine().getName();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(contents.getString(), 150), 13, 70, 0xffffdfab, false);
        Text label = Text.translatable("screen.harvestkit.barrel." + handler.status());
        if (handler.status() == 1 || handler.status() == 3) {
            label = label.copy().append("  " + handler.progress() + "%");
        }
        // 空闲或有余酒时优先提示取走已灌满的瓶子。
        if ((handler.status() == 0 || handler.status() == 2) && handler.getSlot(1).hasStack()
                && !handler.getSlot(1).getStack().isOf(Items.GLASS_BOTTLE)) {
            label = Text.translatable("screen.harvestkit.barrel.filled");
        }
        BarrelScreenDrawing.status(ctx, textRenderer, label);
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
        if (handler.amount() > 0 && isPointWithinBounds(8, 65, 160, 28, mouseX, mouseY)) {
            ctx.drawTooltip(textRenderer, handler.wine().getName(), mouseX, mouseY);
        }
    }
}
