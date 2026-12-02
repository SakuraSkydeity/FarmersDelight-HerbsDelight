package skydeity.herbs.decoction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import skydeity.herbs.SkydeityHerbs;

import java.util.List;

/**
 * 药材物品的「入药」提示（第 28 批）。
 *
 * <p>所有在 {@link HerbBrewing} 里登记过的物品，鼠标移上去都会多出：</p>
 * <pre>
 * 入药：
 *   状态：生命提升 II、再生 I
 *   属性：最大生命 +4.0
 * 炮制：
 *   用玄枢砧板切片，再放上玄枢晒网晒 30 秒
 * </pre>
 * <p>「炮制：」顶格，下一行缩进一格写方法（与「入药：」的缩进一致，58 批口径）。砂锅只收已炮制的成品，
 * 所以药材本体提示里必须写清楚怎么处理；花类没有炮制形态，那行写「不用炮制，直接入锅」。</p>
 * <p><b>不写时长</b>（用户口径），排版与中药杯里那几行完全一致（都走
 * {@link HerbEffect#summarize}）。</p>
 *
 * <p>写成事件而不是给每件物品换类：药材是 {@code registerSimpleItem} 注册的普通物品，
 * 一件一件改类既啰嗦又容易漏；这里按「物品在不在药材表里」统一加。</p>
 */
@EventBusSubscriber(modid = SkydeityHerbs.MODID)
public final class HerbLore {

    private HerbLore() {
    }

    /** 炮制方法那一行的语言键。 */
    private static String methodKey(skydeity.herbs.HerbsItems.Form form) {
        String prefix = "tooltip." + SkydeityHerbs.MODID + ".craft_";
        if (form == null) {
            return prefix + "none";
        }
        return switch (form) {
            case SLICE -> prefix + "slice";
            case POWDER -> prefix + "powder";
            case DRIED -> prefix + "dried";
        };
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().isEmpty()) {
            return;
        }
        HerbBrewing.of(event.getItemStack()).ifPresent(profile -> {
            List<Component> tooltip = event.getToolTip();
            tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herb_use")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.addAll(HerbEffect.summarize(profile.effects(), 1));

            // 炮制方法只写在药材本体上（炮制品自己不需要再看一遍）
            if (profile.matchesHerb(event.getItemStack())) {
                tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".craft")
                        .withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.literal("  ")
                        .append(Component.translatable(methodKey(profile.form()))
                                .withStyle(style -> style.withColor(ChatFormatting.DARK_GRAY)
                                        .withItalic(false))));
            }
        });
    }
}
