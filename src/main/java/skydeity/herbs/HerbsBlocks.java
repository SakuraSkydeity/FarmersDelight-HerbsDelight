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

/**
 * 玄枢农草乐事的方块：11 个作物 + 2 个「长满就替换」的装饰方块 + 2 件厨房设备（厨锅 / 炉灶）。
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

    private HerbsBlocks() {
    }
}
