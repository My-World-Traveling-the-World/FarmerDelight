package farmerdelight.crop;

/**
 * 野生作物的适生条件，温度采用 Minecraft 群系气候标度。
 * 最低降水参数描述气候湿润度；邻水要求由野生方块标签单独控制。
 */
public enum WildHabitat {
    COOL_OPEN(0.15F, 0.85F, 0.35F, Exposure.OPEN),
    MILD_OPEN(0.45F, 1.15F, 0.35F, Exposure.OPEN),
    WARM_OPEN(0.65F, 1.5F, 0.35F, Exposure.OPEN),
    MILD_DRY_OPEN(0.3F, 1.2F, 0.0F, Exposure.OPEN),
    WARM_DRY_OPEN(0.7F, 2.0F, 0.0F, Exposure.OPEN),
    TROPICAL_OPEN(0.85F, 2.0F, 0.6F, Exposure.OPEN),
    COOL_WOODLAND(0.15F, 0.8F, 0.3F, Exposure.WOODLAND),
    MILD_WOODLAND(0.3F, 1.1F, 0.4F, Exposure.WOODLAND),
    WARM_WOODLAND(0.55F, 1.6F, 0.4F, Exposure.WOODLAND),
    TROPICAL_WOODLAND(0.8F, 2.0F, 0.6F, Exposure.WOODLAND),
    MILD_FLEXIBLE(0.15F, 1.25F, 0.0F, Exposure.EITHER),
    WARM_FLEXIBLE(0.65F, 2.0F, 0.0F, Exposure.EITHER);

    private final float minTemperature;
    private final float maxTemperature;
    private final float minDownfall;
    private final Exposure exposure;

    WildHabitat(float minTemperature, float maxTemperature, float minDownfall, Exposure exposure) {
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.minDownfall = minDownfall;
        this.exposure = exposure;
    }

    /** 仅依赖气候和实际附近树冠，不查询群系 ID 或群系分类标签。 */
    public boolean matches(float temperature, boolean precipitation, float downfall, boolean nearCanopy) {
        return temperature >= minTemperature && temperature <= maxTemperature
                && (minDownfall == 0.0F || (precipitation && downfall >= minDownfall))
                && switch (exposure) {
                    case OPEN -> !nearCanopy;
                    case WOODLAND -> nearCanopy;
                    case EITHER -> true;
                };
    }

    private enum Exposure {
        OPEN,
        WOODLAND,
        EITHER
    }
}
