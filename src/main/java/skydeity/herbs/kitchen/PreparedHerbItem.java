package skydeity.herbs.kitchen;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 炮制品（片 / 粉）—— 一件物品、两种状态（第 54 批）。
 *
 * <p>切片（砧板）或磨粉（石臼）出来的都是<b>生</b>的，要放上玄枢晒网晒一遍才算炮制完成；
 * 两个阶段用的是同一件物品、同一张贴图，区别只在 {@link HerbsProcessingComponents#DRIED} 这个组件。
 * 提示里会写清楚现在处在哪一步，免得玩家拿着一堆生的去合成。</p>
 */
public class PreparedHerbItem extends Item {

    public PreparedHerbItem(Item.Properties properties) {
        super(properties);
    }

    /** 这件东西晒过没有。没有组件 = 没晒。 */
    public static boolean isDried(ItemStack stack) {
        return stack.getOrDefault(HerbsProcessingComponents.DRIED.get(), Boolean.FALSE);
    }

    /** 已炮制的那一版（创造栏 / 晒网产物 / 配方比对都用它）。 */
    public static ItemStack dried(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(HerbsProcessingComponents.DRIED.get(), Boolean.TRUE);
        return stack;
    }

    /** 生的那一版（切片 / 磨粉的产物）。 */
    public static ItemStack fresh(Item item) {
        return new ItemStack(item);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        boolean dried = isDried(stack);
        tooltip.add(Component.translatable(dried
                        ? "tooltip.skydeityherbs.dried"
                        : "tooltip.skydeityherbs.undried")
                .withStyle(dried ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }
}
