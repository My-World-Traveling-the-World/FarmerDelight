package farmerdelight.compatibility;

/**
 * ModMenu 兼容占位：后续再提供配置界面工厂。
 */
public final class ModMenuBridge {

    private ModMenuBridge() {
    }

    /**
     * 是否已接入 ModMenu。
     *
     * @return 当前未接入时返回 false
     */
    public static boolean isAvailable() {
        return false;
    }
}
