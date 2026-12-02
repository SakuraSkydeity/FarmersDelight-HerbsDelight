package skydeity.herbs.kitchen;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import skydeity.herbs.HerbsItems;

import java.util.ArrayList;
import java.util.List;

/**
 * 石臼（捣 / 磨）与玄枢晒网（晒）的配方表。
 *
 * <h2>第 54 批起是一整条炮制线</h2>
 * <ol>
 *   <li><b>砧板切片</b>（第 59 批改成代码表）：{@code 药材 → <药材>_slice ×2}，
 *       由 {@link HerbSlicingEvents} 拦右击处理 —— 只在玄枢砧板 + 玄枢菜刀，没有 JSON 配方，也不进 JEI；</li>
 *   <li><b>石臼磨粉</b>（{@link #milling()}）：{@code 药材 → <药材>_powder}，5 秒；</li>
 *   <li><b>晒网晒干</b>（{@link #drying()}）：{@code 生的炮制品 → 同一件物品 + dried 组件}，30 秒；
 *       天山雪莲这种整朵晒的（{@link HerbsItems.Form#DRIED}）直接 {@code 药材 → 成品}，不经刀臼。</li>
 * </ol>
 *
 * <p>★ 为什么懒加载：这两张表要读 {@code HerbsItems} 里<b>已注册</b>的 {@code Item}，
 * 组件 {@code skydeityherbs:dried} 也要等注册完才拿得到；写成静态常量会在类加载时提前摸注册表。</p>
 *
 * <p>原版那几条（甘蔗 → 糖、骨头 → 骨粉、海带 → 干海带、湿海绵 → 海绵）保留 ——
 * 石臼和晒网本来就是通用机器，不冲突。</p>
 */
public final class ProcessingRecipes {

    /** 石臼磨粉时长（5 秒）。 */
    public static final int GRIND_TIME = 100;

    /** 晒网晒干时长（30 秒，跟砂锅一锅药同节奏）。 */
    public static final int DRY_TIME = 600;

    private static List<ProcessingRecipe> milling;
    private static List<ProcessingRecipe> drying;

    private ProcessingRecipes() {
    }

    /** 石臼：捣碎 + 磨粉。 */
    public static List<ProcessingRecipe> milling() {
        if (milling == null) {
            List<ProcessingRecipe> list = new ArrayList<>();
            // 原版打底（保留）：甘蔗 → 糖、骨头 → 骨粉
            list.add(ProcessingRecipe.of(Items.SUGAR, 2, 60, Items.SUGAR_CANE));
            list.add(ProcessingRecipe.of(Items.SUGAR, 4, 60, Items.SUGAR_CANE, Items.SUGAR_CANE));
            list.add(ProcessingRecipe.of(Items.BONE_MEAL, 3, 60, Items.BONE));
            // 药材磨粉
            for (HerbsItems.Prepared p : HerbsItems.PREPARED_DEFS) {
                if (p.form() == HerbsItems.Form.POWDER) {
                    list.add(ProcessingRecipe.of(prepared(p), 1, GRIND_TIME, p.herb().get()));
                }
            }
            milling = List.copyOf(list);
        }
        return milling;
    }

    /** 晒网：晒干 + 把炮制品晒成「已炮制」。 */
    public static List<ProcessingRecipe> drying() {
        if (drying == null) {
            List<ProcessingRecipe> list = new ArrayList<>();
            list.add(ProcessingRecipe.of(Items.DRIED_KELP, 1, DRY_TIME, Items.KELP));
            list.add(ProcessingRecipe.of(Items.SPONGE, 1, DRY_TIME, Items.WET_SPONGE));
            for (HerbsItems.Prepared p : HerbsItems.PREPARED_DEFS) {
                Item item = prepared(p);
                if (p.form() == HerbsItems.Form.DRIED) {
                    // 整朵晒的（天山雪莲）：生药材一步晒成成品，不经过砧板 / 石臼
                    list.add(ProcessingRecipe.of(PreparedHerbItem.dried(item), DRY_TIME,
                            stack -> true, p.herb().get()));
                    continue;
                }
                list.add(ProcessingRecipe.of(PreparedHerbItem.dried(item), DRY_TIME,
                        stack -> !PreparedHerbItem.isDried(stack), item));
            }
            drying = List.copyOf(list);
        }
        return drying;
    }

    private static Item prepared(HerbsItems.Prepared p) {
        return HerbsItems.PREPARED_ITEMS.get(p.id()).get();
    }
}
