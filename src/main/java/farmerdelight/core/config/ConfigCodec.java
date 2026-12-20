package farmerdelight.core.config;

/**
 * 配置编解码：把磁盘上的配置文本映射到 {@link HarvestKitConfig}。
 */
public final class ConfigCodec {

    private ConfigCodec() {
    }

    /**
     * 从默认路径读取配置。文件不存在时保持代码默认值。
     */
    public static void readDefaultFile() {
        // 占位：后续解析 HOCON / JSON 配置
    }
}
