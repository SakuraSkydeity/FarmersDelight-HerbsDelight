package skydeity.herbs;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import skydeity.herbs.effect.HerbsEffects;
import skydeity.herbs.kitchen.HerbsBlockEntities;
import skydeity.herbs.kitchen.XuanShuCookingPotMenu;
import skydeity.herbs.decoction.DecoctionPotMenu;
import skydeity.herbs.decoction.HerbBrewing;
import skydeity.herbs.decoction.HerbsDecoctionComponents;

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
 *   <li>{@link HerbsEffects} 四个状态（合欢·欣悦柔心 / 断肠·蚀骨 / 归魂返生 / 羁绊归心，
 *       第 8 批建两个、第 10 批加一个、第 45 批加一个）；</li>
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
        skydeity.herbs.kitchen.ProcessingMenus.MENUS.register(modEventBus);
        HerbsDecoctionComponents.COMPONENTS.register(modEventBus);
        skydeity.herbs.kitchen.HerbsProcessingComponents.COMPONENTS.register(modEventBus);
        DecoctionPotMenu.MENUS.register(modEventBus);
        skydeity.herbs.kitchen.HerbCabinetMenu.MENUS.register(modEventBus);
        HerbsCreativeTabs.TABS.register(modEventBus);

        // 药材总表（第 25 批）：只建表、只存 supplier，注册表还没好也没关系
        HerbBrewing.bootstrap();

        modEventBus.addListener(HerbsBlockEntities::registerCapabilities);
        // 玄枢砧板挂进农夫乐事砧板的方块实体类型（第 36 批）
        modEventBus.addListener(SkydeityHerbs::addCuttingBoardValidBlocks);
    }

    /**
     * 把玄枢砧板登记进农夫乐事的砧板方块实体类型。
     *
     * <p>我们的砧板是 {@code CuttingBoardBlock} 的子类、方块实体直接用农夫乐事那一个，
     * 所以只需要把方块塞进它的 {@code validBlocks} —— 渲染器（摆在上面的物品）、
     * 漏斗交互、配方查询全都自动继承，不用再写一份。</p>
     *
     * <p>事件在所有注册表填完之后才派发（{@code GameData#postRegisterEvents}），
     * 所以这里 {@code .get()} 取延迟注册项是安全的。</p>
     */
    private static void addCuttingBoardValidBlocks(
            net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent event) {
        event.modify(vectorwing.farmersdelight.common.registry.ModBlockEntityTypes.CUTTING_BOARD.get(),
                HerbsBlocks.XUANSHU_CUTTING_BOARD.get());
    }
}
