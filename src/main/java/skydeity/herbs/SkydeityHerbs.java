package skydeity.herbs;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import skydeity.herbs.effect.HerbsEffects;
import skydeity.herbs.kitchen.HerbsBlockEntities;
import skydeity.herbs.kitchen.XuanShuCookingPotMenu;

/**
 * 玄枢农草乐事（SkydeityHerbs）—— 从「神秘时代：玄枢学」里整块搬出来的作物与食物。
 *
 * <h2>它是什么</h2>
 * <p>十一种中药材作物（狐星花 / 幸运四叶草 / 人参 / 灵芝 / 当归 / 淫羊藿 / 金银花 / 黄芪 /
 * 何首乌 / 肉苁蓉 / 天山雪莲）+ 它们的果实（另有只有果实的菟丝子）+ 二级食物
 * （4 派 / 3 卷饼 / 1 曲奇），<b>不依赖任何前置模组</b>：只有 NeoForge 与 Minecraft，
 * 配方全是原版有序合成。</p>
 *
 * <h2>注册顺序</h2>
 * <ol>
 *   <li>{@link HerbsBlocks} 先注册（物品里的种子要引用方块）；</li>
 *   <li>{@link HerbsItems} 33 件；</li>
 *   <li>{@link HerbsEffects} 两个状态（合欢·欣悦柔心 / 断肠·蚀骨，第 8 批）；</li>
 *   <li>厨房设备：{@link HerbsBlockEntities} 两个方块实体类型 + {@link XuanShuCookingPotMenu} 菜单类型
 *       （第 3 批，两个方块实体都是农夫乐事的子类）；</li>
 *   <li>{@link HerbsCreativeTabs} 单个「玄枢农草乐事」页签。</li>
 * </ol>
 *
 * <p>注意：{@code DeferredRegister} 只是把注册动作挂到 mod 总线上，真正的注册发生在
 * 事件派发时，所以这里调用顺序不影响「方块先于物品」的解析 —— 写成先 BLOCKS 只是读起来顺。</p>
 */
@Mod(SkydeityHerbs.MODID)
public class SkydeityHerbs {

    public static final String MODID = "skydeityherbs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SkydeityHerbs(IEventBus modEventBus, ModContainer modContainer) {
        HerbsBlocks.BLOCKS.register(modEventBus);
        HerbsItems.ITEMS.register(modEventBus);
        HerbsEffects.EFFECTS.register(modEventBus);
        HerbsBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        XuanShuCookingPotMenu.MENUS.register(modEventBus);
        HerbsCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(HerbsBlockEntities::registerCapabilities);
    }
}
