package farmerdelight.core.registry;

import net.minecraft.util.Identifier;

/**
 * 统一的命名空间工具：所有注册 ID 都从这里构造，避免散落硬编码字符串。
 */
public final class ModIdentifier {

    /** 模组命名空间 */
    public static final String NAMESPACE = "harvestkit";

    private ModIdentifier() {
    }

    /**
     * 构造模组命名空间下的资源位置
     *
     * @param path 资源路径，不能为 null
     * @return harvestkit 命名空间下的 Identifier
     */
    public static Identifier of(String path) {
        return Identifier.of(NAMESPACE, path);
    }
}
