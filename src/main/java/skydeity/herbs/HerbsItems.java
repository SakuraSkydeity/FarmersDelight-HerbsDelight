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

import java.util.List;
import java.util.function.Supplier;

/**
 * 玄枢农草乐事的物品（39 件）：十一种作物的<b>种子</b>与<b>果实</b>，
 * 另加只有果实、没有种子的<b>菟丝子</b>，十三件<b>二级食物</b>（4 派 / 5 卷饼 / 4 曲奇），
 * 两件<b>厨房设备</b>（厨锅 / 炉灶），以及<b>玄枢骨粉</b>（不消耗的骨粉）。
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

    /**
     * 状态实例一律用 supplier 现造：自定义状态在「物品注册」那一刻可能还没绑进注册表，
     * 直接 new 出来会炸；吃 / 看提示时再取就安全。
     */
    private static final Supplier<MobEffectInstance> DAMAGE_RESISTANCE_4 =
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60 * 20, 3);
    private static final Supplier<MobEffectInstance> LUCK_5 =
            () -> new MobEffectInstance(MobEffects.LUCK, 600 * 20, 4);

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
    /** 何首乌曲奇：断肠蚀骨 I 级 120 秒（第 11 批）。 */
    private static final Supplier<MobEffectInstance> DAMAGE_120 =
            () -> new MobEffectInstance(HerbsEffects.DAMAGE, 120 * 20, 0);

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

    /** 菟丝子：金黄色小果串，一级食物。<b>只有果实</b>，暂无作物与种子。 */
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

    // ------------------------------------------------------------------ 十二、二级食物：派
    /** 狐星花派切片：12 / 16；吃下给 1 小时「合欢·归魂返生」。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER_PIE_SLICE = ITEMS.register("fox_star_flower_pie_slice",
            () -> new EffectFoodItem(pieWithEffect(SPAWN_3600), SPAWN_3600));

    /** 人参灵芝派切片：12 / 16。 */
    public static final DeferredItem<Item> RENSHEN_LINGZHI_PIE_SLICE =
            ITEMS.registerSimpleItem("renshen_lingzhi_pie_slice", pieSlice());

    /** 淫羊藿派切片：12 / 16。 */
    public static final DeferredItem<Item> YINYANGHUO_PIE_SLICE =
            ITEMS.registerSimpleItem("yinyanghuo_pie_slice", pieSlice());

    /** 当归甜浆果派切片：12 / 16。 */
    public static final DeferredItem<Item> DANGGUI_SWEET_BERRY_PIE_SLICE =
            ITEMS.registerSimpleItem("danggui_sweet_berry_pie_slice", pieSlice());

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

    // ------------------------------------------------------------------ 十四、二级食物：曲奇
    /** 狐星花曲奇：单独一档 <b>12 / 12</b>。 */
    public static final DeferredItem<Item> FOX_STAR_FLOWER_COOKIE =
            ITEMS.registerSimpleItem("fox_star_flower_cookie", cookie());

    /** 何首乌曲奇：12 / 12（深褐饼皮 + 块根粒 + 一小片叶）；吃下给 2 分钟「合欢·断肠蚀骨」。 */
    public static final DeferredItem<Item> HESHOUWU_COOKIE = ITEMS.register("heshouwu_cookie",
            () -> new EffectFoodItem(cookieWithEffect(DAMAGE_120), DAMAGE_120));

    /** 菟丝子曲奇：12 / 12（金黄饼皮 + 琥珀小籽 + 缠卷的藤）。 */
    public static final DeferredItem<Item> TUSIZI_COOKIE =
            ITEMS.registerSimpleItem("tusizi_cookie", cookie());

    /** 天山雪莲曲奇：12 / 12（奶白饼皮 + 紫粉花 + 金心）。 */
    public static final DeferredItem<Item> SNOW_LOTUS_COOKIE =
            ITEMS.registerSimpleItem("snow_lotus_cookie", cookie());

    // ------------------------------------------------------------------ 十五、厨房设备（第 3 批）
    /** 玄枢厨锅（方块物品）：放下就是那口煮东西的锅。 */
    public static final DeferredItem<BlockItem> XUANSHU_COOKING_POT =
            ITEMS.registerSimpleBlockItem(HerbsBlocks.XUANSHU_COOKING_POT);

    /** 玄枢炉灶（方块物品）：放下点火就能当热源、也能直接烤食物。 */
    public static final DeferredItem<BlockItem> XUANSHU_STOVE =
            ITEMS.registerSimpleBlockItem(HerbsBlocks.XUANSHU_STOVE);

    /** 玄枢骨粉：效果同原版骨粉，但用不消耗；堆叠上限 1。 */
    public static final DeferredItem<Item> XUANSHU_BONE_MEAL = ITEMS.register("xuanshu_bone_meal",
            () -> new XuanShuBoneMealItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(1)));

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

    /** 带状态的派：12 / 16 再加一条 100% 触发的效果。 */
    private static Item.Properties pieWithEffect(Supplier<MobEffectInstance> effect) {
        return wrapWithEffect(effect);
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
