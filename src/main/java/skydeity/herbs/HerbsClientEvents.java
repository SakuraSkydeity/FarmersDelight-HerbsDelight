package skydeity.herbs;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import skydeity.herbs.kitchen.HerbsBlockEntities;
import skydeity.herbs.kitchen.XuanShuCookingPotMenu;
import skydeity.herbs.kitchen.XuanShuStoveBlockEntity;
import skydeity.herbs.kitchen.client.XuanShuCookingPotScreen;
import vectorwing.farmersdelight.client.renderer.DefaultStoveRenderer;

/**
 * 客户端：13 个作物类方块的 cutout 渲染层 + 厨房设备的界面与渲染器。
 *
 * <p>★ 自定义 {@code CropBlock} 不在原版「哪些方块用 cutout」的名单里，默认按 {@code solid}
 * 渲染，{@code block/crop} 贴图的透明像素会被画成不透明黑面 —— 表现为植株背后一大块黑色。
 * 这一条在玄枢学里是第 309 批踩出来的坑，搬家时整段带过来了。</p>
 */
@EventBusSubscriber(modid = SkydeityHerbs.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class HerbsClientEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            cutout(HerbsBlocks.FOX_STAR_CROP.get());
            cutout(HerbsBlocks.LUCKY_CLOVER_CROP.get());
            cutout(HerbsBlocks.LUCKY_CLOVER_BLOOM.get());
            cutout(HerbsBlocks.RENSHEN_CROP.get());
            cutout(HerbsBlocks.LINGZHI_CROP.get());
            cutout(HerbsBlocks.DANGGUI_CROP.get());
            cutout(HerbsBlocks.YINYANGHUO_CROP.get());
            cutout(HerbsBlocks.YINYANGHUO_PLANT.get());
            cutout(HerbsBlocks.HONEYSUCKLE_CROP.get());
            cutout(HerbsBlocks.ASTRAGALUS_CROP.get());
            cutout(HerbsBlocks.HESHOUWU_CROP.get());
            cutout(HerbsBlocks.ROUCONGRONG_CROP.get());
            cutout(HerbsBlocks.SNOW_LOTUS_CROP.get());
        });
    }

    /** 玄枢厨锅的界面（第 3 批）。 */
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(XuanShuCookingPotMenu.TYPE.get(), XuanShuCookingPotScreen::new);
    }

    /**
     * 玄枢炉灶顶面摆着的那六样食物（第 3 批）。
     *
     * <p>直接复用农夫乐事的 {@code DefaultStoveRenderer} —— 它本身是
     * {@code <T extends AbstractStoveBlockEntity>}，我们的炉灶就是它的子类。</p>
     */
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HerbsBlockEntities.STOVE.get(),
                DefaultStoveRenderer<XuanShuStoveBlockEntity>::new);
    }

    private static void cutout(net.minecraft.world.level.block.Block block) {
        net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(
                block, net.minecraft.client.renderer.RenderType.cutout());
    }

    private HerbsClientEvents() {
    }
}
