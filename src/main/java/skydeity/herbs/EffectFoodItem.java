package skydeity.herbs;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * 带状态效果的果实 / 卷饼（第 5 批立，第 8 批改成「传 supplier」）。
 *
 * <p>1.21 的 {@code FoodProperties} 只负责「吃下去给什么」，<b>不会自己写进物品提示</b>
 * （不像 {@code PotionContents} 那样自带 {@code addToTooltip}）。所以这里补一段
 * {@link #appendHoverText}，格式照原版药水：先一行灰字「食用后：」，再逐条效果 ——
 * 名称按药水那样上色（有益=蓝、有害=红），等级用罗马数字、时长用 {@code 分:秒}。</p>
 *
 * <p>★ 这里收的是 {@link Supplier} 而不是现成的实例：自定义状态在<b>物品注册那一刻</b>
 * 可能还没绑定到注册表，直接取 {@code HerbsEffects.HEAL.get()} 会炸；
 * 存成 supplier，等吃 / 看提示时再取就安全了。</p>
 */
public class EffectFoodItem extends Item {

    private final List<Supplier<MobEffectInstance>> effects;

    @SafeVarargs
    public EffectFoodItem(Properties properties, Supplier<MobEffectInstance>... effects) {
        super(properties);
        this.effects = List.of(effects);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (this.effects.isEmpty()) {
            return;
        }

        tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".when_eaten")
                .withStyle(ChatFormatting.GRAY));

        for (Supplier<MobEffectInstance> supplier : this.effects) {
            MobEffectInstance effect = supplier.get();
            Component name = effect.getEffect().value().getDisplayName();
            if (effect.getAmplifier() > 0) {
                name = Component.translatable("potion.withAmplifier", name,
                        Component.literal(roman(effect.getAmplifier() + 1)));
            }
            ChatFormatting color = effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL
                    ? ChatFormatting.BLUE : ChatFormatting.RED;
            tooltip.add(Component.translatable("potion.withDuration", name, duration(effect.getDuration()))
                    .withStyle(color));
        }
    }

    /** 中文原版用的就是「分:秒」，这里保持一致（超过一小时也只写分钟）。 */
    private static String duration(int ticks) {
        int totalSeconds = ticks / 20;
        return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    /** 1..10 的罗马数字，够药水等级用了。 */
    private static String roman(int value) {
        String[] table = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return value >= 1 && value < table.length ? table[value] : String.valueOf(value);
    }
}
