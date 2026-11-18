package skydeity.herbs;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * 玄枢骨粉（第 6 批）：效果与原版骨粉完全一致，但<b>不消耗</b>。
 *
 * <p>做法是老老实实调用父类 {@link BoneMealItem#useOn}（催熟作物、催草、催水生植物这些判定
 * 全在原版里），只在外层把「被减掉的那一份」补回去 —— 比重新实现一遍骨粉规则可靠得多。
 * 堆叠上限 1（在注册处 {@code stacksTo(1)}），所以补 {@code setCount(before)} 不会影响别的东西。</p>
 */
public class XuanShuBoneMealItem extends BoneMealItem {

    public XuanShuBoneMealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        int before = stack.getCount();
        InteractionResult result = super.useOn(context);
        if (stack.getCount() < before) {
            stack.setCount(before);
        }
        return result;
    }
}
