package farmerdelight.crop;

import farmerdelight.core.registry.ModIdentifier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldView;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.List;

/** 先抽一个当地品种再成簇放置，让每个群系的总密度不随品种数增加。 */
final class WildCropPatchFeature extends Feature<DefaultFeatureConfig> {
    /** 需要在水边生成的野生方块标签；只限制自然生成，不限制玩家移植。 */
    private static final TagKey<Block> WATERSIDE = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("waterside_crops"));

    private WildCropPatchFeature() {
        super(DefaultFeatureConfig.CODEC);
    }

    /**
     * 注册共享的野生作物簇，仅向至少有一种本地作物的群系添加植被生成步骤。
     *
     * @param crops 用于判断群系适用性的作物快照，列表和元素均不能为 null
     */
    static void register(List<CropDefinition> crops) {
        var id = ModIdentifier.of("wild_crop_patch");
        Registry.register(Registries.FEATURE, id, new WildCropPatchFeature());
        BiomeModifications.addFeature(context -> crops.stream().anyMatch(crop -> context.hasTag(crop.wildBiomes())),
                GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, id));
    }

    /**
     * 从起点群系允许的作物中等概率选一种，在附近地表尝试放置一簇。
     *
     * @param context 提供生成世界、起点和随机源的上下文，不能为 null
     * @return 至少成功放置一株时为 true；没有本地品种或合适落点时为 false
     */
    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        var world = context.getWorld();
        var random = context.getRandom();
        var origin = context.getOrigin();
        var biome = world.getBiome(origin);
        var local = ModCrops.all().stream().filter(crop -> biome.isIn(crop.wildBiomes())).toList();
        // 起点实际所在群系可能没有匹配的品种，此时跳过整簇。
        if (local.isEmpty()) return false;

        var crop = local.get(random.nextInt(local.size()));
        var plant = crop.wild().getDefaultState();
        boolean waterside = plant.isIn(WATERSIDE);
        // 每簇目标为 2～5 株；可用落点不足时允许少于目标数。
        int target = 2 + random.nextInt(4);
        int placed = 0;
        // 河道中心常在水面上，给岸生植物更多落点尝试，但不增加每簇的上限。
        int attempts = waterside ? 40 : 16;
        // 横向偏移以方块为单位，岸生搜索到 6 格以触及河岸，陆生限制在 4 格内。
        int radius = waterside ? 6 : 4;
        // 达到目标株数或耗尽尝试次数就停止，避免在不适宜的地形上反复寻找。
        for (int i = 0; i < attempts && placed < target; i++) {
            int dx = random.nextBetween(-radius, radius);
            int dz = random.nextBetween(-radius, radius);
            var pos = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin.add(dx, 0, dz));
            // 偏移可能越过群系边界；落点必须仍在栖息地内，且空置并能支撑植株。
            if (!world.isAir(pos) || !plant.canPlaceAt(world, pos) || !world.getBiome(pos).isIn(crop.wildBiomes())) {
                continue;
            }
            // 岸生品种需邻水，其他品种则要求脚下属于泥土标签。
            if (waterside ? !nearWater(world, pos) : !world.getBlockState(pos.down()).isIn(BlockTags.DIRT)) {
                continue;
            }
            // 只统计实际写入世界的植株，放置失败时继续尝试。
            if (world.setBlockState(pos, plant, Block.NOTIFY_LISTENERS)) placed++;
        }
        return placed > 0;
    }

    /**
     * 判断根部附近是否有水，兼容高出水面一格的河岸。
     *
     * @param world 用于查询流体的世界视图，不能为 null
     * @param pos 植株拟占据的空气格坐标，不能为 null
     * @return 植株下方两层的邻域中存在水时为 true
     */
    private static boolean nearWater(WorldView world, BlockPos pos) {
        // 检查下方第 1、2 层各 3×3 格，包含斜向相邻的水。
        for (var neighbor : BlockPos.iterate(pos.add(-1, -2, -1), pos.add(1, -1, 1))) {
            // 任一格有水即可满足岸生条件，无需继续检查水域大小。
            if (world.getFluidState(neighbor).isIn(FluidTags.WATER)) return true;
        }
        return false;
    }
}
