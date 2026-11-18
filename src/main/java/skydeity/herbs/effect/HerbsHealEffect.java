package skydeity.herbs.effect;

import it.unimi.dsi.fastutil.ints.Int2DoubleFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import skydeity.herbs.SkydeityHerbs;

/**
 * 合欢·欣悦柔心（{@code herbs_heal}）：一条增益，三项属性一起抬，<b>每级翻倍</b>。
 *
 * <table border="1">
 *   <caption>等级与加成（{@code ADD_MULTIPLIED_TOTAL}，即「在总值上再加百分之多少」）</caption>
 *   <tr><th>等级</th><th>护甲韧性</th><th>护甲</th><th>最大生命</th></tr>
 *   <tr><td>I</td><td>+150%</td><td>+100%</td><td>+100%</td></tr>
 *   <tr><td>II</td><td>+300%</td><td>+200%</td><td>+200%</td></tr>
 *   <tr><td>III</td><td>+600%</td><td>+400%</td><td>+400%</td></tr>
 * </table>
 *
 * <p>第 10 批把「固定 3.0 / 2.0 / 2.0」改成按等级取值：{@code 1.5 × 2^amp}、{@code 1.0 × 2^amp}，
 * 用的是 {@code addAttributeModifier} 那个吃 {@link Int2DoubleFunction} 的重载，
 * 所以同一条状态在不同等级会有不同数值，不用为每级各建一条状态。</p>
 */
public class HerbsHealEffect extends MobEffect {

    public HerbsHealEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFE07CC4);

        this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, id("toughness"),
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, doubling(1.5D));
        this.addAttributeModifier(Attributes.ARMOR, id("armor"),
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, doubling(1.0D));
        this.addAttributeModifier(Attributes.MAX_HEALTH, id("max_health"),
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, doubling(1.0D));
    }

    /** 1 级 = base，之后每级 ×2。 */
    private static Int2DoubleFunction doubling(double base) {
        return amp -> base * Math.pow(2.0D, amp);
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(SkydeityHerbs.MODID, "effect.heal." + name);
    }
}
