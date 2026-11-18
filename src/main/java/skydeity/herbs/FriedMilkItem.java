package skydeity.herbs;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import skydeity.herbs.effect.HerbsEffectEvents;

/**
 * 炸牛奶（{@code fried_milk}）—— 吃完清状态的小食。
 *
 * <p>走<b>普通食物</b>那条路：右键开始进食（1.2 秒、有咀嚼音与进食动画、饱食度满了也能吃），
 * 吃完才结算效果 —— <b>清空全部状态</b>（连归魂返生也清，它是唯一能抹掉那条状态的东西），
 * 然后给 <b>速度 V 10 秒</b>。</p>
 *
 * <p>营养值故意给得很低（2 点），它主要是道具而不是口粮。</p>
 */
public class FriedMilkItem extends Item {

    public FriedMilkItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 24;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            HerbsEffectEvents.clearAllEffects(player);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 10 * 20, 4));
        }
        // 父类会按 FoodProperties 结算营养并扣掉 1 个（创造模式不扣）
        return super.finishUsingItem(stack, level, entity);
    }
}
