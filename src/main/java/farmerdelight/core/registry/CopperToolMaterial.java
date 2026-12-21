package farmerdelight.core.registry;

import net.minecraft.block.Block;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;

/**
 * 铜刀材质：耐久介于石与铁之间，方便没有铁矿时继续切配。
 * 数值贴近原版石质工具的挖掘等级，避免铜刀直接替代铁刀。
 */
enum CopperToolMaterial implements ToolMaterial {
    /** 本模组唯一的铜制工具材质实例。 */
    INSTANCE;

    /** 铜刀耐久，高于石刀、低于铁刀。调大则更耐用。 */
    private static final int DURABILITY = 180;
    /** 挖掘速度，沿用石质工具手感。 */
    private static final float MINING_SPEED = 4.0F;
    /** 相对空手的额外攻击伤害。 */
    private static final float ATTACK_DAMAGE = 1.0F;
    /** 附魔能力，略高于石质。 */
    private static final int ENCHANTABILITY = 12;

    /**
     * 读取铜刀耐久。
     *
     * @return 全新刀具可使用的次数
     */
    @Override
    public int getDurability() {
        return DURABILITY;
    }

    /**
     * 读取铜刀挖掘速度。
     *
     * @return 相对木制工具的挖掘倍率
     */
    @Override
    public float getMiningSpeedMultiplier() {
        return MINING_SPEED;
    }

    /**
     * 读取铜刀基础攻击加成。
     *
     * @return 附加在玩家空手伤害上的数值
     */
    @Override
    public float getAttackDamage() {
        return ATTACK_DAMAGE;
    }

    /**
     * 限定铜刀无法正确采集的方块，与石质工具相同。
     *
     * @return 石质工具的错误采集标签
     */
    @Override
    public TagKey<Block> getInverseTag() {
        return BlockTags.INCORRECT_FOR_STONE_TOOL;
    }

    /**
     * 读取铜刀附魔能力。
     *
     * @return 附魔台可用的附魔能力值
     */
    @Override
    public int getEnchantability() {
        return ENCHANTABILITY;
    }

    /**
     * 指定铁砧修复材料。
     *
     * @return 只接受铜锭的修复配料
     */
    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.ofItems(Items.COPPER_INGOT);
    }
}
