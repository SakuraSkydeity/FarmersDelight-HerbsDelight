package skydeity.herbs.decoction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import skydeity.herbs.SkydeityHerbs;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 中药杯 —— 砂锅熬出来的成品，<b>一杯 = 一组药材</b>。
 *
 * <ul>
 *   <li>喝一次结算杯里所有药材的全部条目（状态 + 限时属性），然后掉 <b>1 点耐久</b>；</li>
 *   <li>总共 <b>8 点耐久</b>（8 次），用完杯子碎掉；</li>
 *   <li>杯里放了什么，物品提示就逐味列出来 —— 加新药材不用改这里，
 *       提示是从 {@link HerbBrewing} 的条目现算的。</li>
 * </ul>
 *
 * <p>创造模式里也照常掉耐久：这杯子是用来试效果的，掉耐久才看得出「八次」这个口径。</p>
 */
public class HerbalCupItem extends Item {

    /** 一杯能用几次（= 耐久点数）。 */
    public static final int USES = 8;

    public HerbalCupItem(Properties properties) {
        super(properties);
    }

    /**
     * 照药材表造一杯：<b>同一味药占几格就写几次</b>。
     *
     * <p>剂数靠「重复的 id」表达 —— 喝的时候按重复次数把状态时长 / 属性数值乘上去，
     * 组件结构不用改，旧杯子（没有重复项）也照常能用。</p>
     */
    public static ItemStack create(Collection<HerbProfile> herbs) {
        ItemStack stack = new ItemStack(skydeity.herbs.HerbsItems.HERBAL_CUP.get());
        List<String> ids = List.copyOf(herbs.stream().map(HerbProfile::id).toList());
        stack.set(HerbsDecoctionComponents.HERBS.get(), ids);
        return stack;
    }

    /** 杯里的药材 id；空杯返回空表。 */
    public static List<String> herbIds(ItemStack stack) {
        List<String> ids = stack.get(HerbsDecoctionComponents.HERBS.get());
        return ids == null ? List.of() : ids;
    }

    /** 杯里的药材（跳过已经不存在的 id，删物品 / 卸模组时不会炸）。重复项 = 剂数。 */
    public static List<HerbProfile> herbs(ItemStack stack) {
        List<HerbProfile> list = new ArrayList<>();
        for (String id : herbIds(stack)) {
            HerbBrewing.byId(id).ifPresent(list::add);
        }
        return list;
    }

    /** 按味归并，值是剂数。 */
    public static Map<HerbProfile, Integer> grouped(ItemStack stack) {
        Map<HerbProfile, Integer> map = new LinkedHashMap<>();
        for (HerbProfile profile : herbs(stack)) {
            map.merge(profile, 1, Integer::sum);
        }
        return map;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<HerbProfile> herbs = herbs(stack);
        if (herbs.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.consume(stack);
        }

        ServerPlayer serverPlayer = (ServerPlayer) player;
        for (Map.Entry<HerbProfile, Integer> entry : grouped(stack).entrySet()) {
            HerbProfile profile = entry.getKey();
            int doses = entry.getValue();
            List<HerbEffect> effects = profile.effects();
            for (int i = 0; i < effects.size(); i++) {
                // 剂数：状态叠时长，属性叠数值
                effects.get(i).apply(serverPlayer, profile.id(), i, doses);
            }
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.7F, 1.0F);
        wearOut(level, player, stack);
        player.getCooldowns().addCooldown(this, 20);
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }

    /** 掉 1 点耐久，掉满就碎。 */
    private static void wearOut(Level level, Player player, ItemStack stack) {
        int next = stack.getDamageValue() + 1;
        if (next >= stack.getMaxDamage()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6F, 1.2F);
            stack.shrink(1);
        } else {
            stack.setDamageValue(next);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        List<HerbProfile> herbs = herbs(stack);
        if (herbs.isEmpty()) {
            tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herbal_cup.empty")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herbal_cup.contains")
                .withStyle(ChatFormatting.GRAY));
        for (Map.Entry<HerbProfile, Integer> entry : grouped(stack).entrySet()) {
            HerbProfile profile = entry.getKey();
            int doses = entry.getValue();
            MutableComponent title = Component.literal("· ").append(profile.icon().getHoverName());
            if (doses > 1) {
                title.append(Component.literal(" ×" + doses).withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(title.withStyle(ChatFormatting.GOLD));
            // 「状态」与「属性」各一行，不写时长
            tooltip.addAll(HerbEffect.summarize(profile.effects(), doses));
        }

        int left = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip." + SkydeityHerbs.MODID + ".herbal_cup.uses",
                Component.literal(String.valueOf(left))).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 让创造栏里那杯「没药的」不显示耐久条。 */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !herbs(stack).isEmpty() && stack.isDamaged();
    }

    @Override
    public int getBarColor(ItemStack stack) {
        // 星辰紫粉（与砂锅同一族）
        return 0xC86BB8;
    }

    /** 空杯（还没装药）—— 砂锅要吃掉一只空杯才熬得出成品。 */
    public static boolean isBlankCup(ItemStack stack) {
        return !stack.isEmpty() && stack.is(skydeity.herbs.HerbsItems.HERBAL_CUP.get())
                && herbs(stack).isEmpty();
    }

    /** 快捷判断：这杯还能不能喝。 */
    public static boolean isUsable(ItemStack stack) {
        return !herbs(stack).isEmpty();
    }

    public static Optional<HerbProfile> first(ItemStack stack) {
        return herbs(stack).stream().findFirst();
    }
}
