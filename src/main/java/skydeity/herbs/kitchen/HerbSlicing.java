package skydeity.herbs.kitchen;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import skydeity.herbs.HerbsItems;

/**
 * 药材切片的「代码表」（第 59 批）。
 *
 * <p>以前这 11 条是 `farmersdelight:cutting` 的 JSON，挂在农夫乐事那套配方系统上 ——
 * 那条路上任何一块砧板都能切，锁不住「只能用玄枢砧板」。现在改成代码表 + 方块事件
 * （{@link HerbSlicingEvents}）：只在玄枢砧板上、只用玄枢菜刀才切得动，别的砧板连配方都没有。</p>
 *
 * <p>产物与以前一致：一刀出 2 片生的炮制品（还要上晒网）。代价是配方查看器里看不到 —— 用户口径
 * 「不做 JEI 适配」，提示写在药材的炮制 lore 里。</p>
 */
public final class HerbSlicing {

    /** 一刀出几片。 */
    public static final int SLICES = 2;

    private HerbSlicing() {
    }

    /**
     * 这个堆能不能切片。
     *
     * @return 切出来的那一份（空的 = 不是可切片的药材）
     */
    public static ItemStack slicesOf(ItemStack stored) {
        if (stored.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (HerbsItems.Prepared prepared : HerbsItems.PREPARED_DEFS) {
            if (prepared.form() != HerbsItems.Form.SLICE) {
                continue;
            }
            if (!stored.is(prepared.herb().get())) {
                continue;
            }
            Item slice = HerbsItems.PREPARED_ITEMS.get(prepared.id()).get();
            return new ItemStack(slice, SLICES);
        }
        return ItemStack.EMPTY;
    }

    /** 扣一点耐久。不用 {@code hurtAndBreak}：各版本签名不一样，这里只要行为稳定。 */
    static void wearKnife(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return;
        }
        int next = stack.getDamageValue() + 1;
        if (next >= stack.getMaxDamage()) {
            stack.shrink(1);
        } else {
            stack.setDamageValue(next);
        }
    }
}
