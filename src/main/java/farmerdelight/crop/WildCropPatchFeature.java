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
    private static final TagKey<Block> WATERSIDE = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("waterside_crops"));

    private WildCropPatchFeature() {
        super(DefaultFeatureConfig.CODEC);
    }

    static void register(List<CropDefinition> crops) {
        var id = ModIdentifier.of("wild_crop_patch");
        Registry.register(Registries.FEATURE, id, new WildCropPatchFeature());
        BiomeModifications.addFeature(context -> crops.stream().anyMatch(crop -> context.hasTag(crop.wildBiomes())),
                GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, id));
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        var world = context.getWorld();
        var random = context.getRandom();
        var origin = context.getOrigin();
        var biome = world.getBiome(origin);
        var local = ModCrops.all().stream().filter(crop -> biome.isIn(crop.wildBiomes())).toList();
        if (local.isEmpty()) return false;

        var crop = local.get(random.nextInt(local.size()));
        var plant = crop.wild().getDefaultState();
        boolean waterside = plant.isIn(WATERSIDE);
        int target = 2 + random.nextInt(4);
        int placed = 0;
        // 河道中心常在水面上，给岸生植物更多落点尝试，但不增加每簇的上限。
        int attempts = waterside ? 40 : 16;
        int radius = waterside ? 6 : 4;
        for (int i = 0; i < attempts && placed < target; i++) {
            int dx = random.nextBetween(-radius, radius);
            int dz = random.nextBetween(-radius, radius);
            var pos = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin.add(dx, 0, dz));
            if (!world.isAir(pos) || !plant.canPlaceAt(world, pos) || !world.getBiome(pos).isIn(crop.wildBiomes())) {
                continue;
            }
            if (waterside ? !nearWater(world, pos) : !world.getBlockState(pos.down()).isIn(BlockTags.DIRT)) {
                continue;
            }
            if (world.setBlockState(pos, plant, Block.NOTIFY_LISTENERS)) placed++;
        }
        return placed > 0;
    }

    // 检查根部及低一格的水，兼容高出水面一格的河岸；不把陆生植株放进水里。
    private static boolean nearWater(WorldView world, BlockPos pos) {
        for (var neighbor : BlockPos.iterate(pos.add(-1, -2, -1), pos.add(1, -1, 1))) {
            if (world.getFluidState(neighbor).isIn(FluidTags.WATER)) return true;
        }
        return false;
    }
}
