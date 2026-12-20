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
     * @param path 不含命名空间的资源路径，不能为 null，仅允许小写英文字母、数字和 {@code _.-/}
     * @return {@code harvestkit} 命名空间下的资源 ID
     * @throws net.minecraft.util.InvalidIdentifierException 路径包含非法字符时抛出
     */
    public static Identifier of(String path) {
        return Identifier.of(NAMESPACE, path);
    }
}
