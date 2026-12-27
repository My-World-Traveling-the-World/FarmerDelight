package farmerdelight.pouch;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** 沿用原版大型箱子的底图，标题行提供拾取开关。 */
public final class SeedPouchScreen extends HandledScreen<SeedPouchScreenHandler> {
    /** 原版通用箱子底图，使用完整六行。 */
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/generic_54.png");
    private ButtonWidget toggle;
    private boolean displayedAutomatic;

    /**
     * 建立与服务端菜单对应的箱子界面。
     * @param handler 当前种子袋菜单，不能为 null
     * @param inventory 本地玩家背包，不能为 null
     * @param title 袋子的物品名称，不能为 null
     */
    public SeedPouchScreen(SeedPouchScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 222;
        playerInventoryTitleY = 128;
    }

    /** 使用标题处的留白，确保按钮不遮挡物品格。 */
    @Override
    protected void init() {
        super.init();
        toggle = addDrawableChild(ButtonWidget.builder(Text.empty(),
                button -> client.interactionManager.clickButton(handler.syncId, SeedPouchScreenHandler.TOGGLE))
                .dimensions(x + 87, y + 3, 82, 14).build());
        displayedAutomatic = !handler.automatic();
        refreshToggle();
    }

    /** 按服务端回传的状态更新开关文案。 */
    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        refreshToggle();
    }

    private void refreshToggle() {
        // 只在状态改变时重建提示，保留鼠标悬停计时。
        if (displayedAutomatic != handler.automatic()) {
            displayedAutomatic = handler.automatic();
            String state = displayedAutomatic ? "on" : "off";
            toggle.setMessage(Text.translatable("gui.harvestkit.seed_pouch." + state));
            toggle.setTooltip(Tooltip.of(Text.translatable("tooltip.harvestkit.seed_pouch." + state)));
        }
    }

    /**
     * 绘制六行箱子和下方玩家背包。
     * @param context 绘制上下文，不能为 null
     * @param delta 当前游戏刻的插值比例，范围 0 到 1
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     */
    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        // 原版底图两部分之间有一行分隔像素，跳过它以对齐背包槽位。
        context.drawTexture(TEXTURE, x, y, 0, 0, backgroundWidth, 125);
        context.drawTexture(TEXTURE, x, y + 125, 0, 126, backgroundWidth, 96);
    }

    /**
     * 绘制背包标题，并将重命名后的长标题截到开关左侧。
     * @param context 绘制上下文，不能为 null
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     */
    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, textRenderer.trimToWidth(title.getString(), 76), titleX, titleY, 0x404040, false);
        context.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, 0x404040, false);
    }

    /**
     * 最后绘制悬停提示，避免被其他控件覆盖。
     * @param context 绘制上下文，不能为 null
     * @param mouseX 鼠标横坐标，单位为界面像素
     * @param mouseY 鼠标纵坐标，单位为界面像素
     * @param delta 当前游戏刻的插值比例，范围 0 到 1
     */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
