package farmerdelight.core.registry;

import farmerdelight.cooking.menu.CookingMenu;
import farmerdelight.cooking.menu.CookingScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;

/**
 * 界面处理器注册表：烹饪设备共用 CookingMenu。
 */
public final class ModScreenHandlers {

    public static final ScreenHandlerType<CookingMenu> COOKING = Registry.register(
            Registries.SCREEN_HANDLER,
            ModIdentifier.of("cooking"),
            new ScreenHandlerType<>(CookingMenu::new, FeatureFlags.VANILLA_FEATURES)
    );

    private ModScreenHandlers() {
    }

    /**
     * 登记全部 ScreenHandlerType。
     */
    public static void register() {
        // 静态字段初始化即完成注册
    }

    /**
     * 在客户端把菜单与屏幕绑定。只能从客户端入口调用。
     */
    @Environment(EnvType.CLIENT)
    public static void registerClient() {
        HandledScreens.register(COOKING, CookingScreen::new);
    }
}
