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

/** 通过额外掉落池提供初始播种物，不替换原版草类的常规掉落。 */
final class SeedLoot {
    private SeedLoot() {
    }

    /**
     * 在内置战利品表加载时，向矮草和蕨追加一次随机播种物抽取。
     *
     * @param crops 参与抽取的作物集合，集合与元素均不能为 null，注册后应保持不变
     */
    static void register(Collection<CropDefinition> crops) {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            // 尊重数据包替换的掉落表；只处理单格植物，避免双层植物重复结算。
            if (!source.isBuiltin() || !(key.equals(Blocks.SHORT_GRASS.getLootTableKey())
                    || key.equals(Blocks.FERN.getLootTableKey()))) {
                return;
            }

            // 剪取时不额外掉种。通过爆炸存活检查后，所有品种共享 12.5% 的总掉率。
            LootPool.Builder pool = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(MatchToolLootCondition.builder(ItemPredicate.Builder.create()
                            .tag(ConventionalItemTags.SHEAR_TOOLS)).invert())
                    .conditionally(SurvivesExplosionLootCondition.builder())
                    .conditionally(RandomChanceLootCondition.builder(0.125F));
            // 每种作物占一个等权条目；新增品种只会降低单个品种被抽中的概率。
            for (CropDefinition crop : crops) {
                pool.with(ItemEntry.builder(crop.seeds()));
            }
            table.pool(pool);
        });
    }
}
