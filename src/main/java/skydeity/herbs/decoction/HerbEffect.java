package skydeity.herbs.decoction;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import skydeity.herbs.SkydeityHerbs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 「一味药能做什么」的一条条目。
 *
 * <p>整个熬药系统只认识这个接口，<b>加新药材不需要碰砂锅、杯子、界面或配方</b> ——
 * 在 {@link HerbBrewing} 里给那件物品挂一个 {@link HerbProfile}，往里塞几条本接口的实现即可。</p>
 *
 * <h2>两条线分开</h2>
 * <ul>
 *   <li>{@link Buff} —— 原版的 {@code MobEffect}（抗性提升 / 生命提升 / 夜视……）；</li>
 *   <li>{@link Attr} —— 玩家属性（最大生命 / 护甲 / 抗击退 / 方块与生物交互距离……），
 *       由 {@link HerbAttributes} 记到期时间、到点收回。</li>
 * </ul>
 *
 * <p>提示里只写「效果」，<b>不写时长</b>（用户口径）；时长只在内部生效。</p>
 *
 * <p><b>剂数</b>：同一味药在锅里占几格就是几剂。状态按时长倍增（30 秒 × 剂数），
 * 属性按数值倍增（+2 × 剂数），见 {@link #apply} 的 {@code doses} 参数。</p>
 */
public sealed interface HerbEffect permits HerbEffect.Buff, HerbEffect.Attr {

    /**
     * 对玩家结算这一条。
     *
     * @param herbId 药材 id（给属性修饰符起唯一名字用）
     * @param index  同一味药里的第几条（同一属性挂两次也不会互相顶掉）
     * @param doses  这味药在杯子里有几剂（1 剂 = 30 秒 / 基础数值）
     */
    void apply(ServerPlayer player, String herbId, int index, int doses);

    /**
     * 提示里的一条（不含时长）。
     *
     * @param doses 剂数：属性会把数值乘上去，状态只改时长、提示里看不出来
     */
    Component describe(int doses);

    /**
     * 把一组条目压成最多两行：「状态：A、B」「属性：C」。
     *
     * <p>药材物品与中药杯共用这一份排版，两处提示永远长得一样。</p>
     */
    static List<Component> summarize(List<HerbEffect> effects, int doses) {
        List<Component> buffs = new ArrayList<>();
        List<Component> attrs = new ArrayList<>();
        for (HerbEffect effect : effects) {
            if (effect instanceof Buff) {
                buffs.add(effect.describe(doses));
            } else {
                attrs.add(effect.describe(doses));
            }
        }
        List<Component> lines = new ArrayList<>(2);
        if (!buffs.isEmpty()) {
            lines.add(line("buff", buffs));
        }
        if (!attrs.isEmpty()) {
            lines.add(line("attr", attrs));
        }
        return lines;
    }

    private static Component line(String kind, List<Component> parts) {
        MutableComponent text = Component.literal("  ")
                .append(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herb_kind_" + kind)
                        .withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal("：").withStyle(ChatFormatting.DARK_GRAY));
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                text.append(Component.literal("、").withStyle(ChatFormatting.DARK_GRAY));
            }
            text.append(parts.get(i));
        }
        return text;
    }

    /** 一条原版状态。 */
    record Buff(Supplier<MobEffectInstance> effect) implements HerbEffect {

        @Override
        public void apply(ServerPlayer player, String herbId, int index, int doses) {
            MobEffectInstance base = effect.get();
            int stacks = Math.max(1, Math.min(64, doses));
            // 状态只看时长：一剂 30 秒，几剂就乘几
            player.addEffect(new MobEffectInstance(base.getEffect(),
                    Math.max(1, base.getDuration()) * stacks, base.getAmplifier()));
        }

        @Override
        public Component describe(int doses) {
            MobEffectInstance inst = effect.get();
            Component name = inst.getEffect().value().getDisplayName();
            if (inst.getAmplifier() > 0) {
                name = Component.translatable("potion.withAmplifier", name,
                        Component.literal(roman(inst.getAmplifier() + 1)));
            }
            ChatFormatting color = inst.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL
                    ? ChatFormatting.BLUE : ChatFormatting.RED;
            // 用 empty().append 套色：不依赖 Component#copy，名字与等级都会被染成同色
            return Component.empty().append(name).withStyle(color);
        }
    }

    /** 一条限时属性。 */
    record Attr(Holder<Attribute> attribute, double amount,
                AttributeModifier.Operation operation, int seconds) implements HerbEffect {

        @Override
        public void apply(ServerPlayer player, String herbId, int index, int doses) {
            // 属性只看数值：一剂 +2，三剂就是 +6（时长仍是基础时长）
            double stacked = amount * Math.max(1, Math.min(64, doses));
            HerbAttributes.grant(player, herbId, index, attribute, stacked, operation, seconds);
        }

        @Override
        public Component describe(int doses) {
            Component name = Component.translatable(attribute.value().getDescriptionId());
            double stacked = amount * Math.max(1, Math.min(64, doses));
            String value = operation == AttributeModifier.Operation.ADD_VALUE
                    ? String.format("%s%.1f", stacked >= 0 ? "+" : "", stacked)
                    : String.format("%s%.0f%%", stacked >= 0 ? "+" : "", stacked * 100.0D);
            return Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herb_attribute", name, value)
                    .withStyle(ChatFormatting.AQUA);
        }
    }

    /** 1..10 的罗马数字。 */
    static String roman(int value) {
        String[] table = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return value >= 1 && value < table.length ? table[value] : String.valueOf(value);
    }
}
