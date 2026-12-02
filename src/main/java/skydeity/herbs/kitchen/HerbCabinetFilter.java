package skydeity.herbs.kitchen;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import skydeity.herbs.HerbsItems;
import skydeity.herbs.decoction.HerbBrewing;
import skydeity.herbs.decoction.HerbProfile;

import java.util.HashSet;
import java.util.Set;

/**
 * 中药储物柜收什么（第 62 批）。
 *
 * <p>只认「能入药的东西」，别的一概不收 —— 免得柜子变成第二个杂物箱：</p>
 * <ul>
 *   <li>{@link HerbBrewing} 里登记的<b>药材本体</b>（22 味，含狐星花 / 四叶草）；</li>
 *   <li>全部<b>炮制品</b>：切片 / 药粉 / 雪莲干。<b>生的和晒过的都收</b> —— 两者是同一件物品，
 *       区别只在 {@code skydeityherbs:dried} 组件，所以「炮制一半」的东西也能先存进来；</li>
 *   <li>中药杯（熬好的成品）。</li>
 * </ul>
 *
 * <p>★ 集合是懒建的：{@link HerbsItems} 里的 {@code DeferredItem} 要等注册表填完才有值，
 * 这个类第一次被用到是方块实体读存档 / 玩家开界面，那时早已注册完毕。</p>
 */
public final class HerbCabinetFilter {

    private static Set<Item> cached;

    public static boolean accepts(ItemStack stack) {
        return stack != null && !stack.isEmpty() && allowed().contains(stack.getItem());
    }

    public static Set<Item> allowed() {
        if (cached == null) {
            Set<Item> set = new HashSet<>();
            for (HerbProfile profile : HerbBrewing.all()) {
                set.add(profile.herb().get());
            }
            for (DeferredItem<Item> item : HerbsItems.PREPARED_ITEMS.values()) {
                set.add(item.get());
            }
            set.add(HerbsItems.HERBAL_CUP.get());
            cached = set;
        }
        return cached;
    }

    private HerbCabinetFilter() {
    }
}
