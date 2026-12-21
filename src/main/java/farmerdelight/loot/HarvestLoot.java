package farmerdelight.loot;

import farmerdelight.core.registry.ModIdentifier;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.EntityPropertiesLootCondition;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.condition.SurvivesExplosionLootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.predicate.entity.EntityEquipmentPredicate;
import net.minecraft.predicate.entity.EntityPredicate;
import net.minecraft.predicate.item.ItemPredicate;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

/**
 * 把下界、末地和海洋生物的额外食材挂到原版战利品表上。
 * 多数掉落要求主手持刀，避免无刀狩猎直接绕过切配门槛。
 */
public final class HarvestLoot {
    /** 主手刀具标签，与砧板切配使用同一套约定。 */
    private static final TagKey<Item> KNIVES = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/knife"));

    private HarvestLoot() {
    }

    /** 在物品注册完成后挂载生物额外掉落，重复调用会重复追加掉落池。 */
    public static void register() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            // 只改内置表，尊重数据包完整替换的战利品。
            if (!source.isBuiltin()) {
                return;
            }
            Identifier id = key.getValue();
            // 按生物分流：鱿鱼给触手，守卫者给尾肉，下界与末地生物给对应生肉。
            if (id.equals(Identifier.ofVanilla("entities/squid"))
                    || id.equals(Identifier.ofVanilla("entities/glow_squid"))) {
                table.pool(knifePool("raw_tentacles", 1, 2));
            } else if (id.equals(Identifier.ofVanilla("entities/guardian"))) {
                table.pool(knifePool("raw_guardian_tail", 1, 1));
            } else if (id.equals(Identifier.ofVanilla("entities/elder_guardian"))) {
                table.pool(knifePool("raw_elder_slice", 2, 4));
            } else if (id.equals(Identifier.ofVanilla("entities/hoglin"))) {
                table.pool(knifePool("hoglin_loin", 1, 2));
            } else if (id.equals(Identifier.ofVanilla("entities/strider"))) {
                table.pool(knifePool("strider_meat", 1, 2));
            } else if (id.equals(Identifier.ofVanilla("entities/ghast"))) {
                table.pool(knifePool("ghasta", 1, 3));
            } else if (id.equals(Identifier.ofVanilla("entities/endermite"))) {
                table.pool(knifePool("raw_endermite", 0, 1));
            } else if (id.equals(Identifier.ofVanilla("entities/shulker"))) {
                table.pool(knifePool("raw_shulker", 1, 2));
            } else if (id.equals(Identifier.ofVanilla("entities/ender_dragon"))) {
                // 末影龙一生只应提供一份龙肉，不要求刀具，方便首次击败后进入龙肉菜谱。
                table.pool(plainPool("raw_dragon_meat", 1, 1));
            } else if (id.equals(Identifier.ofVanilla("blocks/rose_bush"))) {
                // 玫瑰丛额外掉落蔷薇果，供花草茶使用；爆炸毁掉的植株不掉。
                table.pool(plainPool("rose_hips", 1, 2)
                        .conditionally(SurvivesExplosionLootCondition.builder()));
            }
        });
    }

    /**
     * 创建仅在击杀者主手持刀时生效的额外掉落池。
     *
     * @param path 本模组物品路径，必须已注册，不能为 null
     * @param min 最少掉落数，非负
     * @param max 最多掉落数，不小于 min
     * @return 可直接追加到生物战利品表的掉落池
     */
    private static LootPool.Builder knifePool(String path, int min, int max) {
        return plainPool(path, min, max).conditionally(knifeKill());
    }

    /**
     * 创建不检查刀具的额外掉落池。
     *
     * @param path 本模组物品路径，必须已注册，不能为 null
     * @param min 最少掉落数，非负
     * @param max 最多掉落数，不小于 min
     * @return 固定或均匀随机数量的掉落池
     */
    private static LootPool.Builder plainPool(String path, int min, int max) {
        var item = Registries.ITEM.get(ModIdentifier.of(path));
        // 最小等于最大时用常数，避免均匀分布在单值上多余计算。
        var count = min == max ? ConstantLootNumberProvider.create(min)
                : UniformLootNumberProvider.create(min, max);
        return LootPool.builder().rolls(count).with(ItemEntry.builder(item));
    }

    /**
     * 判断本次击杀是否由主手刀具完成。
     *
     * @return 匹配 {@code c:tools/knife} 的战利品条件
     */
    private static LootCondition.Builder knifeKill() {
        return EntityPropertiesLootCondition.builder(LootContext.EntityTarget.ATTACKER,
                EntityPredicate.Builder.create().equipment(EntityEquipmentPredicate.Builder.create()
                        .mainhand(ItemPredicate.Builder.create().tag(KNIVES))));
    }
}
