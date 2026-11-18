package skydeity.herbs.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 合欢·归魂返生（{@code herbs_spawn}）—— 死亡那一刻把人送回重生点。
 *
 * <p>本类只是标记：真正的判定在 {@link HerbsEffectEvents#onDeath}。
 * 只有 1 级有意义（等级 >1 也按 1 级处理），所以不带任何属性修饰、也没有 tick。</p>
 *
 * <p>为什么不做成 tick 检测：死亡是<b>事件</b>而不是状态，用 tick 轮询血量会漏掉
 * 「一击秒杀 / 虚空 / /kill」这些直接进死亡流程的情况；挂在 {@code LivingDeathEvent} 上
 * 才是用户说的「检测到死亡这个节点」，极限模式同样拦得住。</p>
 */
public class HerbsSpawnEffect extends MobEffect {

    public HerbsSpawnEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFB07CF0);
    }
}
