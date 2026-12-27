package farmerdelight.pouch;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import farmerdelight.core.registry.ModIdentifier;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

import java.util.ArrayList;
import java.util.List;

/** 随袋保存的格子快照。只裁去末尾空格，保留玩家摆放顺序，菜单和掉落物均不直接持有快照内的堆栈。 */
final class SeedPouchContents {
    /** 固定六行，每行九格，容量与大型箱子一致。 */
    static final int SLOT_COUNT = 54;
    /** 新袋默认开启拾取，首次存物或切换开关时才写入组件。 */
    private static final SeedPouchContents EMPTY = new SeedPouchContents(List.of(), true);
    /** 保留已有存档的列表格式，以便安全取回旧袋超出的种子。 */
    private static final ComponentType<SeedPouchContents> TYPE = ComponentType.<SeedPouchContents>builder()
            .codec(RecordCodecBuilder.create(instance -> instance.group(
                    ItemStack.OPTIONAL_CODEC.listOf().fieldOf("stacks").forGetter(value -> value.stacks),
                    com.mojang.serialization.Codec.BOOL.fieldOf("automatic").forGetter(value -> value.automatic)
            ).apply(instance, SeedPouchContents::new)))
            .packetCodec(PacketCodec.tuple(ItemStack.OPTIONAL_LIST_PACKET_CODEC, value -> value.stacks,
                    PacketCodecs.BOOL, value -> value.automatic, SeedPouchContents::new)).build();

    private final List<ItemStack> stacks;
    private final boolean automatic;
    private final int occupied;

    private SeedPouchContents(List<ItemStack> stacks, boolean automatic) {
        // 旧袋超过 54 格时去掉空隙，让剩余种子随取随补；普通袋仍保留玩家的摆放顺序。
        this.stacks = stacks.size() > SLOT_COUNT
                ? stacks.stream().filter(stack -> !stack.isEmpty()).toList() : List.copyOf(stacks);
        this.automatic = automatic;
        this.occupied = (int) this.stacks.stream().filter(stack -> !stack.isEmpty()).count();
    }

    /** 在物品注册阶段登记存档和网络共用的组件。 */
    static void register() {
        Registry.register(Registries.DATA_COMPONENT_TYPE, ModIdentifier.of("seed_pouch"), TYPE);
    }

    /**
     * 读取种子袋数据。
     * @param pouch 种子袋，不能为 null
     * @return 当前快照，新袋返回默认空快照
     */
    static SeedPouchContents of(ItemStack pouch) {
        return pouch.getOrDefault(TYPE, EMPTY);
    }

    /**
     * 判断手动存入和自动拾取共用的准入条件。
     * @param stack 候选物品，不能为 null，可为空堆栈
     * @return 属于通用种子标签且不携带容器时为真
     */
    static boolean accepts(ItemStack stack) {
        return stack.isIn(ConventionalItemTags.SEEDS) && stack.getItem().canBeNested()
                && !stack.contains(DataComponentTypes.CONTAINER) && !stack.contains(DataComponentTypes.BUNDLE_CONTENTS);
    }

    /**
     * 统计实际占用的格子，未满的堆栈也算一组。
     * @return 已储存组数，非负
     */
    int occupied() {
        return occupied;
    }

    /**
     * 查询自动拾取开关。
     * @return 是否优先接收地面种子
     */
    boolean automatic() {
        return automatic;
    }

    /**
     * 切换当前袋子的拾取偏好，复用未改动的堆栈。
     * @param pouch 所属种子袋，不能为 null
     */
    void toggle(ItemStack pouch) {
        pouch.set(TYPE, new SeedPouchContents(stacks, !automatic));
    }

    /**
     * 将袋内种子复制到固定大小的菜单，旧存档超出的部分等腾出空位后再显示。
     * @param inventory 袋内 54 格库存，不能为 null
     */
    void load(Inventory inventory) {
        // 空位也要覆盖，避免自动拾取或旧袋补位后保留旧堆栈。
        for (int i = 0; i < SLOT_COUNT; i++) {
            inventory.setStack(i, i < stacks.size() ? stacks.get(i).copy() : ItemStack.EMPTY);
        }
    }

    /**
     * 只替换本次点击修改过的格子，保留尚未取回的旧存档物品。
     * @param pouch 打开的种子袋，不能为 null
     * @param inventory 点击后的 54 格库存，不能为 null
     */
    void save(ItemStack pouch, Inventory inventory) {
        List<ItemStack> edited = null;
        // 只在确有变化时构建新快照，背包内部操作无需重写袋子。
        for (int index = 0; index < SLOT_COUNT; index++) {
            ItemStack before = index < stacks.size() ? stacks.get(index) : ItemStack.EMPTY;
            ItemStack after = inventory.getStack(index);
            if (ItemStack.areEqual(before, after)) continue;
            if (edited == null) edited = new ArrayList<>(stacks);
            // 允许把第一粒种子放到任意位置，空隙以空堆栈保留。
            while (edited.size() <= index) edited.add(ItemStack.EMPTY);
            edited.set(index, after.copy());
        }
        if (edited == null) return;
        // 省去末尾空格，减少存档和同步开销。
        while (!edited.isEmpty() && edited.getLast().isEmpty()) edited.removeLast();
        pouch.set(TYPE, new SeedPouchContents(edited, automatic));
    }

    /**
     * 自动拾取先补同类，再用空格，袋满时保留余量交给下一个袋子或背包。
     * @param pouch 接收种子的袋子，不能为 null
     * @param source 已通过准入检查的种子，不能为 null，原地扣减成功存入的数量
     * @return 至少收下一粒时为真
     */
    boolean insert(ItemStack pouch, ItemStack source) {
        // 超出容量的旧袋只允许取出。
        if (occupied > SLOT_COUNT) return false;
        List<ItemStack> edited = new ArrayList<>(stacks);
        int originalCount = source.getCount();
        // 比较全部组件，避免把自定义名称不同的种子合并。
        for (int i = 0; i < stacks.size() && !source.isEmpty(); i++) {
            ItemStack stored = stacks.get(i);
            if (!ItemStack.areItemsAndComponentsEqual(stored, source)) continue;
            int moved = Math.min(source.getCount(), stored.getMaxCount() - stored.getCount());
            if (moved <= 0) continue;
            edited.set(i, stored.copyWithCount(stored.getCount() + moved));
            source.decrement(moved);
        }
        // 只在固定的 54 格内分配空位，不能追加第 55 组。
        for (int i = 0; i < SLOT_COUNT && !source.isEmpty(); i++) {
            if (i == edited.size()) edited.add(ItemStack.EMPTY);
            if (edited.get(i).isEmpty()) edited.set(i, source.split(source.getMaxCount()));
        }
        // 满袋无需重写组件或刷新菜单。
        if (source.getCount() == originalCount) return false;
        pouch.set(TYPE, new SeedPouchContents(edited, automatic));
        return true;
    }

    /**
     * 按堆栈内容比较两端解码得到的快照。
     * @param other 待比较对象，可为 null
     * @return 开关和每格物品均相同时为真
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof SeedPouchContents value
                && automatic == value.automatic && ItemStack.stacksEqual(stacks, value.stacks);
    }

    /**
     * 计算与快照相等规则一致的哈希。
     * @return 开关和库存的组合哈希值
     */
    @Override
    public int hashCode() {
        return 31 * ItemStack.listHashCode(stacks) + Boolean.hashCode(automatic);
    }
}
