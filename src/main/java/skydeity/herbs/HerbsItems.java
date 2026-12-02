package skydeity.herbs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import skydeity.herbs.effect.HerbsEffects;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 玄枢农草乐事的物品：十五种作物的<b>种子</b>与<b>果实</b>、十九件<b>炮制品</b>（片 / 粉），
 * 十四件<b>二级食物</b>（4 派 / 5 卷饼 / 7 曲奇）+ <b>炸牛奶</b>，
 * 两件<b>厨房设备</b>（厨锅 / 炉灶）、<b>高树丛</b>、<b>玄枢骨粉</b>（不消耗的骨粉），
 * 以及龙涎香 / 麝香两件采集品。
 *
 * <h2>数值口径</h2>
 * <ul>
 *   <li>一级食物 = 果实本身：<b>6 饥饿 / 8 饱和</b>（原版 {@code saturation = 6 × 2/3 × 2}）；</li>
 *   <li>二级食物 = 派 / 卷饼：<b>12 饥饿 / 16 饱和</b>；</li>
 *   <li>曲奇单独一档：<b>12 饥饿 / 12 饱和</b>；</li>
 *   <li>第 5 批起两件果实带药水效果：狐星花＝抗性提升 IV 60 秒、幸运四叶草＝幸运 V 600 秒，
 *       提示里按原版药水样式列出（{@link EffectFoodItem}）。</li>
 *   <li>全部蓝色品质（{@link Rarity#RARE}），种子不吃（右键是种植，所以没有饥饿条）。</li>
 * </ul>
 *
 * <p>倍率直接写在工厂方法里而不抽常量：静态字段按源码顺序初始化，物品注册发生在类初始化中段，
 * 后面声明的常量此刻还是 0。</p>
 */
public final class HerbsItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SkydeityHerbs.MODID);

    // ---- 常量要先声明：字段初始化器（lambda 里也算）不能前向引用后面的静态常量 ----

    /** 四处落脚基质的语言键，供种子的「可种植：xxx」lore 用。 */
    private static final String SOIL_FARMLAND = "soil." + SkydeityHerbs.MODID + ".farmland";
    private static final String SOIL_PODZOL = "soil." + SkydeityHerbs.MODID + ".podzol";
    private static final String SOIL_LOGS = "soil." + SkydeityHerbs.MODID + ".logs";
    private static final String SOIL_SAND = "soil." + SkydeityHerbs.MODID + ".sand";
    private static final String SOIL_SNOW = "soil." + SkydeityHerbs.MODID + ".snow";
    private static final String SOIL_FARMLAND_LEAVES = "soil." + SkydeityHerbs.MODID + ".farmland_leaves";

    /**
     * 状态实例一律用 supplier 现造：自定义状态在「物品注册」那一刻可能还没绑进注册表，
     * 直接 new 出来会炸；吃 / 看提示时再取就安全。
     */
    private static final Supplier<MobEffectInstance> DAMAGE_RESISTANCE_4 =
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30 * 20, 3);
    private static final Supplier<MobEffectInstance> LUCK_5 =
            () -> new MobEffectInstance(MobEffects.LUCK, 60 * 20, 4);

    /** 卷饼附带的「合欢·欣悦柔心」：30 / 60 / 90 秒。 */
    private static final Supplier<MobEffectInstance> HEAL_30 =
            () -> new MobEffectInstance(HerbsEffects.HEAL, 30 * 20, 0);
    private static final Supplier<MobEffectInstance> HEAL_60 =
            () -> new MobEffectInstance(HerbsEffects.HEAL, 60 * 20, 0);
    private static final Supplier<MobEffectInstance> HEAL_90 =
            () -> new MobEffectInstance(HerbsEffects.HEAL, 90 * 20, 0);
    /** 肉苁蓉 / 灵芝卷饼：II 级 60 秒（第 11 批）。 */
    private static final Supplier<MobEffectInstance> HEAL_2_60 =
            () -> new MobEffectInstance(HerbsEffects.HEAL, 60 * 20, 1);

    /** 狐星花派：归魂返生 3600 秒（第 11 批）。 */
    private static final Supplier<MobEffectInstance> SPAWN_3600 =
            () -> new MobEffectInstance(HerbsEffects.SPAWN, 3600 * 20, 0);
    /** 何首乌曲奇：断肠蚀骨 I 级 <b>60 秒</b>（第 19 批从 120 秒改短）。 */
    private static final Supplier<MobEffectInstance> DAMAGE_60 =
            () -> new MobEffectInstance(HerbsEffects.DAMAGE, 60 * 20, 0);

    // ---- 派附带的药性（第 31 批）：照着对应药材在 HerbBrewing 里的那套给 ----
    /** 人参灵芝派：生命提升 II 60 秒。 */
    private static final Supplier<MobEffectInstance> HEALTH_BOOST_2_60 =
            () -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 60 * 20, 1);
    /** 抗性提升 I 60 秒（人参灵芝 / 天山雪莲派共用）。 */
    private static final Supplier<MobEffectInstance> RESIST_1_60 =
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60 * 20, 0);
    /** 再生 I 15 秒。 */
    private static final Supplier<MobEffectInstance> REGEN_1_15 =
            () -> new MobEffectInstance(MobEffects.REGENERATION, 15 * 20, 0);
    /** 再生 II 10 秒（当归）。 */
    private static final Supplier<MobEffectInstance> REGEN_2_10 =
            () -> new MobEffectInstance(MobEffects.REGENERATION, 10 * 20, 1);
    /** 力量 II 30 秒（淫羊藿）。 */
    private static final Supplier<MobEffectInstance> STRENGTH_2_30 =
            () -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30 * 20, 1);
    /** 力量 I 60 秒（何首乌）。 */
    private static final Supplier<MobEffectInstance> STRENGTH_1_60 =
            () -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60 * 20, 0);
    /** 速度 I 60 秒（淫羊藿）。 */
    private static final Supplier<MobEffectInstance> SPEED_1_60 =
            () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 0);
    /** 速度 II 60 秒（紫苏）。 */
    private static final Supplier<MobEffectInstance> SPEED_2_60 =
            () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 1);
    /** 防火 90 秒（天山雪莲）。 */
    private static final Supplier<MobEffectInstance> FIRE_RESIST_90 =
            () -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 90 * 20, 0);

    // ------------------------------------------------------------------ 一、狐星花
    /** 狐星花种子：右键耕地种下 {@link HerbsBlocks#FOX_STAR_CROP}。 */
    public static final DeferredItem<Item> FOX_STAR_SEEDS = ITEMS.register("fox_star_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.FOX_STAR_CROP.get(), seedProps()));

    /** 狐星花：粉白星环 + 中心狐面，一级食物；吃下给<b>抗性提升 IV 60 秒</b>。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER = ITEMS.register("fox_star_flower",
            () -> new EffectFoodItem(firstTierFood(DAMAGE_RESISTANCE_4), DAMAGE_RESISTANCE_4));

    // ------------------------------------------------------------------ 二、幸运四叶草
    /** 幸运四叶草种子：种下后长成整朵四叶草。 */
    public static final DeferredItem<Item> LUCKY_CLOVER_SEEDS = ITEMS.register("lucky_clover_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.LUCKY_CLOVER_CROP.get(), seedProps()));

    /** 幸运四叶草：亮绿四叶 + 粉白花心，一级食物；吃下给<b>幸运 V 600 秒</b>。 */
    public static final DeferredItem<Item> LUCKY_CLOVER = ITEMS.register("lucky_clover",
            () -> new EffectFoodItem(firstTierFood(LUCK_5), LUCK_5));

    // ------------------------------------------------------------------ 三、人参（灰化土 / 菌丝体）
    /** 人参种子：右键灰化土或菌丝体种下。 */
    public static final DeferredItem<Item> RENSHEN_SEEDS = ITEMS.register("renshen_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.RENSHEN_CROP.get(), seedProps(SOIL_PODZOL)));

    /** 人参：一级食物。 */
    public static final DeferredItem<Item> RENSHEN =
            ITEMS.registerSimpleItem("renshen", firstTierFood());

    // ------------------------------------------------------------------ 四、灵芝（原木）
    /** 灵芝种子：右键<b>任意原木</b>种下。 */
    public static final DeferredItem<Item> LINGZHI_SEEDS = ITEMS.register("lingzhi_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.LINGZHI_CROP.get(), seedProps(SOIL_LOGS)));

    /** 灵芝：两枚扇形菌盖、金黄菌缘、红棕同心环，一级食物。 */
    public static final DeferredItem<Item> LINGZHI =
            ITEMS.registerSimpleItem("lingzhi", firstTierFood());

    // ------------------------------------------------------------------ 五、当归
    /** 当归种子：右键耕地种下。 */
    public static final DeferredItem<Item> DANGGUI_SEEDS = ITEMS.register("danggui_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.DANGGUI_CROP.get(), seedProps()));

    /** 当归：一级食物。 */
    public static final DeferredItem<Item> DANGGUI =
            ITEMS.registerSimpleItem("danggui", firstTierFood());

    // ------------------------------------------------------------------ 六、淫羊藿
    /** 淫羊藿种子：种下后长满变成独立成株。 */
    public static final DeferredItem<Item> YINYANGHUO_SEEDS = ITEMS.register("yinyanghuo_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.YINYANGHUO_CROP.get(), seedProps()));

    /** 淫羊藿叶：两片心形叶，一级食物。 */
    public static final DeferredItem<Item> YINYANGHUO_LEAF =
            ITEMS.registerSimpleItem("yinyanghuo_leaf", firstTierFood());

    // ------------------------------------------------------------------ 七、金银花
    /** 金银花种子：右键耕地种下。 */
    public static final DeferredItem<Item> HONEYSUCKLE_SEEDS = ITEMS.register("honeysuckle_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.HONEYSUCKLE_CROP.get(), seedProps()));

    /** 金银花：金白双花，一级食物。 */
    public static final DeferredItem<Item> HONEYSUCKLE =
            ITEMS.registerSimpleItem("honeysuckle", firstTierFood());

    // ------------------------------------------------------------------ 八、黄芪
    /** 黄芪种子：右键耕地种下。 */
    public static final DeferredItem<Item> ASTRAGALUS_SEEDS = ITEMS.register("astragalus_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.ASTRAGALUS_CROP.get(), seedProps()));

    /** 黄芪：橙褐荚果，一级食物。 */
    public static final DeferredItem<Item> ASTRAGALUS =
            ITEMS.registerSimpleItem("astragalus", firstTierFood());

    // ------------------------------------------------------------------ 九、何首乌
    /** 何首乌种子：右键耕地种下。 */
    public static final DeferredItem<Item> HESHOUWU_SEEDS = ITEMS.register("heshouwu_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.HESHOUWU_CROP.get(), seedProps()));

    /** 何首乌：块根，一级食物。 */
    public static final DeferredItem<Item> HESHOUWU =
            ITEMS.registerSimpleItem("heshouwu", firstTierFood());

    // ------------------------------------------------------------------ 十、肉苁蓉（沙子）
    /** 肉苁蓉种子：右键<b>沙子</b>种下（耕地不行）。 */
    public static final DeferredItem<Item> ROUCONGRONG_SEEDS = ITEMS.register("roucongrong_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.ROUCONGRONG_CROP.get(), seedProps(SOIL_SAND)));

    /** 肉苁蓉：两根带鳞片的肉质茎，一级食物。 */
    public static final DeferredItem<Item> ROUCONGRONG =
            ITEMS.registerSimpleItem("roucongrong", firstTierFood());

    /** 菟丝子种子：右键耕地种下，但<b>旁边要有树叶</b>才会长（长熟后爬到树叶那一侧）。 */
    public static final DeferredItem<Item> TUSIZI_SEEDS = ITEMS.register("tusizi_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.TUSIZI_CROP.get(), seedProps(SOIL_FARMLAND_LEAVES)));

    /** 菟丝子：金黄色小果串，一级食物。 */
    public static final DeferredItem<Item> TUSIZI =
            ITEMS.registerSimpleItem("tusizi", firstTierFood());

    // ------------------------------------------------------------------ 十一、天山雪莲（雪块）
    /** 天山雪莲种子：右键<b>雪块</b>种下（耕地不行）。 */
    public static final DeferredItem<Item> SNOW_LOTUS_SEEDS = ITEMS.register("snow_lotus_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.SNOW_LOTUS_CROP.get(), seedProps(SOIL_SNOW)));

    /** 天山雪莲：紫红花头 + 银白绒毛叶，一级食物。 */
    public static final DeferredItem<Item> SNOW_LOTUS =
            ITEMS.registerSimpleItem("snow_lotus", firstTierFood());

    /** 炸牛奶：吃完清空所有状态（连归魂返生也清），随后速度 V 10 秒；有 1.2 秒进食时间。 */
    public static final DeferredItem<Item> FRIED_MILK = ITEMS.register("fried_milk",
            () -> new FriedMilkItem(new Item.Properties().rarity(Rarity.RARE)
                    .food(new FoodProperties.Builder()
                            .nutrition(2).saturationModifier(0.3F)
                            .alwaysEdible()
                            .build())));

    // ------------------------------------------------------------------ 十一之二、枸杞（沙子，两格高小树）
    /** 枸杞种子：右键<b>沙子</b>种下，长成一格占地、两格高的枸杞树。 */
    public static final DeferredItem<Item> GOJI_SEEDS = ITEMS.register("goji_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.GOJI_TREE.get(), seedProps(SOIL_SAND)));

    /** 枸杞：一串红果 + 三片叶，一级食物。 */
    public static final DeferredItem<Item> GOJI =
            ITEMS.registerSimpleItem("goji", firstTierFood());

    // ------------------------------------------------------------------ 十一之二·二、蔓越莓（复用枸杞树的生长方块）
    /** 蔓越莓种子：右键<b>沙子</b>种下，生长方块直接复用枸杞树那一套。 */
    public static final DeferredItem<Item> CRANBERRY_SEEDS = ITEMS.register("cranberry_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.CRANBERRY_CROP.get(), seedProps(SOIL_SAND)));

    /** 蔓越莓：三颗深红浆果 + 一小簇叶，一级食物。 */
    public static final DeferredItem<Item> CRANBERRY =
            ITEMS.registerSimpleItem("cranberry", firstTierFood());

    // ------------------------------------------------------------------ 十一之三、麒麟竭（原木）
    /** 麒麟竭种子：右键<b>原木</b>种下（藤本攀树）。 */
    public static final DeferredItem<Item> QILINJIE_SEEDS = ITEMS.register("qilinjie_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.QILINJIE_CROP.get(), seedProps(SOIL_LOGS)));

    /** 麒麟竭：暗红树脂花 + 锯齿叶，一级食物。 */
    public static final DeferredItem<Item> QILINJIE =
            ITEMS.registerSimpleItem("qilinjie", firstTierFood());

    // ------------------------------------------------------------------ 十一之四、无作物的采集品
    /** 龙涎香：灰白蜡块，一级食物（海里来的，不种地）。 */
    public static final DeferredItem<Item> AMBERGRIS =
            ITEMS.registerSimpleItem("ambergris", firstTierFood());

    /** 麝香：棕褐纤维团，一级食物（不种地）。 */
    public static final DeferredItem<Item> MUSK =
            ITEMS.registerSimpleItem("musk", firstTierFood());

    /** 高树丛（方块物品）：打掉随机掉种子。 */
    public static final DeferredItem<BlockItem> TALL_THICKET =
            ITEMS.registerSimpleBlockItem(HerbsBlocks.TALL_THICKET);

    // ------------------------------------------------------------------ 十一之五、第 23 批：白术 / 紫苏 / 鸡血藤 / 乌头附子 / 茯苓
    /** 白术种子：右键耕地种下，收获块根。 */
    public static final DeferredItem<Item> BAIZHU_SEEDS = ITEMS.register("baizhu_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.BAIZHU_CROP.get(), seedProps()));
    /** 白术：块根，一级食物。 */
    public static final DeferredItem<Item> BAIZHU =
            ITEMS.registerSimpleItem("baizhu", firstTierFood());

    /** 紫苏种子：右键耕地种下，长成一格高的紫苏灌木。 */
    public static final DeferredItem<Item> ZISU_SEEDS = ITEMS.register("zisu_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.ZISU_BUSH.get(), seedProps()));
    /** 紫苏：紫叶 + 苏子，一级食物。 */
    public static final DeferredItem<Item> ZISU =
            ITEMS.registerSimpleItem("zisu", firstTierFood());

    /** 鸡血藤种子：右键<b>原木</b>种下（木质藤本攀树）。 */
    public static final DeferredItem<Item> JIXUETENG_SEEDS = ITEMS.register("jixueteng_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.JIXUETENG_CROP.get(), seedProps(SOIL_LOGS)));
    /** 鸡血藤：红色藤茎，一级食物（药材）。 */
    public static final DeferredItem<Item> JIXUETENG =
            ITEMS.registerSimpleItem("jixueteng", firstTierFood());

    /** 乌头附子种子：右键耕地种下（用乌头块根栽）。 */
    public static final DeferredItem<Item> WUTOU_FUZI_SEEDS = ITEMS.register("wutou_fuzi_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.WUTOU_FUZI_CROP.get(), seedProps()));
    /** 乌头附子：乌头块根，一级食物（现实有毒，模组里先当普通药材）。 */
    public static final DeferredItem<Item> WUTOU_FUZI =
            ITEMS.registerSimpleItem("wutou_fuzi", firstTierFood());

    /** 茯苓菌种：右键<b>原木</b>种下（腐生在木头上结苓）。 */
    public static final DeferredItem<Item> FULING_SEEDS = ITEMS.register("fuling_seeds",
            () -> new ItemNameBlockItem(HerbsBlocks.FULING_CROP.get(), seedProps(SOIL_LOGS)));
    /** 茯苓：灰白苓块，一级食物。 */
    public static final DeferredItem<Item> FULING =
            ITEMS.registerSimpleItem("fuling", firstTierFood());

    // ------------------------------------------------------------------ 十二、二级食物：派
    /** 狐星花派切片：12 / 16；吃下给 1 小时「合欢·归魂返生」。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER_PIE_SLICE = ITEMS.register("fox_star_flower_pie_slice",
            () -> new EffectFoodItem(pieWithEffect(SPAWN_3600), SPAWN_3600));

    /** 人参灵芝派切片：12 / 16；吃下给 生命提升 II + 抗性提升 I + 再生 I（补气安神）。 */
    public static final DeferredItem<Item> RENSHEN_LINGZHI_PIE_SLICE = ITEMS.register("renshen_lingzhi_pie_slice",
            () -> new EffectFoodItem(pieWithEffects(HEALTH_BOOST_2_60, RESIST_1_60, REGEN_1_15),
                    HEALTH_BOOST_2_60, RESIST_1_60, REGEN_1_15));

    /** 淫羊藿派切片：12 / 16；吃下给 力量 II + 速度 I（补肾阳、强筋骨）。 */
    public static final DeferredItem<Item> YINYANGHUO_PIE_SLICE = ITEMS.register("yinyanghuo_pie_slice",
            () -> new EffectFoodItem(pieWithEffects(STRENGTH_2_30, SPEED_1_60),
                    STRENGTH_2_30, SPEED_1_60));

    /** 当归甜浆果派切片：12 / 16；吃下给 再生 II（补血活血）。 */
    public static final DeferredItem<Item> DANGGUI_SWEET_BERRY_PIE_SLICE =
            ITEMS.register("danggui_sweet_berry_pie_slice",
                    () -> new EffectFoodItem(pieWithEffects(REGEN_2_10), REGEN_2_10));

    // ---- 第 25 批：参考图里还多出三张派，各配一味没派的做法 ----

    /** 何首乌派切片：12 / 16（深褐块根 + 一片叶）；吃下给 力量 I（补肝肾、益精血）。 */
    public static final DeferredItem<Item> HESHOUWU_PIE_SLICE =
            ITEMS.register("heshouwu_pie_slice",
                    () -> new EffectFoodItem(pieWithEffects(STRENGTH_1_60), STRENGTH_1_60));

    /** 紫苏派切片：12 / 16（深绿叶 + 紫色苏子）；吃下给 速度 II（解表散寒）。 */
    public static final DeferredItem<Item> ZISU_PIE_SLICE =
            ITEMS.register("zisu_pie_slice",
                    () -> new EffectFoodItem(pieWithEffects(SPEED_2_60), SPEED_2_60));

    /** 天山雪莲派切片：12 / 16（紫红果馅 + 雪白奶油 + 一片叶）；吃下给 防火 + 抗性提升 I（温肾祛寒）。 */
    public static final DeferredItem<Item> SNOW_LOTUS_PIE_SLICE =
            ITEMS.register("snow_lotus_pie_slice",
                    () -> new EffectFoodItem(pieWithEffects(FIRE_RESIST_90, RESIST_1_60),
                            FIRE_RESIST_90, RESIST_1_60));

    // ------------------------------------------------------------------ 十三、二级食物：卷饼
    /** 人参蔬菜卷饼：12 / 16；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> RENSHEN_VEGGIE_WRAP = ITEMS.register("renshen_veggie_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 狐星花卷饼：12 / 16。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER_WRAP =
            ITEMS.registerSimpleItem("fox_star_flower_wrap", wrap());

    /** 何首乌黄芪卷饼：12 / 16（馅是两种药材本色的褐 + 黄）；吃下给 60 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> HESHOUWU_ASTRAGALUS_WRAP = ITEMS.register("heshouwu_astragalus_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_60), HEAL_60));

    /** 肉苁蓉卷饼：12 / 16（馅是肉苁蓉片）；吃下给 <b>II 级 60 秒</b>「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> ROUCONGRONG_WRAP = ITEMS.register("roucongrong_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_2_60), HEAL_2_60));

    /** 灵芝卷饼：12 / 16（馅是红棕菌片 + 金黄菌缘）；吃下给 <b>II 级 60 秒</b>「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> LINGZHI_WRAP = ITEMS.register("lingzhi_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_2_60), HEAL_2_60));

    // ---- 第 40 批：参考图里多出七张卷饼，按药材各配一张 ----

    /** 金银花卷饼：12 / 16（奶白卷 + 金银小花）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> HONEYSUCKLE_WRAP = ITEMS.register("honeysuckle_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 枸杞卷饼：12 / 16（绿卷 + 红果）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> GOJI_WRAP = ITEMS.register("goji_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 紫苏卷饼：12 / 16（紫卷 + 紫苏子）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> ZISU_WRAP = ITEMS.register("zisu_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 白术卷饼：12 / 16（奶白卷 + 白术块）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> BAIZHU_WRAP = ITEMS.register("baizhu_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 天山雪莲卷饼：12 / 16（淡紫卷 + 雪莲瓣）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> SNOW_LOTUS_WRAP = ITEMS.register("snow_lotus_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 人参枸杞卷饼：12 / 16（奶白卷 + 参片 + 红果）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> GINSENG_GOJI_WRAP = ITEMS.register("ginseng_goji_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    /** 淫羊藿卷饼：12 / 16（绿卷 + 三出复叶）；吃下给 30 秒「合欢·欣悦柔心」。 */
    public static final DeferredItem<Item> YINYANGHUO_WRAP = ITEMS.register("yinyanghuo_wrap",
            () -> new EffectFoodItem(wrapWithEffect(HEAL_30), HEAL_30));

    // ------------------------------------------------------------------ 十四、二级食物：曲奇
    /** 狐星花曲奇：单独一档 <b>12 / 12</b>。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER_COOKIE =
            ITEMS.registerSimpleItem("fox_star_flower_cookie", cookie());

    /** 何首乌曲奇：12 / 12（深褐饼皮 + 块根粒 + 一小片叶）；吃下给 1 分钟「合欢·断肠蚀骨」。 */
    public static final DeferredItem<Item> HESHOUWU_COOKIE = ITEMS.register("heshouwu_cookie",
            () -> new EffectFoodItem(cookieWithEffect(DAMAGE_60), DAMAGE_60));

    /** 菟丝子曲奇：12 / 12（金黄饼皮 + 琥珀小籽 + 缠卷的藤）。 */
    public static final DeferredItem<Item> TUSIZI_COOKIE =
            ITEMS.registerSimpleItem("tusizi_cookie", cookie());

    /** 枸杞曲奇：12 / 12（红果粒 + 顶上一点草药绿）。 */
    public static final DeferredItem<Item> GOJI_COOKIE =
            ITEMS.registerSimpleItem("goji_cookie", cookie());

    /** 麒麟竭曲奇：12 / 12（暗红树脂粒 + 深红花萼）。 */
    public static final DeferredItem<Item> QILINJIE_COOKIE =
            ITEMS.registerSimpleItem("qilinjie_cookie", cookie());

    /** 龙涎香曲奇：12 / 12（奶白金屑 + 暖金蜡块）。 */
    public static final DeferredItem<Item> AMBERGRIS_COOKIE =
            ITEMS.registerSimpleItem("ambergris_cookie", cookie());

    /** 天山雪莲曲奇：12 / 12（奶白饼皮 + 紫粉花 + 金心）。 */
    public static final DeferredItem<Item> SNOW_LOTUS_COOKIE =
            ITEMS.registerSimpleItem("snow_lotus_cookie", cookie());

    // ---- 第 38 批：参考图里还多出五张曲奇，各配一味还没曲奇的药材 ----

    /** 人参曲奇：12 / 12（金黄饼皮 + 金黄参花 + 一片叶）。 */
    public static final DeferredItem<Item> RENSHEN_COOKIE =
            ITEMS.registerSimpleItem("renshen_cookie", cookie());

    /** 淫羊藿曲奇：12 / 12（浅绿饼皮 + 三出复叶 + 白花）。 */
    public static final DeferredItem<Item> YINYANGHUO_COOKIE =
            ITEMS.registerSimpleItem("yinyanghuo_cookie", cookie());

    /** 紫苏曲奇：12 / 12（抹茶绿饼皮 + 紫苏碎叶）。 */
    public static final DeferredItem<Item> ZISU_COOKIE =
            ITEMS.registerSimpleItem("zisu_cookie", cookie());

    /** 金银花曲奇：12 / 12（浅绿饼皮 + 金银双色小花）。 */
    public static final DeferredItem<Item> HONEYSUCKLE_COOKIE =
            ITEMS.registerSimpleItem("honeysuckle_cookie", cookie());

    /** 蔓越莓曲奇：12 / 12（奶白饼皮 + 紫红浆果 + 绿叶）。 */
    public static final DeferredItem<Item> CRANBERRY_COOKIE =
            ITEMS.registerSimpleItem("cranberry_cookie", cookie());

    // ------------------------------------------------------------------ 十五、厨房设备（第 3 批）
    /** 玄枢厨锅（方块物品）：放下就是那口煮东西的锅；提示里写明加热与双倍产出。 */
    public static final DeferredItem<BlockItem> XUANSHU_COOKING_POT = ITEMS.register("xuanshu_cooking_pot",
            () -> new BlockItem(HerbsBlocks.XUANSHU_COOKING_POT.get(), potProps()));

    /** 玄枢炉灶（方块物品）：放下点火就能当热源、也能直接烤食物。 */
    public static final DeferredItem<BlockItem> XUANSHU_STOVE =
            ITEMS.registerSimpleBlockItem(HerbsBlocks.XUANSHU_STOVE);

    // ------------------------------------------------------------------ 十五之二、第 25 批：药砂锅与中药杯

    /** 玄枢药砂锅（方块物品）：6 格药材 + 1 只空杯 + 水，点着的玄枢炉灶加热。 */
    public static final DeferredItem<BlockItem> DECOCTION_POT = ITEMS.register("decoction_pot",
            () -> new BlockItem(HerbsBlocks.DECOCTION_POT.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    /**
     * 中药杯：砂锅的成品，一杯装着 1~6 味药。
     *
     * <p>8 点耐久 = 喝 8 次；喝一次结算杯里所有药材的状态与限时属性。
     * 具体给什么由 {@code HerbBrewing} 那张表决定，加药不用改这里。</p>
     */
    public static final DeferredItem<Item> HERBAL_CUP = ITEMS.register("herbal_cup",
            () -> new skydeity.herbs.decoction.HerbalCupItem(new Item.Properties()
                    .rarity(Rarity.RARE)
                    .durability(skydeity.herbs.decoction.HerbalCupItem.USES)));

    /** 玄枢骨粉：效果同原版骨粉，但用不消耗；堆叠上限 1。 */
    public static final DeferredItem<Item> XUANSHU_BONE_MEAL = ITEMS.register("xuanshu_bone_meal",
            () -> new XuanShuBoneMealItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(1)));

    // ------------------------------------------------------------------ 十五之二·二、第 49 批：石臼 / 晒网

    /** 石臼（方块物品）：六格进料 → 捣 → 产物；物品形态直接显示方块模型。 */
    public static final DeferredItem<BlockItem> STONE_MORTAR = ITEMS.register("stone_mortar",
            () -> new BlockItem(HerbsBlocks.STONE_MORTAR.get(), new Item.Properties()));

    /** 玄枢晒网（方块物品）：四柱晒架，六格摊开 → 晒 → 产物；物品形态直接显示方块模型。 */
    public static final DeferredItem<BlockItem> XUANSHU_DRYING_RACK = ITEMS.register("xuanshu_drying_rack",
            () -> new BlockItem(HerbsBlocks.XUANSHU_DRYING_RACK.get(), new Item.Properties()));

    /**
     * 中药储物柜（第 62 批）：装药材本体 / 炮制品 / 中药杯，类型不限、每种最多 65536 个。
     *
     * <p>物品本身不带内容 —— 内容存在方块实体里，<b>破坏时整个打包进掉落物的
     * {@code block_entity_data} 组件</b>，所以拆下来再放下东西还在。</p>
     */
    public static final DeferredItem<BlockItem> HERB_CABINET = ITEMS.register("herb_cabinet",
            () -> new BlockItem(HerbsBlocks.HERB_CABINET.get(), new Item.Properties()));

    // ------------------------------------------------------------------ 十五之三、第 36 批：砧板 / 菜刀

    /** 玄枢砧板（方块物品）：配方与交互全部沿用农夫乐事的砧板。 */
    public static final DeferredItem<BlockItem> XUANSHU_CUTTING_BOARD =
            ITEMS.register("xuanshu_cutting_board",
                    () -> new BlockItem(HerbsBlocks.XUANSHU_CUTTING_BOARD.get(),
                            new Item.Properties().rarity(Rarity.RARE)));

    /** 玄枢锭（第 43 批）：粉紫金属锭，玄枢菜刀等合成用。 */
    public static final DeferredItem<Item> XUANSHU_INGOT = ITEMS.register("xuanshu_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    /** 玄枢菜刀：农夫乐事小刀的 5 倍下界合金版（伤害 40 / 耐久 10155）。 */
    public static final DeferredItem<Item> XUANSHU_CLEAVER = ITEMS.register("xuanshu_cleaver",
            () -> new skydeity.herbs.kitchen.XuanshuCleaverItem(
                    new Item.Properties().rarity(Rarity.EPIC)));


    // ------------------------------------------------------------------ 炮制品（第 54 批）

    /**
     * 加工形态：切片走砧板，磨粉走石臼，两者出来都还要上晒网；
     * 整朵花这类<b>不用切也不用磨</b>的，直接上晒网（{@link #DRIED}）。
     */
    public enum Form {
        SLICE("slice"),
        POWDER("powder"),
        DRIED("dried");

        private final String suffix;

        Form(String suffix) {
            this.suffix = suffix;
        }

        public String suffix() {
            return this.suffix;
        }
    }

    /** 一味药 + 它的炮制形态。 */
    public record Prepared(DeferredItem<Item> herb, String id, Form form) {
    }

    /**
     * 二十味药的炮制表 —— <b>顺序 = 创造栏顺序</b>，也决定 id（{@code <药材id>_slice / _powder / _dried}）。
     *
     * <p>分工：根 / 茎 / 菌菇 / 树脂块这类<b>切得动</b>的走砧板切片；花、叶、果实、种子、树脂粉
     * 这类一碰就碎的走石臼磨粉。两边的产物是同一套 {@link PreparedHerbItem}，区别只在
     * {@link HerbsProcessingComponents#DRIED}。</p>
     *
     * <p>{@link Form#DRIED} 是给「整朵晒」的药留的口子：不用切也不用磨，药材直接上晒网，
     * 一步出成品（目前只有天山雪莲）。四叶草、狐星花是纯食材 / 药效植物，不走炮制。</p>
     */
    public static final List<Prepared> PREPARED_DEFS = List.of(
            new Prepared(RENSHEN, "renshen", Form.SLICE),
            new Prepared(ASTRAGALUS, "astragalus", Form.SLICE),
            new Prepared(BAIZHU, "baizhu", Form.SLICE),
            new Prepared(DANGGUI, "danggui", Form.SLICE),
            new Prepared(HESHOUWU, "heshouwu", Form.SLICE),
            new Prepared(WUTOU_FUZI, "wutou_fuzi", Form.SLICE),
            new Prepared(ROUCONGRONG, "roucongrong", Form.SLICE),
            new Prepared(FULING, "fuling", Form.SLICE),
            new Prepared(JIXUETENG, "jixueteng", Form.SLICE),
            new Prepared(LINGZHI, "lingzhi", Form.SLICE),
            new Prepared(AMBERGRIS, "ambergris", Form.SLICE),
            new Prepared(QILINJIE, "qilinjie", Form.POWDER),
            new Prepared(HONEYSUCKLE, "honeysuckle", Form.POWDER),
            new Prepared(ZISU, "zisu", Form.POWDER),
            new Prepared(YINYANGHUO_LEAF, "yinyanghuo", Form.POWDER),
            new Prepared(GOJI, "goji", Form.POWDER),
            new Prepared(TUSIZI, "tusizi", Form.POWDER),
            new Prepared(CRANBERRY, "cranberry", Form.POWDER),
            new Prepared(MUSK, "musk", Form.POWDER),
            new Prepared(SNOW_LOTUS, "snow_lotus", Form.DRIED));

    /** 某味药的炮制形态；没有炮制形态（狐星花 / 四叶草）返回 null。 */
    public static Form formOf(String id) {
        for (Prepared p : PREPARED_DEFS) {
            if (p.id().equals(id)) {
                return p.form();
            }
        }
        return null;
    }

    /** 炮制品，key = 药材 id（{@code renshen} → {@code renshen_slice}）。 */
    public static final Map<String, DeferredItem<Item>> PREPARED_ITEMS = new LinkedHashMap<>();

    /*
     * ★ 必须放在所有药材字段之后：静态初始化按源码顺序走，表格里要拿上面那些 DeferredItem。
     */
    static {
        for (Prepared p : PREPARED_DEFS) {
            PREPARED_ITEMS.put(p.id(), ITEMS.register(p.id() + "_" + p.form().suffix(),
                    () -> new skydeity.herbs.kitchen.PreparedHerbItem(new Item.Properties())));
        }
    }

    // ------------------------------------------------------------------ 工厂



    /** 种子：蓝名、无食物属性（右键是种植），默认种在耕地上。 */
    private static Item.Properties seedProps() {
        return seedProps(SOIL_FARMLAND);
    }

    /**
     * 种子：蓝名 + 一行<b>淡灰 lore</b>「可种植：xxx」。
     *
     * <p>lore 走 1.21 的 {@code minecraft:lore} 组件；字色钉成灰色并且<b>关掉斜体</b> ——
     * 原版给 lore 默认套的是「深紫 + 斜体」，中文小字斜过来会糊，用户要的是淡灰正体。</p>
     */
    private static Item.Properties seedProps(String soilKey) {
        Component line = Component.translatable("lore." + SkydeityHerbs.MODID + ".plantable",
                        Component.translatable(soilKey))
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
        return new Item.Properties().rarity(Rarity.RARE)
                .component(DataComponents.LORE, new ItemLore(List.of(line)));
    }

    /**
     * 玄枢厨锅的物品属性：蓝名 + 两行<b>淡灰 lore</b>（加热条件 / 双倍产出）。
     *
     * <p>这两句是第 15 批加的 —— 锅的加热从「农夫乐事的热源标签」收紧成「只认点着的玄枢炉灶」
     * 之后，玩家在 JEI 里看不到任何提示，只能靠物品说明。</p>
     */
    private static Item.Properties potProps() {
        return new Item.Properties().rarity(Rarity.RARE).component(DataComponents.LORE,
                new ItemLore(List.of(
                        grayLine("lore." + SkydeityHerbs.MODID + ".pot_heat"),
                        grayLine("lore." + SkydeityHerbs.MODID + ".pot_double"))));
    }

    /** 一行淡灰、正体（不斜）的说明文字。 */
    private static Component grayLine(String key) {
        return Component.translatable(key)
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
    }

    /**
     * 一级食物（果实）：<b>6 饥饿 / 8 饱和</b>，蓝名。
     *
     * <p>原版 {@code saturation = nutrition × saturationModifier × 2}，故 8 / (6 × 2) = 2/3。</p>
     */
    private static Item.Properties firstTierFood() {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(6).saturationModifier(2.0F / 3.0F).build());
    }

    /**
     * 一级食物 + 一条 100% 触发的药水效果（第 5 批）。
     *
     * <p>饥饿 / 饱和与普通果实一致（6 / 8）。效果写进 {@code FoodProperties}，
     * 提示里的那几行由 {@link EffectFoodItem} 画（和原版药水同一个样子）。</p>
     */
    private static Item.Properties firstTierFood(Supplier<MobEffectInstance> effect) {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(6).saturationModifier(2.0F / 3.0F)
                        .effect(effect, 1.0F)
                        .build());
    }

    /** 二级食物（曲奇）：<b>12 饥饿 / 12 饱和</b>，蓝名。 */
    private static Item.Properties cookie() {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(12).saturationModifier(0.5F).build());
    }

    /** 二级食物（派 / 卷饼）：<b>12 饥饿 / 16 饱和</b>，蓝名。 */
    private static Item.Properties secondTierFood() {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(12).saturationModifier(2.0F / 3.0F).build());
    }

    /** 派切片 = 二级食物。 */
    private static Item.Properties pieSlice() {
        return secondTierFood();
    }

    /** 卷饼 = 二级食物。 */
    private static Item.Properties wrap() {
        return secondTierFood();
    }

    /** 带状态的派：12 / 16 再加一条 100% 触发的效果（狐星花派用）。 */
    private static Item.Properties pieWithEffect(Supplier<MobEffectInstance> effect) {
        return wrapWithEffect(effect);
    }

    /** 带多条药性的派：12 / 16，每条都 100% 触发。 */
    @SafeVarargs
    private static Item.Properties pieWithEffects(Supplier<MobEffectInstance>... effects) {
        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(12).saturationModifier(2.0F / 3.0F);
        for (Supplier<MobEffectInstance> effect : effects) {
            builder.effect(effect, 1.0F);
        }
        return new Item.Properties().rarity(Rarity.RARE).food(builder.build());
    }

    /** 带状态的曲奇：12 / 12 再加一条 100% 触发的效果。 */
    private static Item.Properties cookieWithEffect(Supplier<MobEffectInstance> effect) {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(12).saturationModifier(0.5F)
                        .effect(effect, 1.0F)
                        .build());
    }

    /** 带状态的卷饼：12 / 16 再加一条 100% 触发的效果。 */
    private static Item.Properties wrapWithEffect(Supplier<MobEffectInstance> effect) {
        return new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder()
                        .nutrition(12).saturationModifier(2.0F / 3.0F)
                        .effect(effect, 1.0F)
                        .build());
    }

    private HerbsItems() {
    }
}
