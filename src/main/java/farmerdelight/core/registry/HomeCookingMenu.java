package farmerdelight.core.registry;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.List;

/** 家常菜登记参数，由 scripts/generate_homestyle.py 维护；注册与食用行为由 ModItems 统一处理。 */
final class HomeCookingMenu {
    /** 按菜谱顺序排列的不可变清单；尺寸取模型真实边界，避免摆盘超出选取框。 */
    private static final List<Definition> MEALS = List.of(
            // 宫保鸡丁。
            new Definition("kung_pao_chicken", 11, ModEffects.NOURISHMENT, 14, 4, 14),
            // 红烧肉。
            new Definition("red_braised_pork", 12, ModEffects.NOURISHMENT, 14, 4, 14),
            // 回锅肉。
            new Definition("twice_cooked_pork", 11, ModEffects.NOURISHMENT, 14, 3, 14),
            // 青椒肉丝。
            new Definition("pepper_pork", 10, ModEffects.NOURISHMENT, 14, 3, 14),
            // 鱼香肉丝。
            new Definition("fish_fragrant_pork", 11, ModEffects.NOURISHMENT, 14, 4, 14),
            // 土豆炖牛肉。
            new Definition("potato_beef_stew", 12, ModEffects.NOURISHMENT, 13, 8, 13),
            // 番茄炖牛腩。
            new Definition("tomato_beef_stew", 11, ModEffects.NOURISHMENT, 13, 7, 13),
            // 香菇滑鸡。
            new Definition("mushroom_chicken", 10, ModEffects.NOURISHMENT, 14, 4, 14),
            // 黄焖鸡。
            new Definition("braised_chicken", 12, ModEffects.NOURISHMENT, 13, 8, 13),
            // 红烧鱼。
            new Definition("braised_fish", 11, ModEffects.NOURISHMENT, 14, 3, 14),
            // 麻婆豆腐。
            new Definition("mapo_tofu", 10, ModEffects.NOURISHMENT, 14, 4, 14),
            // 家常豆腐。
            new Definition("homestyle_tofu", 9, ModEffects.COMFORT, 14, 4, 14),
            // 白菜炖豆腐。
            new Definition("cabbage_tofu_stew", 8, ModEffects.COMFORT, 13, 7, 13),
            // 小葱拌豆腐。
            new Definition("scallion_tofu", 6, null, 14, 4, 14),
            // 酸辣土豆丝。
            new Definition("shredded_potatoes", 7, ModEffects.COMFORT, 14, 3, 14),
            // 手撕包菜。
            new Definition("stir_fried_cabbage", 7, ModEffects.COMFORT, 14, 3, 14),
            // 地三鲜。
            new Definition("di_san_xian", 9, ModEffects.COMFORT, 14, 3, 14),
            // 韭菜炒鸡蛋。
            new Definition("chive_eggs", 8, ModEffects.COMFORT, 14, 3, 14),
            // 洋葱炒鸡蛋。
            new Definition("onion_eggs", 8, ModEffects.COMFORT, 14, 3, 14),
            // 青椒炒鸡蛋。
            new Definition("pepper_eggs", 8, ModEffects.COMFORT, 14, 3, 14),
            // 清炒藕片。
            new Definition("sauteed_lotus_root", 7, ModEffects.COMFORT, 14, 3, 14),
            // 菠菜拌花生。
            new Definition("spinach_peanuts", 7, null, 14, 3, 14),
            // 番茄鸡蛋汤。
            new Definition("tomato_egg_soup", 8, ModEffects.COMFORT, 13, 7, 13),
            // 海带排骨汤。
            new Definition("kelp_pork_soup", 10, ModEffects.COMFORT, 13, 7, 13),
            // 萝卜排骨汤。
            new Definition("radish_pork_soup", 10, ModEffects.COMFORT, 13, 7, 13),
            // 玉米排骨汤。
            new Definition("corn_pork_soup", 10, ModEffects.COMFORT, 13, 7, 13),
            // 菌菇鸡蛋汤。
            new Definition("mushroom_egg_soup", 8, ModEffects.COMFORT, 13, 8, 13),
            // 南瓜小米粥。
            new Definition("pumpkin_millet_congee", 8, ModEffects.COMFORT, 13, 7, 13),
            // 扬州炒饭。
            new Definition("yangzhou_fried_rice", 12, ModEffects.NOURISHMENT, 13, 8, 13),
            // 酱油炒饭。
            new Definition("soy_sauce_fried_rice", 11, ModEffects.NOURISHMENT, 13, 8, 13),
            // 番茄鸡蛋面。
            new Definition("tomato_egg_noodles", 11, ModEffects.NOURISHMENT, 13, 8, 13),
            // 卤肉饭。
            new Definition("braised_pork_rice", 12, ModEffects.NOURISHMENT, 13, 8, 13));

    private HomeCookingMenu() {}

    /**
     * 提供本批家常菜的营养、效果与摆放尺寸。
     *
     * @return 按肉菜、素菜、汤羹、主食排列的只读定义，不含基础豆腐
     */
    static List<Definition> all() {
        return MEALS;
    }

    /**
     * 连接同名物品、摆盘与食用属性的一条登记定义。
     *
     * @param id 未占用的 snake_case 注册路径，不能为空
     * @param nutrition 每份恢复的饥饿值，须为正，1 点为半格；增大后更顶饿
     * @param effect 食用后持续 60 秒的一级效果，null 表示无效果
     * @param width 选框宽度，1 至 16，单位为 1/16 格
     * @param height 选框高度，1 至 16，单位为 1/16 格
     * @param depth 选框深度，1 至 16，单位为 1/16 格
     */
    record Definition(String id, int nutrition, RegistryEntry<StatusEffect> effect,
                      int width, int height, int depth) {}
}
