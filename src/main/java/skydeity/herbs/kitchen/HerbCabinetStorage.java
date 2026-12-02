package skydeity.herbs.kitchen;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 中药储物柜的存储（第 62 批）：<b>类型无限、每类 65536</b>。
 *
 * <h2>为什么不用 ItemStackHandler</h2>
 * <p>原版容器是「固定槽位 × 每格最多 64」。柜子要的是「一个类型一条记录、最多 65536 个」，
 * 槽位数事先不知道，所以这里用一条 {@link Entry} 列表：</p>
 * <ul>
 *   <li>每条记录只存<b>一个样本</b>（数量固定 1）+ 一个 {@code long} 存量 —— 物品的组件
 *       （比如 {@code dried}）参与同类判定，所以生的药片和晒过的药片是两条；</li>
 *   <li>清单顺序 = 存入顺序，<b>只有一页 48 格</b>（第 66 批删掉翻页），不排序、不合并不同物品；</li>
 *   <li>取空的记录<b>不删</b>，只把存量记 0：这样同页其它东西不会「往前挤一格」，
 *       下次存同一种药又能填回原位。存档时跳过空记录，所以不会越存越大。</li>
 * </ul>
 *
 * <p>存量用 {@code long} 是为了「65536 × 很多类型」时总数不溢出；单条上限仍是
 * {@link #MAX_PER_TYPE}。界面显示走 {@link #display(int, int)} —— {@code ItemStack}
 * 的数量最多 99，装不下 65536，所以图标只用来认物品，真实数字另外画。</p>
 */
public final class HerbCabinetStorage {

    /** 每个类型最多存这么多个。 */
    public static final long MAX_PER_TYPE = 65536L;

    /** 柜面 8×6 一页，所以最多记 48 种（第 66 批：删掉翻页，只有一页）。 */
    public static final int MAX_TYPES = 48;

    /** 一条「类型」。{@code sample} 的数量永远是 1。 */
    public static final class Entry {
        private ItemStack sample;
        private long count;

        private Entry(ItemStack sample, long count) {
            this.sample = sample;
            this.count = count;
        }

        public ItemStack sample() {
            return this.sample;
        }

        public long count() {
            return this.count;
        }

        public boolean isEmpty() {
            return this.count <= 0;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    public int size() {
        return this.entries.size();
    }

    public Entry entry(int index) {
        return index >= 0 && index < this.entries.size() ? this.entries.get(index) : null;
    }

    public long count(int index) {
        Entry entry = entry(index);
        return entry == null ? 0L : entry.count();
    }

    /** 最后一个有货的记录下标 + 1；尾部的空记录不算（界面上的「共 N 种」用它）。 */
    public int usedSize() {
        for (int i = this.entries.size() - 1; i >= 0; i--) {
            if (!this.entries.get(i).isEmpty()) {
                return i + 1;
            }
        }
        return 0;
    }

    public boolean isEmpty() {
        return usedSize() == 0;
    }

    /** 界面里显示的栈：数量截到 {@code max}（图标只是用来认物品的）。 */
    public ItemStack display(int index, int max) {
        Entry entry = entry(index);
        if (entry == null || entry.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return entry.sample.copyWithCount((int) Math.min(entry.count, Math.max(1, max)));
    }

    /**
     * 收一批货，返回<b>没装下</b>的数量（0 = 全收）。
     *
     * <p>先并到同类记录里（最多 65536），再找空记录复用，最后才追加新记录。</p>
     */
    public long insert(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !HerbCabinetFilter.accepts(stack)) {
            return stack == null ? 0 : stack.getCount();
        }
        long remaining = stack.getCount();
        ItemStack single = stack.copyWithCount(1);

        for (Entry entry : this.entries) {
            if (entry.isEmpty() || !ItemStack.isSameItemSameComponents(entry.sample, single)) {
                continue;
            }
            long space = MAX_PER_TYPE - entry.count;
            if (space <= 0) {
                continue;
            }
            long moved = Math.min(space, remaining);
            entry.count += moved;
            remaining -= moved;
            if (remaining <= 0) {
                return 0L;
            }
        }

        for (Entry entry : this.entries) {
            if (!entry.isEmpty()) {
                continue;
            }
            entry.sample = single.copy();
            entry.count = Math.min(MAX_PER_TYPE, remaining);
            remaining -= entry.count;
            if (remaining <= 0) {
                return 0L;
            }
        }

        // 48 个位置满了就不再开新条目，多的原样留在外面
        if (this.entries.size() >= MAX_TYPES) {
            return remaining;
        }
        long take = Math.min(MAX_PER_TYPE, remaining);
        this.entries.add(new Entry(single.copy(), take));
        return remaining - take;
    }

    /** 往第 {@code index} 条上再加 {@code amount}（只加不建，界面合并用）。 */
    public void addAt(int index, int amount) {
        Entry entry = entry(index);
        if (entry == null || entry.isEmpty() || amount <= 0) {
            return;
        }
        entry.count = Math.min(MAX_PER_TYPE, entry.count + amount);
    }

    /** 往空位放一件新东西（数量取栈里的数量）。 */
    public void placeAt(int index, ItemStack stack) {
        if (index < 0 || index >= MAX_TYPES) {
            return;
        }
        if (stack == null || stack.isEmpty() || !HerbCabinetFilter.accepts(stack)) {
            return;
        }
        ensureSize(index + 1);
        Entry entry = this.entries.get(index);
        entry.sample = stack.copyWithCount(1);
        entry.count = Math.min(MAX_PER_TYPE, stack.getCount());
    }

    /** 清空第 {@code index} 条（玩家把格子拖空时）。 */
    public void clearAt(int index) {
        Entry entry = entry(index);
        if (entry != null) {
            entry.count = 0L;
        }
    }

    /**
     * 从第 {@code index} 条扣 {@code amount} 个，返回取出来的栈（数量 = 实际扣掉的）。
     *
     * <p>注意 {@code ItemStack} 一个栈最多 99，所以调用方给的 {@code amount} 必须已经
     * 限在一组以内；界面那边是 64。</p>
     */
    public ItemStack extract(int index, int amount) {
        Entry entry = entry(index);
        if (entry == null || entry.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int take = (int) Math.min(Math.min(amount, entry.count), 99);
        entry.count -= take;
        return entry.sample.copyWithCount(take);
    }

    /** 只算不扣：给自动化的 simulate 用。 */
    public ItemStack previewExtract(int index, int amount) {
        Entry entry = entry(index);
        if (entry == null || entry.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int take = (int) Math.min(Math.min(amount, entry.count), 99);
        return entry.sample.copyWithCount(take);
    }

    // ------------------------------------------------------------------ 存档

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : this.entries) {
            if (entry.isEmpty()) {
                continue;
            }
            CompoundTag one = new CompoundTag();
            one.put("Item", entry.sample.save(registries));
            one.putLong("Count", entry.count);
            list.add(one);
        }
        tag.put("Items", list);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        this.entries.clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            Tag itemTag = one.get("Item");
            if (itemTag == null) {
                continue;
            }
            ItemStack sample = ItemStack.parse(registries, itemTag).orElse(ItemStack.EMPTY);
            long count = Math.min(MAX_PER_TYPE, Math.max(0L, one.getLong("Count")));
            if (sample.isEmpty() || count <= 0 || !HerbCabinetFilter.accepts(sample)) {
                continue;
            }
            if (this.entries.size() >= MAX_TYPES) {
                break;
            }
            this.entries.add(new Entry(sample.copyWithCount(1), count));
        }
    }

    private void ensureSize(int size) {
        while (this.entries.size() < size && this.entries.size() < MAX_TYPES) {
            this.entries.add(new Entry(ItemStack.EMPTY, 0L));
        }
    }
}
