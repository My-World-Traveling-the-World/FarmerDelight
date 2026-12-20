package farmerdelight.core.config;

/**
 * 模组配置：仅保留原版没有的加工与酿造开关。
 */
public final class HarvestKitConfig {

    /** 是否启用陈化木桶 */
    public static boolean agingEnabled = true;
    /** 是否允许同一设备并行处理多份输入 */
    public static boolean parallelProcessing = true;

    private HarvestKitConfig() {
    }

    /**
     * 加载配置。当前使用代码默认值，后续再接到配置文件。
     */
    public static void load() {
        // 占位：后续由 ConfigCodec 从磁盘读取并回填字段
    }
}
