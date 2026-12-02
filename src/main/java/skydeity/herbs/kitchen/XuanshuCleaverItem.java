package skydeity.herbs.kitchen;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import vectorwing.farmersdelight.common.item.KnifeItem;

/**
 * 玄枢菜刀：外形照农夫乐事的小刀来，数值是<b>下界合金的 5 倍</b>。
 *
 * <p>直接继承 {@link KnifeItem}，所以「当小刀用」的一切行为都白拿：
 * 砧板切菜（{@code farmersdelight:tools/knives} 标签见 data）、
 * 割草 / 割蛋糕、{@code knife_dig} / {@code knife_harvest} 两个 ItemAbility、
 * 以及「打怪只掉 1 点耐久」的那套规则。</p>
 *
 * <h2>数值口径（5 × 下界合金）</h2>
 * <ul>
 *   <li>攻击伤害：面板 <b>40</b>（下界合金剑 8 的 5 倍）—— 基础 19 + 材质加成 20 + 玩家自带 1；</li>
 *   <li>耐久：<b>10155</b>（2031 × 5）；</li>
 *   <li>挖掘速度 / 附魔能力 / 挖掘等级：与下界合金一致（9.0 / 15 / 4）；</li>
 *   <li>攻击间隔 <b>0.25 秒</b>（4 次/秒，是农夫乐事小刀的一半间隔）。</li>
 * </ul>
 */
public class XuanshuCleaverItem extends KnifeItem {

    /** 5 倍下界合金的材质：只改耐久与攻击加成，其余照抄下界合金。 */
    public static final Tier NETHERITE_X5 = new Tier() {
        @Override
        public int getUses() {
            return Tiers.NETHERITE.getUses() * 5;
        }

        @Override
        public float getSpeed() {
            return Tiers.NETHERITE.getSpeed();
        }

        @Override
        public float getAttackDamageBonus() {
            return Tiers.NETHERITE.getAttackDamageBonus() * 5.0F;
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return Tiers.NETHERITE.getIncorrectBlocksForDrops();
        }

        @Override
        public int getEnchantmentValue() {
            return Tiers.NETHERITE.getEnchantmentValue();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Tiers.NETHERITE.getRepairIngredient();
        }
    };

    /**
     * 基础攻击力：19 + 材质加成 20 = 39（再叠玩家自带的 1 点，面板正好 <b>40</b>）。
     *
     * <p>下界合金剑的面板是 8（1 基础 + 3 剑 + 4 材质），5 倍就是 40。</p>
     */
    private static final float BASE_ATTACK_DAMAGE = 19.0F;

    /**
     * 挥砍速度：<b>攻击间隔 0.25 秒</b>（默认刀剑的一半）。
     *
     * <p>原版攻速基数 4.0，这里加 0 就是 4.0 次/秒 → 每次间隔 4.0⁻¹ = 0.25 s。
     * 农夫乐事小刀是 -2.0（2 次/秒、间隔 0.5 s），正好砍一半间隔。</p>
     */
    private static final float ATTACK_SPEED = 0.0F;

    public XuanshuCleaverItem(Item.Properties properties) {
        super(NETHERITE_X5, properties
                .durability(NETHERITE_X5.getUses())
                .attributes(DiggerItem.createAttributes(NETHERITE_X5, BASE_ATTACK_DAMAGE, ATTACK_SPEED)));
    }
}
