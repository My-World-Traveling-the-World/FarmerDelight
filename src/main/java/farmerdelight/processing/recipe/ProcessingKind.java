package farmerdelight.processing.recipe;

/**
 * 轻量预处理种类：共用 SimpleProcessingRecipe，仅用 kind 区分设备。
 */
public enum ProcessingKind {
    /** 风干架 */
    DRYING,
    /** 压榨桶 */
    PRESSING,
    /** 发酵桶腌制 */
    PICKLING,
    /** 发酵桶酿酒 */
    BREWING,
    /** 陈化木桶 */
    AGING
}
