package farmerdelight.crop;

/** 作物分类：只用于给生食定基础数值与挑地图颜色，不承载生长逻辑。 */
public enum CropCategory {
    /** 叶菜与香草：生食收益低，多用于小炒、汤与沙拉 */
    LEAFY(2, 0.2F),
    /** 瓜果茄果：生食可吃，蒸煮烤炒都合适 */
    FRUITING(3, 0.3F),
    /** 根茎块茎：生吃一般，烤制与炖煮收益高 */
    ROOT(2, 0.25F),
    /** 豆类：以干货形式参与大量配方 */
    LEGUME(2, 0.2F),
    /** 浆果与水果：甜味原料，直接吃收益最高 */
    BERRY(3, 0.35F);

    private final int nutrition;
    private final float saturationModifier;

    CropCategory(int nutrition, float saturationModifier) {
        this.nutrition = nutrition;
        this.saturationModifier = saturationModifier;
    }

    /** @return 生食回复的饱食度，单位：半格 */
    public int nutrition() {
        return nutrition;
    }

    /** @return 饱和度系数，原版按 2 * nutrition * 系数 计算饱和度 */
    public float saturationModifier() {
        return saturationModifier;
    }
}