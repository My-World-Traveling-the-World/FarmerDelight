package farmerdelight.crop;

/** 作物分类：决定生食数值和播种方式，不承载生长逻辑。 */
public enum CropCategory {
    /** 叶菜与香草：生食收益低，多用于小炒、汤与沙拉 */
    LEAFY(2, 0.2F),
    /** 瓜果茄果：生食可吃，蒸煮烤炒都合适 */
    FRUITING(3, 0.3F),
    /** 根茎块茎：生吃一般，烤制与炖煮收益高 */
    ROOT(2, 0.25F),
    /** 豆类：收获的豆粒既可食用，也能直接播种。 */
    LEGUME(2, 0.2F),
    /** 浆果与水果：甜味原料，直接吃收益最高 */
    BERRY(3, 0.35F);

    private final int nutrition;
    private final float saturationModifier;

    /**
     * 指定同类作物共用的生食属性，不影响生长速度。
     *
     * @param nutrition 每份恢复的饥饿值，非负，1 点为半格
     * @param saturationModifier 非负饱和度系数，同等饥饿值下越大越耐饿
     */
    CropCategory(int nutrition, float saturationModifier) {
        this.nutrition = nutrition;
        this.saturationModifier = saturationModifier;
    }

    /**
     * 读取本类作物的生食营养值。
     *
     * @return 每份生食恢复的饥饿值，1 点为半格
     */
    public int nutrition() {
        return nutrition;
    }

    /**
     * 读取原版食物组件使用的饱和度系数。
     *
     * @return 计算饱和度增量的系数，增量在封顶前为 {@code 2 × 营养值 × 系数}
     */
    public float saturationModifier() {
        return saturationModifier;
    }
}