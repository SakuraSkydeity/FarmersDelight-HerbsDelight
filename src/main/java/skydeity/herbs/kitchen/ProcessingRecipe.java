package skydeity.herbs.kitchen;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 石臼 / 晒网共用的一条「加工配方」（第 49 批；第 54 批加了输入过滤器）。
 *
 * <p>配方写在代码里（{@link ProcessingRecipes}），和 {@code HerbBrewing} 那张药材表同一套口径 ——
 * 加一条生产线只要往表里 {@code of(...)} 一行，不用再写 JSON 与序列化器。</p>
 *
 * <p><b>匹配规则</b>：输入槽里「有东西的格子」数量必须与 {@link #inputs} 一致，
 * 且物品一一对得上（<b>与格子顺序无关</b>，也不看堆叠数）。所以
 * 「1 甘蔗」和「1 甘蔗 + 1 骨头」是两条不同配方，前者在后者摆法下不会误触发。</p>
 *
 * <p>★ 第 54 批多了一个 {@link #accept}：炮制品「生的」和「已晒」是<b>同一件物品</b>，
 * 只靠 {@code items} 比对会让晒网把晒好的再晒一遍。加一层堆级过滤，晒网那条就写成
 * 「只收没有 {@code dried} 组件的」。</p>
 *
 * @param inputs 需要的物品（每种 1 个、可重复，重复即需要两个）
 * @param result 产物
 * @param time   加工时长（tick）
 * @param accept 额外的堆级条件（默认全收）
 */
public record ProcessingRecipe(List<Item> inputs, ItemStack result, int time,
                               Predicate<ItemStack> accept) {

    /** 便捷构造：产物 = {@code result × count}，不限状态。 */
    public static ProcessingRecipe of(Item result, int count, int time, Item... inputs) {
        return new ProcessingRecipe(List.of(inputs), new ItemStack(result, count), time, stack -> true);
    }

    /** 带状态的产物 / 输入过滤（晒干那条用得到）。 */
    public static ProcessingRecipe of(ItemStack result, int time, Predicate<ItemStack> accept,
                                      Item... inputs) {
        return new ProcessingRecipe(List.of(inputs), result, time, accept);
    }

    /**
     * @param filled 输入槽里所有<b>非空</b>的堆（顺序随意）
     */
    public boolean matches(List<ItemStack> filled) {
        if (filled.size() != this.inputs.size()) {
            return false;
        }
        List<Item> pool = new ArrayList<>(this.inputs);
        for (ItemStack stack : filled) {
            if (!this.accept.test(stack)) {
                return false;
            }
            if (!pool.remove(stack.getItem())) {
                return false;
            }
        }
        return pool.isEmpty();
    }
}
