package farmerdelight.crop;

/**
 * 野生作物的适生条件，温度采用 Minecraft 群系气候标度。
 * 最低降水参数描述气候湿润度；邻水要求由野生方块标签单独控制。
 */
public enum WildHabitat {
    /** 凉爽且有降水的开阔地。 */
    COOL_OPEN(0.15F, 0.85F, 0.35F, Exposure.OPEN),
    /** 温和且有降水的开阔地。 */
    MILD_OPEN(0.45F, 1.15F, 0.35F, Exposure.OPEN),
    /** 温暖且有降水的开阔地。 */
    WARM_OPEN(0.65F, 1.5F, 0.35F, Exposure.OPEN),
    /** 温和开阔地，允许无降水。 */
    MILD_DRY_OPEN(0.3F, 1.2F, 0.0F, Exposure.OPEN),
    /** 温暖开阔地，允许无降水。 */
    WARM_DRY_OPEN(0.7F, 2.0F, 0.0F, Exposure.OPEN),
    /** 高温多雨的开阔地。 */
    TROPICAL_OPEN(0.85F, 2.0F, 0.6F, Exposure.OPEN),
    /** 凉爽湿润的林地。 */
    COOL_WOODLAND(0.15F, 0.8F, 0.3F, Exposure.WOODLAND),
    /** 温和湿润的林地。 */
    MILD_WOODLAND(0.3F, 1.1F, 0.4F, Exposure.WOODLAND),
    /** 温暖湿润的林地。 */
    WARM_WOODLAND(0.55F, 1.6F, 0.4F, Exposure.WOODLAND),
    /** 高温多雨的林地。 */
    TROPICAL_WOODLAND(0.8F, 2.0F, 0.6F, Exposure.WOODLAND),
    /** 温和地带，不限制降水或树冠。 */
    MILD_FLEXIBLE(0.15F, 1.25F, 0.0F, Exposure.EITHER),
    /** 温暖地带，不限制降水或树冠。 */
    WARM_FLEXIBLE(0.65F, 2.0F, 0.0F, Exposure.EITHER);

    private final float minTemperature;
    private final float maxTemperature;
    private final float minDownfall;
    private final Exposure exposure;

    /**
     * 设定野生植株的温度区间、降水下限和遮蔽条件。
     *
     * @param minTemperature 最低群系温度，含边界
     * @param maxTemperature 最高群系温度，含边界
     * @param minDownfall 最低降水强度，0 表示不限制
     * @param exposure 对树冠遮蔽的要求，不能为 null
     */
    WildHabitat(float minTemperature, float maxTemperature, float minDownfall, Exposure exposure) {
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.minDownfall = minDownfall;
        this.exposure = exposure;
    }

    /**
     * 仅依赖气候和实际附近树冠，不查询群系 ID 或群系分类标签。
     *
     * @param temperature 群系基础温度，使用游戏内部刻度
     * @param precipitation 群系是否有降水
     * @param downfall 群系降水强度，按游戏内部刻度比较
     * @param nearCanopy 采样范围内是否存在树冠
     * @return 所有环境条件是否同时满足
     */
    public boolean matches(float temperature, boolean precipitation, float downfall, boolean nearCanopy) {
        // 降水下限为零时接受干旱群系，再按开阔地、林地或两者皆可筛选树冠条件。
        return temperature >= minTemperature && temperature <= maxTemperature
                && (minDownfall == 0.0F || (precipitation && downfall >= minDownfall))
                && switch (exposure) {
                    case OPEN -> !nearCanopy;
                    case WOODLAND -> nearCanopy;
                    case EITHER -> true;
                };
    }

    /** 野生品种对树冠遮蔽的要求。 */
    private enum Exposure {
        /** 附近不能有树冠。 */
        OPEN,
        /** 附近必须有树冠。 */
        WOODLAND,
        /** 不限制树冠覆盖。 */
        EITHER
    }
}
