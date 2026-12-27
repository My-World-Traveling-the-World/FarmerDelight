package farmerdelight.processing;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/** 酿酒桶界面，分开显示储酒量和当前酿造或灌装进度。 */
public final class BarrelScreen extends HandledScreen<BarrelScreenHandler> {
    private final BrewingCatalog catalog;
    private final World world;

    /**
     * 为储酒刻度预留空间，并同步下移背包标题。
     *
     * @param handler 与界面绑定的菜单，不能为 null
     * @param inventory 当前玩家背包，不能为 null
     * @param title 菜单显示标题，不能为 null
     */
    public BarrelScreen(BarrelScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        world = inventory.player.getWorld();
        catalog = new BrewingCatalog(world);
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
        int tint = BarrelRenderer.color(handler.wine());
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
        // 左侧留给标题，右侧酒谱悬停变亮，不与下方原料和瓶槽重叠。
        ctx.fill(121, 5, 169, 20, 0xff573629);
        ctx.fill(122, 6, 168, 19, overCatalog(mouseX, mouseY) ? 0xffa15e31 : 0xff77472c);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.harvestkit.barrel.catalog"),
                145, 8, 0xffffe4ab);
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
        // 鼠标离开页签即收起酒谱，无需关闭菜单或重新同步槽位。
        if (overCatalog(mouseX, mouseY)) {
            catalog.draw(ctx, textRenderer, x + backgroundWidth / 2, y + 23, world.getTime());
            return;
        }
        drawMouseoverTooltip(ctx, mouseX, mouseY);
        if (handler.amount() > 0 && isPointWithinBounds(8, 65, 160, 28, mouseX, mouseY)) {
            ctx.drawTooltip(textRenderer, handler.wine().getName(), mouseX, mouseY);
        }
    }

    private boolean overCatalog(double mouseX, double mouseY) {
        return isPointWithinBounds(121, 5, 48, 15, mouseX, mouseY);
    }

    /**
     * 允许触控板和无滚轮鼠标用左右键翻页。
     *
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     * @param button 鼠标键编号，0 为左键，1 为右键
     * @return 已翻页或父菜单处理了点击时为真
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 左键看下一页，右键回上一页，其他鼠标键留给原版操作。
        if (overCatalog(mouseX, mouseY) && (button == 0 || button == 1)) {
            catalog.turn(button == 0 ? 1 : -1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /**
     * 只在酒谱入口上消费滚轮事件，保留其他位置的菜单行为。
     *
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     * @param horizontalAmount 横向滚动量，可为零
     * @param verticalAmount 纵向滚动量，正值向上，负值向下
     * @return 已翻页或父菜单处理了滚动时为真
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        // 保留触控板的纯横向滚动，向下滚动查看下一页。
        if (overCatalog(mouseX, mouseY) && verticalAmount != 0) {
            catalog.turn(verticalAmount < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
}
