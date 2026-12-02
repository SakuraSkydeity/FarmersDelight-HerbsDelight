package skydeity.herbs.effect;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.SkydeityHerbs;

/**
 * 玄枢农草乐事的四个自定义状态（第 8 批建两个，第 10 批加一个，第 45 批再加一个）。
 *
 * <ul>
 *   <li>{@code herbs_heal} —— 合欢·欣悦柔心：护甲韧性 / 护甲 / 最大生命按等级翻倍；</li>
 *   <li>{@code herbs_damage} —— 合欢·断肠蚀骨：<b>正面</b>状态，自己打出的伤害按真伤结算，
 *       并附加一次真实伤害（每级 5 点）；</li>
 *   <li>{@code herbs_spawn} —— 合欢·归魂返生：死亡判定时把人送回重生点（最高 1 级）；</li>
 *   <li>{@code herbs_belonging} —— 合欢·羁绊归心：每级最大生命 +2 点（第 45 批新增）。</li>
 * </ul>
 */
public final class HerbsEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, SkydeityHerbs.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> HEAL = EFFECTS.register("herbs_heal", HerbsHealEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> DAMAGE = EFFECTS.register("herbs_damage", HerbsDamageEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> SPAWN = EFFECTS.register("herbs_spawn", HerbsSpawnEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> BELONGING =
            EFFECTS.register("herbs_belonging", HerbsBelongingEffect::new);

    private HerbsEffects() {
    }
}
