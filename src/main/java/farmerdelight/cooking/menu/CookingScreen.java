package farmerdelight.cooking.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/**
 * 烹饪界面：绘制基础背景，后续再换独立 GUI 贴图。
 */
public class CookingScreen extends HandledScreen<CookingMenu> {

    public CookingScreen(CookingMenu handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xC0101010);
    }
}
