package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** 每次生成只选择一个适合实际生境的品种，并在附近成簇放置。 */
final class WildCropPatchFeature extends Feature<DefaultFeatureConfig> {
    /** 只限制自然生成的邻水条件，不限制玩家移植。 */
    private static final TagKey<Block> WATERSIDE = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("waterside_crops"));

    private WildCropPatchFeature() {
        super(DefaultFeatureConfig.CODEC);
    }

    /** 注册共享的作物簇，群系无需声明任何特定标签。 */
    static void register() {
        var id = ModIdentifier.of("wild_crop_patch");
        Registry.register(Registries.FEATURE, id, new WildCropPatchFeature());
        var placed = RegistryKey.of(RegistryKeys.PLACED_FEATURE, id);
        // 尽可能尾随其他植被生成特征，实际树冠和地表才能参与自然生境判断。
        BiomeModifications.create(id).add(ModificationPhase.POST_PROCESSING,
                context -> !context.hasPlacedFeature(placed),
                context -> context.getGenerationSettings().addFeature(GenerationStep.Feature.VEGETAL_DECORATION, placed));
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        var world = context.getWorld();
        var dimension = world.getDimension();
        // 天然、露天的维度才有这一类地表生境，不根据维度 ID 判断。
        if (!dimension.natural() || !dimension.hasSkyLight() || dimension.hasCeiling()) return false;

        var random = context.getRandom();
        var origin = context.getOrigin();
        // 从实际落点挑选品种。起点可能在水面上或挡在树下，因此也采样周边。
        for (int i = 0; i < 40; i++) {
            var position = surfaceAt(world, i == 0 ? origin : offset(origin, random, 6));
            var site = inspectSite(world, position);
            if (site == null) continue;

            var crops = ModCrops.all().stream()
                    .filter(site::supports)
                    .filter(crop -> crop.wild().getDefaultState().canPlaceAt(world, position))
                    .toList();
            if (crops.isEmpty()) continue;

            var crop = crops.get(random.nextInt(crops.size()));
            if (!world.setBlockState(position, crop.wild().getDefaultState(), Block.NOTIFY_LISTENERS)) continue;

            completePatch(world, position, crop, random);
            return true;
        }
        return false;
    }

    private static void completePatch(StructureWorldAccess world, BlockPos anchor, CropDefinition crop, Random random) {
        var plant = crop.wild().getDefaultState();
        boolean waterside = plant.isIn(WATERSIDE);
        int target = 2 + random.nextInt(4);
        int radius = waterside ? 6 : 4;
        int attempts = waterside ? 40 : 16;
        // 已放置锚点一株；每个新落点重新判断环境，跨群系边界也适用同一规则。
        int placed = 1;
        for (int i = 0; i < attempts && placed < target; i++) {
            var position = surfaceAt(world, offset(anchor, random, radius));
            var site = inspectSite(world, position);
            if (site == null || !site.supports(crop) || !plant.canPlaceAt(world, position)) continue;
            if (world.setBlockState(position, plant, Block.NOTIFY_LISTENERS)) placed++;
        }
    }

    private static BlockPos offset(BlockPos pos, Random random, int radius) {
        return pos.add(random.nextBetween(-radius, radius), 0, random.nextBetween(-radius, radius));
    }

    private static BlockPos surfaceAt(WorldView world, BlockPos pos) {
        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    /** 在生成时直接读取实际地表。分类标签、群系名称和所属模组均不参与判断。 */
    private static Site inspectSite(WorldView world, BlockPos pos) {
        if (!world.isAir(pos)) return null;
        var ground = world.getBlockState(pos.down());
        boolean soil = ground.isIn(HarvestKitWildCropBlock.WILD_SOILS);
        if (!soil && !ground.isIn(BlockTags.SAND)) return null;

        var biome = world.getBiome(pos).value();
        // 同一群系的高海拔地点可能过冷，因此还要检查落点自身的霜冻条件。
        if (biome.isCold(pos)) return null;

        boolean water = nearWater(world, pos);
        if (!soil && !water) return null;
        return new Site(biome.getTemperature(), biome.hasPrecipitation(), biome.weather.downfall(),
                nearCanopy(world, pos), water, soil);
    }

    /** 通过两种地表高度图识别附近实际树冠，同时涵盖林缘空地。 */
    private static boolean nearCanopy(WorldView world, BlockPos pos) {
        return canopyAt(world, pos.getX(), pos.getZ())
                || canopyAt(world, pos.getX() - 2, pos.getZ())
                || canopyAt(world, pos.getX() + 2, pos.getZ())
                || canopyAt(world, pos.getX(), pos.getZ() - 2)
                || canopyAt(world, pos.getX(), pos.getZ() + 2);
    }

    private static boolean canopyAt(WorldView world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z)
                > world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** 支持紧邻水面或高出水面一格的河岸，包括斜向邻水位置。 */
    private static boolean nearWater(WorldView world, BlockPos pos) {
        for (var neighbor : BlockPos.iterate(pos.add(-1, -2, -1), pos.add(1, -1, 1))) {
            if (world.getFluidState(neighbor).isIn(FluidTags.WATER)) return true;
        }
        return false;
    }

    private record Site(float temperature, boolean precipitation, float downfall, boolean canopy,
                        boolean water, boolean soil) {
        boolean supports(CropDefinition crop) {
            boolean waterside = crop.wild().getDefaultState().isIn(WATERSIDE);
            return (waterside ? water : soil)
                    && crop.habitat().matches(temperature, precipitation, downfall, canopy);
        }
    }
}
