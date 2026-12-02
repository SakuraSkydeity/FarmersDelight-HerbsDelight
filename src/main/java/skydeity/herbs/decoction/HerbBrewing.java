package skydeity.herbs.decoction;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import skydeity.herbs.HerbsItems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 药材总表 —— <b>整个熬药系统唯一需要改的地方</b>。
 *
 * <h2>怎么加一味新药</h2>
 * <pre>{@code
 * add("baizhu", HerbsItems.BAIZHU,
 *         buff(MobEffects.ABSORPTION, 30, 1),                 // 状态（原版 effect）
 *         attr(Attributes.MAX_HEALTH, 2, ADD_VALUE, 60));     // 属性（限时，到点自动收回）
 * }</pre>
 * 加完就能直接丢进砂锅：不用配方、不用注册，界面、药材物品提示、中药杯提示都会自动跟着变。
 *
 * <h2>两条线分开</h2>
 * <ul>
 *   <li><b>状态（buff）</b>：原版 {@code MobEffect}，走 {@code buff(...)}；</li>
 *   <li><b>属性</b>：玩家属性表上的修饰符（最大生命 / 护甲 / 抗击退 / 方块与生物交互距离 / 移速），
 *       走 {@code attr(...)}，由 {@link HerbAttributes} 记到期时间自己收回。</li>
 * </ul>
 * <p>两处的物品提示只写效果、<b>不写时长</b>；时长只在内部生效：<b>一剂 30 秒</b>，
 * 杯里同味几剂就乘几（{@link HerbEffect#apply} 的 {@code doses}）。</p>
 *
 * <h2>口径</h2>
 * <ul>
 *   <li>只认<b>物品</b>，不认标签；</li>
 *   <li>同一味药放两份只算一味（熬制时按 id 去重）；</li>
 *   <li>效果全部叠加：三味药就是三组条目；同属性但不同药材的修饰符各挂各的。</li>
 * </ul>
 *
 * <h2>药性来源</h2>
 * <p>每味药的效果都按中医性味归经挑的（补气 / 补血 / 温阳 / 清热 / 活血 / 利水 / 安神），
 * 幻想药材（狐星花、四叶草）沿用它们原有的食物效果；乌头附子照现实带一点毒。</p>
 */
public final class HerbBrewing {

    /** 按 id 保留，顺序 = 加进来的顺序。 */
    private static final Map<String, HerbProfile> BY_ID = new LinkedHashMap<>();

    private static final List<HerbProfile> ALL = new ArrayList<>();

    private static boolean bootstrapped;

    private HerbBrewing() {
    }

    // ------------------------------------------------------------------ 注册

    /** 建表。模组构造期调用一次即可；这里只存 {@link Supplier}，不会提前碰注册表。 */
    public static synchronized void bootstrap() {
        if (bootstrapped) {
            return;
        }
        bootstrapped = true;

        // 注：所有 buff(...) 的时长统一 30 秒 —— 一剂 30 秒，杯里几剂就乘几；
        //     属性则叠数值（见 HerbEffect.Attr），时长不叠。

        // ---------------- 补气类 ----------------
        // 人参：大补元气、复脉固脱 → 生命提升、再生、最大生命
        add("renshen", HerbsItems.RENSHEN,
                buff(MobEffects.HEALTH_BOOST, 30, 1),
                buff(MobEffects.REGENERATION, 30, 0),
                attr(Attributes.MAX_HEALTH, 4.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 黄芪：补气升阳、固表止汗 → 移速、抗击退、最大生命
        add("astragalus", HerbsItems.ASTRAGALUS,
                buff(MobEffects.MOVEMENT_SPEED, 30, 0),
                attr(Attributes.KNOCKBACK_RESISTANCE, 0.2D, AttributeModifier.Operation.ADD_VALUE, 60),
                attr(Attributes.MAX_HEALTH, 2.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 白术：健脾益气、燥湿利水 → 伤害吸收、最大生命
        add("baizhu", HerbsItems.BAIZHU,
                buff(MobEffects.ABSORPTION, 30, 0),
                attr(Attributes.MAX_HEALTH, 2.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // ---------------- 补血活血类 ----------------
        // 当归：补血活血、调经止痛 → 再生
        add("danggui", HerbsItems.DANGGUI,
                buff(MobEffects.REGENERATION, 30, 1),
                attr(Attributes.MAX_HEALTH, 2.0D, AttributeModifier.Operation.ADD_VALUE, 45));

        // 何首乌：补肝肾、益精血、乌须发 → 力量、最大生命
        add("heshouwu", HerbsItems.HESHOUWU,
                buff(MobEffects.DAMAGE_BOOST, 30, 0),
                attr(Attributes.MAX_HEALTH, 2.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 鸡血藤：活血补血、舒筋活络 → 手臂更「够得着」（方块交互距离）+ 力量
        add("jixueteng", HerbsItems.JIXUETENG,
                attr(Attributes.BLOCK_INTERACTION_RANGE, 1.5D, AttributeModifier.Operation.ADD_VALUE, 90),
                buff(MobEffects.DAMAGE_BOOST, 30, 0));

        // 麒麟竭（血竭）：活血定痛、化瘀止血 → 力量、抗性
        add("qilinjie", HerbsItems.QILINJIE,
                buff(MobEffects.DAMAGE_BOOST, 30, 0),
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 0));

        // ---------------- 温阳 / 补肾类 ----------------
        // 淫羊藿：补肾阳、强筋骨、祛风湿 → 力量、移速、生物交互距离
        add("yinyanghuo", HerbsItems.YINYANGHUO_LEAF,
                buff(MobEffects.DAMAGE_BOOST, 30, 1),
                attr(Attributes.MOVEMENT_SPEED, 0.05D,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 30),
                attr(Attributes.ENTITY_INTERACTION_RANGE, 1.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 肉苁蓉：补肾阳、益精血、润肠 → 力量、生命提升、抗击退
        add("roucongrong", HerbsItems.ROUCONGRONG,
                buff(MobEffects.DAMAGE_BOOST, 30, 0),
                buff(MobEffects.HEALTH_BOOST, 30, 0),
                attr(Attributes.KNOCKBACK_RESISTANCE, 0.1D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 菟丝子：补肾固精、养肝明目 → 生命提升、抗击退
        add("tusizi", HerbsItems.TUSIZI,
                buff(MobEffects.HEALTH_BOOST, 30, 0),
                attr(Attributes.KNOCKBACK_RESISTANCE, 0.1D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 天山雪莲：温肾壮阳、祛寒 → 防火、抗性、护甲
        add("snow_lotus", HerbsItems.SNOW_LOTUS,
                buff(MobEffects.FIRE_RESISTANCE, 30, 0),
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 0),
                attr(Attributes.ARMOR, 2.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 乌头附子：回阳救逆、散寒止痛 —— 现实有剧毒，这里带一点中毒
        add("wutou_fuzi", HerbsItems.WUTOU_FUZI,
                buff(MobEffects.DAMAGE_BOOST, 30, 1),
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 0),
                buff(MobEffects.POISON, 30, 0));

        // ---------------- 清热 / 解表类 ----------------
        // 金银花：清热解毒、疏散风热 → 抗性、再生
        add("honeysuckle", HerbsItems.HONEYSUCKLE,
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 0),
                buff(MobEffects.REGENERATION, 30, 0));

        // 紫苏：解表散寒、行气和胃 → 移速（状态 + 属性两条都给）
        add("zisu", HerbsItems.ZISU,
                buff(MobEffects.MOVEMENT_SPEED, 30, 1),
                attr(Attributes.MOVEMENT_SPEED, 0.1D,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 60));

        // ---------------- 利水 / 安神类 ----------------
        // 茯苓：利水渗湿、健脾宁心 → 幸运、伤害吸收
        add("fuling", HerbsItems.FULING,
                buff(MobEffects.LUCK, 30, 2),
                buff(MobEffects.ABSORPTION, 30, 0));

        // 灵芝：补气安神、止咳平喘 → 抗性、再生、最大生命
        add("lingzhi", HerbsItems.LINGZHI,
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 0),
                buff(MobEffects.REGENERATION, 30, 0),
                attr(Attributes.MAX_HEALTH, 2.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // ---------------- 果类 ----------------
        // 枸杞：滋补肝肾、益精明目 → 夜视、再生
        add("goji", HerbsItems.GOJI,
                buff(MobEffects.NIGHT_VISION, 30, 0),
                buff(MobEffects.REGENERATION, 30, 0));

        // 蔓越莓：利尿、清热 → 移速、再生
        add("cranberry", HerbsItems.CRANBERRY,
                buff(MobEffects.MOVEMENT_SPEED, 30, 0),
                buff(MobEffects.REGENERATION, 30, 0));

        // ---------------- 开窍 / 香药 ----------------
        // 麝香：开窍醒神、活血通经 → 移速、急迫
        add("musk", HerbsItems.MUSK,
                buff(MobEffects.MOVEMENT_SPEED, 30, 1),
                buff(MobEffects.DIG_SPEED, 30, 1));

        // 龙涎香：行气活血、开窍 → 幸运、水下呼吸
        add("ambergris", HerbsItems.AMBERGRIS,
                buff(MobEffects.LUCK, 30, 1),
                buff(MobEffects.WATER_BREATHING, 30, 0));

        // ---------------- 幻想药材（沿用原有食物效果）----------------
        // 狐星花：抗性提升 IV + 护甲
        add("fox_star", HerbsItems.FOX_STAR_FLOWER,
                buff(MobEffects.DAMAGE_RESISTANCE, 30, 3),
                attr(Attributes.ARMOR, 4.0D, AttributeModifier.Operation.ADD_VALUE, 60));

        // 幸运四叶草：幸运 V
        add("lucky_clover", HerbsItems.LUCKY_CLOVER,
                buff(MobEffects.LUCK, 30, 4));
    }

    /**
     * 登记一味药。第 57 批起，凡是有炮制形态的药材，<b>入锅的那件换成炮制品</b>（ID 不变）：
     * 切片 / 磨粉 → 晒干 → 下锅，砂锅不再收生药材。
     */
    private static void add(String id, Supplier<? extends net.minecraft.world.item.Item> item,
                            HerbEffect... effects) {
        net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> prepared =
                HerbsItems.PREPARED_ITEMS.get(id);
        HerbProfile profile = new HerbProfile(id, item,
                prepared != null ? prepared : item,
                prepared != null, HerbsItems.formOf(id), List.of(effects));
        BY_ID.put(id, profile);
        ALL.add(profile);
    }

    /** 一条原版状态。 */
    private static HerbEffect buff(Holder<MobEffect> effect, int seconds, int amplifier) {
        return new HerbEffect.Buff(() -> new MobEffectInstance(effect, seconds * 20, amplifier));
    }

    /** 一条限时属性。 */
    private static HerbEffect attr(Holder<Attribute> attribute, double amount,
                                   AttributeModifier.Operation operation, int seconds) {
        return new HerbEffect.Attr(attribute, amount, operation, seconds);
    }

    // ------------------------------------------------------------------ 查询

    public static List<HerbProfile> all() {
        bootstrap();
        return Collections.unmodifiableList(ALL);
    }

    public static Optional<HerbProfile> byId(String id) {
        bootstrap();
        return Optional.ofNullable(BY_ID.get(id));
    }

    /** 这件物品属于哪一味药（本体或炮制品都算，提示用）。 */
    public static Optional<HerbProfile> of(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        for (HerbProfile profile : all()) {
            if (profile.matches(stack)) {
                return Optional.of(profile);
            }
        }
        return Optional.empty();
    }

    /** 能不能丢进砂锅：已炮制的成品（花类没有炮制形态，本体即成品）。 */
    public static Optional<HerbProfile> brewable(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        for (HerbProfile profile : all()) {
            if (profile.matchesIngredient(stack)) {
                return Optional.of(profile);
            }
        }
        return Optional.empty();
    }

    public static boolean isHerb(net.minecraft.world.item.ItemStack stack) {
        return brewable(stack).isPresent();
    }
}
