package farmerdelight.crop;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.block.Blocks;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.MatchToolLootCondition;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.condition.SurvivesExplosionLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.predicate.item.ItemPredicate;

import java.util.Collection;

final class SeedLoot {
    private SeedLoot() {
    }

    static void register(Collection<CropDefinition> crops) {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            // 只处理单格植物，避免双层植物的另一半在剪取时再次结算。
            if (!source.isBuiltin() || !(key.equals(Blocks.SHORT_GRASS.getLootTableKey())
                    || key.equals(Blocks.FERN.getLootTableKey()))) {
                return;
            }

            // 所有种子共用一次抽取，增加品种不会提高总掉率。
            LootPool.Builder pool = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(MatchToolLootCondition.builder(ItemPredicate.Builder.create()
                            .tag(ConventionalItemTags.SHEAR_TOOLS)).invert())
                    .conditionally(SurvivesExplosionLootCondition.builder())
                    .conditionally(RandomChanceLootCondition.builder(0.125F));
            for (CropDefinition crop : crops) {
                pool.with(ItemEntry.builder(crop.seeds()));
            }
            table.pool(pool);
        });
    }
}
