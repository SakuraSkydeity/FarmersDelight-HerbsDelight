package skydeity.herbs.decoction;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import skydeity.herbs.HerbsItems;
import skydeity.herbs.kitchen.PreparedHerbItem;

import java.util.List;
import java.util.function.Supplier;

/**
 * 一味药：<b>哪件物品 + 给什么</b>。
 *
 * <p>用 {@link Supplier} 存物品，是为了让静态初始化时不必先把注册表取出来 ——
 * 药材表在模组构造期就能建好，真正拿物品时（熬好 / 喝下 / 画提示）才解析。</p>
 *
 * <p>★ 第 57 批起砂锅只收<b>已炮制</b>的成品（药片 / 药粉 / 雪莲干），所以这里分两件物品：</p>
 * <ul>
 *   <li>{@code herb} —— 药材本体（地里长出来的那件），提示里写「怎么炮制」用它；</li>
 *   <li>{@code ingredient} —— 真正能丢进砂锅的那件；花类（狐星花 / 四叶草）没有炮制形态，
 *       两者就是同一件。</li>
 * </ul>
 *
 * @param id         稳定 id（写进中药杯的组件里，改名不会丢药性）
 * @param herb       药材本体
 * @param ingredient 入锅用的那件（一般是炮制品）
 * @param needsDried 入锅时要不要求 {@code skydeityherbs:dried} 组件
 * @param form       炮制形态（null = 不需要炮制）
 * @param effects    这味药的效果条目，按顺序结算
 */
public record HerbProfile(String id, Supplier<? extends Item> herb, Supplier<? extends Item> ingredient,
                          boolean needsDried, HerbsItems.Form form, List<HerbEffect> effects) {

    public HerbProfile {
        effects = List.copyOf(effects);
    }

    /** 中药杯提示里画的那枚图标：用真正下锅的那件。 */
    public ItemStack icon() {
        return new ItemStack(this.ingredient.get());
    }

    /** 是不是药材本体。 */
    public boolean matchesHerb(ItemStack stack) {
        return !stack.isEmpty() && stack.is(this.herb.get());
    }

    /** 能不能丢进砂锅：炮制品，而且（如果要）已经晒过。 */
    public boolean matchesIngredient(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(this.ingredient.get())) {
            return false;
        }
        return !this.needsDried || PreparedHerbItem.isDried(stack);
    }

    /** 本体或炮制品都算这一味（提示用，不管晒没晒）。 */
    public boolean matches(ItemStack stack) {
        return matchesHerb(stack) || (!stack.isEmpty() && stack.is(this.ingredient.get()));
    }
}
