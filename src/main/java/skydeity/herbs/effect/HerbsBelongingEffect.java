package skydeity.herbs.effect;

import it.unimi.dsi.fastutil.ints.Int2DoubleFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import skydeity.herbs.SkydeityHerbs;

/**
 * 合欢·羁绊归心（{@code herbs_belonging}）—— 单纯抬最大生命，没有 tick、没有事件。
 *
 * <table border="1">
 *   <caption>等级与加成（{@code ADD_VALUE}，直接加生命点数，2 点 = 1 颗心）</caption>
 *   <tr><th>等级</th><th>最大生命</th></tr>
 *   <tr><td>I</td><td>+2（1 颗心）</td></tr>
 *   <tr><td>II</td><td>+4（2 颗心）</td></tr>
 *   <tr><td>III</td><td>+6（3 颗心）</td></tr>
 * </table>
 *
 * <p>数值暂定「每级 +2」：走 {@code addAttributeModifier} 那个吃 {@link Int2DoubleFunction}
 * 的重载，一条状态就能覆盖所有等级，不用为每级各建一条。</p>
 *
 * <p>和 {@code herbs_heal} 的区别：那边是 {@code ADD_MULTIPLIED_TOTAL}（按百分比翻倍总生命，
 * 还会顺带抬护甲），这边是实打实的固定点数，不吃其他加成、也不放大其他加成。</p>
 */
public class HerbsBelongingEffect extends MobEffect {

    /** 每级增加的最大生命点数（2 点 = 1 颗心）。 */
    public static final double HEALTH_PER_LEVEL = 2.0D;

    public HerbsBelongingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFB98CF0);

        this.addAttributeModifier(Attributes.MAX_HEALTH, id("max_health"),
                AttributeModifier.Operation.ADD_VALUE, perLevel(HEALTH_PER_LEVEL));
    }

    /** 1 级 = base，之后每级线性叠加。 */
    private static Int2DoubleFunction perLevel(double base) {
        return amp -> base * (amp + 1);
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(SkydeityHerbs.MODID, "effect.belonging." + name);
    }
}
