package skydeity.herbs.effect;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import skydeity.herbs.SkydeityHerbs;

/**
 * 合欢·断肠蚀骨（{@code herbs_damage}）—— <b>正面状态</b>，管的是「你打出去的伤害」。
 *
 * <p>第 8 批它是负面状态（每秒自伤），第 10 批按用户口径整个翻过来：</p>
 * <ul>
 *   <li>持有人<b>打出的伤害按真实伤害结算</b>（护甲 / 附魔 / 抗性提升 / 无敌帧全绕开）；</li>
 *   <li>每次命中再<b>附加一次真实伤害</b>，每级 {@value #EXTRA_PER_LEVEL} 点。</li>
 * </ul>
 *
 * <p>本类只当标记（不带 tick），实际结算在 {@link HerbsEffectEvents#onIncomingDamage}。
 * 伤害类型仍是 {@code skydeityherbs:herbs_damage}
 * （{@code bypasses_armor / invulnerability / magic / enchantments} 全 true），
 * 所以死亡消息与击杀归属也挂在玩家身上。</p>
 */
public class HerbsDamageEffect extends MobEffect {

    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(SkydeityHerbs.MODID, "herbs_damage"));

    /** 每级附加的真实伤害点数。 */
    public static final float EXTRA_PER_LEVEL = 5.0F;

    public HerbsDamageEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFD24A8C);
    }
}
