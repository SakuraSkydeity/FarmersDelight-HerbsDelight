package skydeity.herbs;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 单个创造页签「玄枢农草乐事」（从玄枢学的食物页签整块搬来，条目顺序不变）。
 *
 * <p>页签图标是一只<b>玄枢炉灶</b>（第 3 批起；之前用的是狐星花派切片）。</p>
 *
 * <p>第 6 批按用户口径重排：<b>厨房设备在最前</b>（玄枢炉灶 / 玄枢厨锅 / 玄枢骨粉）→
 * <b>果实</b>十二件 → <b>派</b>四件 → <b>卷饼</b>五件 → <b>曲奇</b>四件 → <b>种子</b>十一件（放最后）。</p>
 */
public final class HerbsCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SkydeityHerbs.MODID);

    static {
        TABS.register("food", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + SkydeityHerbs.MODID + ".food"))
                .icon(() -> new ItemStack(HerbsItems.XUANSHU_STOVE.get()))
                .displayItems((parameters, output) -> {
                    // 一、厨房设备（第 6 批提到最前）
                    output.accept(HerbsItems.XUANSHU_STOVE.get());
                    output.accept(HerbsItems.XUANSHU_COOKING_POT.get());
                    output.accept(HerbsItems.DECOCTION_POT.get());
                    // 第 49 批：石臼 / 玄枢晒网
                    output.accept(HerbsItems.STONE_MORTAR.get());
                    output.accept(HerbsItems.XUANSHU_DRYING_RACK.get());
                    // 第 62 批：中药储物柜
                    output.accept(HerbsItems.HERB_CABINET.get());
                    // 第 36 批：砧板 / 菜刀；第 52 批把玄枢锭挪到刀后面
                    output.accept(HerbsItems.XUANSHU_CUTTING_BOARD.get());
                    output.accept(HerbsItems.XUANSHU_CLEAVER.get());
                    output.accept(HerbsItems.XUANSHU_INGOT.get());
                    output.accept(HerbsItems.XUANSHU_BONE_MEAL.get());
                    // 一之二、中药杯（第 25 批）：创造栏只给一只**空杯** —— 效果全部由组件里的药材决定
                    output.accept(new net.minecraft.world.item.ItemStack(HerbsItems.HERBAL_CUP.get()));
                    // 二、果实组
                    output.accept(HerbsItems.FOX_STAR_FLOWER.get());
                    output.accept(HerbsItems.LUCKY_CLOVER.get());
                    output.accept(HerbsItems.HONEYSUCKLE.get());
                    output.accept(HerbsItems.ASTRAGALUS.get());
                    output.accept(HerbsItems.HESHOUWU.get());
                    output.accept(HerbsItems.ROUCONGRONG.get());
                    output.accept(HerbsItems.SNOW_LOTUS.get());
                    output.accept(HerbsItems.TUSIZI.get());
                    output.accept(HerbsItems.GOJI.get());
                    output.accept(HerbsItems.CRANBERRY.get());
                    output.accept(HerbsItems.BAIZHU.get());
                    output.accept(HerbsItems.ZISU.get());
                    output.accept(HerbsItems.JIXUETENG.get());
                    output.accept(HerbsItems.WUTOU_FUZI.get());
                    output.accept(HerbsItems.FULING.get());
                    output.accept(HerbsItems.QILINJIE.get());
                    output.accept(HerbsItems.AMBERGRIS.get());
                    output.accept(HerbsItems.MUSK.get());
                    output.accept(HerbsItems.RENSHEN.get());
                    output.accept(HerbsItems.LINGZHI.get());
                    output.accept(HerbsItems.DANGGUI.get());
                    output.accept(HerbsItems.YINYANGHUO_LEAF.get());
                    // 一之三、炮制品（第 54 批）：只放「已炮制」那一版，生的自己去砧板 / 石臼做
                    for (HerbsItems.Prepared prepared : HerbsItems.PREPARED_DEFS) {
                        output.accept(skydeity.herbs.kitchen.PreparedHerbItem.dried(
                                HerbsItems.PREPARED_ITEMS.get(prepared.id()).get()));
                    }
                    // 三、炸牛奶（放在派前面）
                    output.accept(HerbsItems.FRIED_MILK.get());
                    // 四、派切片
                    output.accept(HerbsItems.FOX_STAR_FLOWER_PIE_SLICE.get());
                    output.accept(HerbsItems.RENSHEN_LINGZHI_PIE_SLICE.get());
                    output.accept(HerbsItems.YINYANGHUO_PIE_SLICE.get());
                    output.accept(HerbsItems.DANGGUI_SWEET_BERRY_PIE_SLICE.get());
                    output.accept(HerbsItems.HESHOUWU_PIE_SLICE.get());
                    output.accept(HerbsItems.ZISU_PIE_SLICE.get());
                    output.accept(HerbsItems.SNOW_LOTUS_PIE_SLICE.get());
                    // 五、卷饼
                    output.accept(HerbsItems.RENSHEN_VEGGIE_WRAP.get());
                    output.accept(HerbsItems.FOX_STAR_FLOWER_WRAP.get());
                    output.accept(HerbsItems.HESHOUWU_ASTRAGALUS_WRAP.get());
                    output.accept(HerbsItems.ROUCONGRONG_WRAP.get());
                    output.accept(HerbsItems.LINGZHI_WRAP.get());
                    output.accept(HerbsItems.HONEYSUCKLE_WRAP.get());
                    output.accept(HerbsItems.GOJI_WRAP.get());
                    output.accept(HerbsItems.ZISU_WRAP.get());
                    output.accept(HerbsItems.BAIZHU_WRAP.get());
                    output.accept(HerbsItems.SNOW_LOTUS_WRAP.get());
                    output.accept(HerbsItems.GINSENG_GOJI_WRAP.get());
                    output.accept(HerbsItems.YINYANGHUO_WRAP.get());
                    // 六、曲奇
                    output.accept(HerbsItems.FOX_STAR_FLOWER_COOKIE.get());
                    output.accept(HerbsItems.HESHOUWU_COOKIE.get());
                    output.accept(HerbsItems.TUSIZI_COOKIE.get());
                    output.accept(HerbsItems.SNOW_LOTUS_COOKIE.get());
                    output.accept(HerbsItems.GOJI_COOKIE.get());
                    output.accept(HerbsItems.QILINJIE_COOKIE.get());
                    output.accept(HerbsItems.AMBERGRIS_COOKIE.get());
                    output.accept(HerbsItems.RENSHEN_COOKIE.get());
                    output.accept(HerbsItems.YINYANGHUO_COOKIE.get());
                    output.accept(HerbsItems.ZISU_COOKIE.get());
                    output.accept(HerbsItems.HONEYSUCKLE_COOKIE.get());
                    output.accept(HerbsItems.CRANBERRY_COOKIE.get());
                    // 七、高树丛（打掉掉种子）
                    output.accept(HerbsItems.TALL_THICKET.get());
                    // 八、种子（第 6 批挪到最后）
                    output.accept(HerbsItems.FOX_STAR_SEEDS.get());
                    output.accept(HerbsItems.LUCKY_CLOVER_SEEDS.get());
                    output.accept(HerbsItems.RENSHEN_SEEDS.get());
                    output.accept(HerbsItems.LINGZHI_SEEDS.get());
                    output.accept(HerbsItems.DANGGUI_SEEDS.get());
                    output.accept(HerbsItems.YINYANGHUO_SEEDS.get());
                    output.accept(HerbsItems.HONEYSUCKLE_SEEDS.get());
                    output.accept(HerbsItems.ASTRAGALUS_SEEDS.get());
                    output.accept(HerbsItems.HESHOUWU_SEEDS.get());
                    output.accept(HerbsItems.ROUCONGRONG_SEEDS.get());
                    output.accept(HerbsItems.SNOW_LOTUS_SEEDS.get());
                    output.accept(HerbsItems.GOJI_SEEDS.get());
                    output.accept(HerbsItems.CRANBERRY_SEEDS.get());
                    output.accept(HerbsItems.BAIZHU_SEEDS.get());
                    output.accept(HerbsItems.ZISU_SEEDS.get());
                    output.accept(HerbsItems.JIXUETENG_SEEDS.get());
                    output.accept(HerbsItems.WUTOU_FUZI_SEEDS.get());
                    output.accept(HerbsItems.FULING_SEEDS.get());
                    output.accept(HerbsItems.QILINJIE_SEEDS.get());
                    output.accept(HerbsItems.TUSIZI_SEEDS.get());
                })
                .build());
    }

    private HerbsCreativeTabs() {
    }
}
