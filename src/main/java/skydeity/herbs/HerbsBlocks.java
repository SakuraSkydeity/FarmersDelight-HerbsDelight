package skydeity.herbs;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.kitchen.XuanShuCookingPotBlock;
import skydeity.herbs.kitchen.XuanShuStoveBlock;
import skydeity.herbs.kitchen.XuanshuCuttingBoardBlock;
import skydeity.herbs.kitchen.StoneMortarBlock;
import skydeity.herbs.kitchen.DryingRackBlock;
import skydeity.herbs.decoction.DecoctionPotBlock;

/**
 * 玄枢农草乐事的方块（20 个）：13 个平铺作物 + 2 个「长满就替换」的装饰方块
 * + 2 个木本作物（枸杞树 / 蔓越莓）+ 高树丛 + 2 件厨房设备（厨锅 / 炉灶）。
 *
 * <p>作物一律用 {@code BLOCKS.register} 而不是 {@code registerBlock} —— 它们<b>没有物品形态</b>，
 * 玩家手里拿的是种子（{@code ItemNameBlockItem}），右键种下去才出现方块。</p>
 */
public final class HerbsBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(SkydeityHerbs.MODID);

    /** 作物共用属性：植物材质、无碰撞、随机刻生长、一碰就掉、作物音效。 */
    private static BlockBehaviour.Properties cropProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollission()
                .randomTicks()
                .instabreak()
                .sound(SoundType.CROP)
                .pushReaction(PushReaction.DESTROY);
    }

    /** 木本作物共用属性：植物材质、无碰撞、随机刻生长、一碰就掉、草音效、不挡光。 */
    private static BlockBehaviour.Properties treeProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollission()
                .noOcclusion()
                .randomTicks()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    /** 四叶草成熟花头（火把花式）：作物长到 age=2 时整块换成它。 */
    public static final DeferredBlock<Block> LUCKY_CLOVER_BLOOM =
            BLOCKS.register("lucky_clover_bloom",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .noCollission()
                            .noOcclusion()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .pushReaction(PushReaction.DESTROY)));

    /** 淫羊藿成熟植株（火把花式）：作物长到 age=2 时整块换成它，地里只立一株。 */
    public static final DeferredBlock<Block> YINYANGHUO_PLANT =
            BLOCKS.register("yinyanghuo_plant",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .noCollission()
                            .noOcclusion()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .pushReaction(PushReaction.DESTROY)));

    /** 狐星花：三阶段耕地作物。 */
    public static final DeferredBlock<HerbsCropBlock> FOX_STAR_CROP =
            BLOCKS.register("fox_star_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.FOX_STAR_SEEDS.get()));

    /** 幸运四叶草：长满整块变成 {@link #LUCKY_CLOVER_BLOOM}。 */
    public static final DeferredBlock<HerbsCropBlock> LUCKY_CLOVER_CROP =
            BLOCKS.register("lucky_clover_crop",
                    () -> new HerbsCropBlock(cropProperties(),
                            () -> HerbsItems.LUCKY_CLOVER_SEEDS.get(),
                            () -> LUCKY_CLOVER_BLOOM.get().defaultBlockState()));

    /** 人参：{@code groundType=2}，只种在灰化土 / 菌丝体上。 */
    public static final DeferredBlock<HerbsCropBlock> RENSHEN_CROP =
            BLOCKS.register("renshen_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.RENSHEN_SEEDS.get(),
                            null, 2));

    /** 灵芝：{@code groundType=1}，只种在任意原木上。 */
    public static final DeferredBlock<HerbsCropBlock> LINGZHI_CROP =
            BLOCKS.register("lingzhi_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.LINGZHI_SEEDS.get(),
                            null, 1));

    /** 当归：普通三阶段耕地作物。 */
    public static final DeferredBlock<HerbsCropBlock> DANGGUI_CROP =
            BLOCKS.register("danggui_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.DANGGUI_SEEDS.get()));

    /** 淫羊藿：两段（age=0/1），长满整块变成 {@link #YINYANGHUO_PLANT}。 */
    public static final DeferredBlock<HerbsCropBlock> YINYANGHUO_CROP =
            BLOCKS.register("yinyanghuo_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.YINYANGHUO_SEEDS.get(),
                            () -> YINYANGHUO_PLANT.get().defaultBlockState()));

    /** 金银花：三阶段耕地作物。 */
    public static final DeferredBlock<HerbsCropBlock> HONEYSUCKLE_CROP =
            BLOCKS.register("honeysuckle_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.HONEYSUCKLE_SEEDS.get()));

    /** 黄芪：三阶段耕地作物。 */
    public static final DeferredBlock<HerbsCropBlock> ASTRAGALUS_CROP =
            BLOCKS.register("astragalus_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.ASTRAGALUS_SEEDS.get()));

    /** 何首乌：三阶段耕地作物。 */
    public static final DeferredBlock<HerbsCropBlock> HESHOUWU_CROP =
            BLOCKS.register("heshouwu_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.HESHOUWU_SEEDS.get()));

    /** 肉苁蓉：{@code groundType=4}，只种在<b>沙子</b>上（沙地寄生，耕地种不下去）。 */
    public static final DeferredBlock<HerbsCropBlock> ROUCONGRONG_CROP =
            BLOCKS.register("roucongrong_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.ROUCONGRONG_SEEDS.get(),
                            null, 4));

    /**
     * 枸杞：{@code goji_tree} —— <b>一格</b>高的小灌木，3 个阶段（幼苗 / 成株 / 结果），
     * 只能种在<b>沙子</b>上。
     *
     * <p>第 19 批从「两格高、5 阶段」压回一格三阶段：模型只在方块内部合成树冠，
     * 树干压到底部，保证成熟时的红果贴在方块表面上看得见。</p>
     */
    public static final DeferredBlock<HerbsTreeBlock> GOJI_TREE =
            BLOCKS.register("goji_tree",
                    () -> new HerbsTreeBlock(treeProperties()));

    /**
     * 蔓越莓：{@code cranberry_crop} —— 平铺三阶段作物，贴图就是<b>以前枸杞那套生长图</b>
     * （从素材包重新拷回，命名成 {@code cranberry_stage*}），种在沙子上。
     */
    public static final DeferredBlock<HerbsCropBlock> CRANBERRY_CROP =
            BLOCKS.register("cranberry_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.CRANBERRY_SEEDS.get(),
                            null, 4));

    /** 麒麟竭：{@code groundType=1}，只种在<b>任意原木</b>上（藤本攀树）。 */
    public static final DeferredBlock<HerbsCropBlock> QILINJIE_CROP =
            BLOCKS.register("qilinjie_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.QILINJIE_SEEDS.get(),
                            null, 1));

    /** 菟丝子：耕地作物，但<b>贴着这一格的前后左右要有树叶</b>才长（不爬藤）。 */
    public static final DeferredBlock<HerbsCuscutaBlock> TUSIZI_CROP =
            BLOCKS.register("tusizi_crop",
                    () -> new HerbsCuscutaBlock(cropProperties(), () -> HerbsItems.TUSIZI_SEEDS.get()));

    // ------------------------------------------------------------------ 第 23 批：白术 / 紫苏 / 鸡血藤 / 乌头附子 / 茯苓

    /** 白术：普通三阶段耕地作物，收获块根。 */
    public static final DeferredBlock<HerbsCropBlock> BAIZHU_CROP =
            BLOCKS.register("baizhu_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.BAIZHU_SEEDS.get()));

    /** 紫苏：一格高、5 阶段的灌木（模型照水果乐事蓝莓灌木），种在耕地。 */
    public static final DeferredBlock<HerbsBushBlock> ZISU_BUSH =
            BLOCKS.register("zisu_bush",
                    () -> new HerbsBushBlock(treeProperties()));

    /** 鸡血藤：{@code groundType=1}，只种在<b>任意原木</b>上（木质藤本攀树）。 */
    public static final DeferredBlock<HerbsCropBlock> JIXUETENG_CROP =
            BLOCKS.register("jixueteng_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.JIXUETENG_SEEDS.get(),
                            null, 1));

    /** 乌头附子：普通三阶段耕地作物（根有毒）。 */
    public static final DeferredBlock<HerbsCropBlock> WUTOU_FUZI_CROP =
            BLOCKS.register("wutou_fuzi_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.WUTOU_FUZI_SEEDS.get()));

    /** 茯苓：{@code groundType=1}，种在<b>原木</b>上（腐生菌，靠松木长苓）。 */
    public static final DeferredBlock<HerbsCropBlock> FULING_CROP =
            BLOCKS.register("fuling_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.FULING_SEEDS.get(),
                            null, 1));

    /** 高树丛：两格高的野生灌木，不带剪刀打掉随机掉种子（见 {@link TallThicketBlock}）。 */
    public static final DeferredBlock<TallThicketBlock> TALL_THICKET =
            BLOCKS.register("tall_thicket",
                    () -> new TallThicketBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .replaceable()
                            .noCollission()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .offsetType(BlockBehaviour.OffsetType.XZ)
                            .pushReaction(PushReaction.DESTROY)));

    /** 天山雪莲：{@code groundType=3}，只种在<b>雪块</b>上，耕地种不下去。 */
    public static final DeferredBlock<HerbsCropBlock> SNOW_LOTUS_CROP =
            BLOCKS.register("snow_lotus_crop",
                    () -> new HerbsCropBlock(cropProperties(), () -> HerbsItems.SNOW_LOTUS_SEEDS.get(),
                            null, 3));

    // ------------------------------------------------------------------ 厨房设备（第 3 批）

    /**
     * 玄枢厨锅：与农夫乐事 {@code cooking_pot} 同款玩法（下方需热源），紫粉星辰贴图。
     *
     * <p>属性照抄农夫乐事那口锅：0.5 硬度 / 6 爆炸抗性 / 灯笼音效；地图色改成紫，
     * 免得地图上跟铁锅混成一片。</p>
     */
    public static final DeferredBlock<XuanShuCookingPotBlock> XUANSHU_COOKING_POT =
            BLOCKS.register("xuanshu_cooking_pot",
                    () -> new XuanShuCookingPotBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(0.5F, 6.0F)
                            .sound(SoundType.LANTERN)));

    /**
     * 玄枢炉灶：点火后提供热源、顶面能摆六样食物用营火配方烤熟；点亮时发光 13。
     *
     * <p>基础属性照抄农夫乐事炉灶（{@code Blocks.BRICKS} 全套），贴图紫粉星辰。</p>
     */
    public static final DeferredBlock<XuanShuStoveBlock> XUANSHU_STOVE =
            BLOCKS.register("xuanshu_stove",
                    () -> new XuanShuStoveBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)
                            .lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0)));

    /**
     * 玄枢药砂锅（第 25 批）：熬中药用。
     *
     * <p>陶土锅身 + 盖，正下方必须是点着的玄枢炉灶；界面 2 行 × 3 列药格，
     * 放什么药材就熬出什么中药杯（见 {@code skydeity.herbs.decoction}）。</p>
     */
    public static final DeferredBlock<DecoctionPotBlock> DECOCTION_POT =
            BLOCKS.register("decoction_pot",
                    () -> new DecoctionPotBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(0.6F, 6.0F)
                            .sound(SoundType.STONE)
                            .noOcclusion()));

    /**
     * 石臼（第 49 批）：石墩 + 石窝 + 外挑窝口 + 一根木杵，右键开「2 行 × 3 列 → 箭头 → 产物」界面。
     *
     * <p>属性照抄砂锅那一档（石头音效、0.6 硬度），地图色用石头灰。</p>
     */
    public static final DeferredBlock<StoneMortarBlock> STONE_MORTAR =
            BLOCKS.register("stone_mortar",
                    () -> new StoneMortarBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(0.6F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.STONE)
                            .noOcclusion()));

    /**
     * 玄枢晒网（第 49 批）：四柱 + 方框 + 一张网面，东西摊在网上晒。
     *
     * <p>网面带透明洞，所以 {@code noOcclusion} + cutout（在 {@code HerbsClientEvents} 登记）。</p>
     */
    public static final DeferredBlock<DryingRackBlock> XUANSHU_DRYING_RACK =
            BLOCKS.register("xuanshu_drying_rack",
                    () -> new DryingRackBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(0.8F, 3.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.WOOD)
                            .noOcclusion()));

    /**
     * 玄枢砧板（第 36 批）：逻辑整块继承农夫乐事的砧板，只换贴图与配色。
     *
     * <p>方块实体复用农夫乐事那一个（在 {@code BlockEntityTypeAddBlocksEvent} 里登记），
     * 所以所有砧板配方、物品摆件渲染、漏斗交互都直接继承。</p>
     */
    public static final DeferredBlock<XuanshuCuttingBoardBlock> XUANSHU_CUTTING_BOARD =
            BLOCKS.register("xuanshu_cutting_board",
                    () -> new XuanshuCuttingBoardBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(2.0F, 3.0F)
                            .sound(SoundType.WOOD)
                            .noOcclusion()));

    /**
     * 中药储物柜（第 62 批）：紫檀双开门药柜，装药材本体 / 炮制品 / 中药杯。
     *
     * <p>类型不限、每种最多 65536 个，界面 8×6 一页、翻页看后面的。
     * 木制，用斧头拆最快（{@code mineable/axe}）。</p>
     */
    public static final DeferredBlock<skydeity.herbs.kitchen.HerbCabinetBlock> HERB_CABINET =
            BLOCKS.register("herb_cabinet",
                    () -> new skydeity.herbs.kitchen.HerbCabinetBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(2.0F, 3.0F)
                            .sound(SoundType.WOOD)));

    private HerbsBlocks() {
    }
}
