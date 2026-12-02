package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.HerbsItems;
import skydeity.herbs.SkydeityHerbs;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;

/**
 * 切药材：<b>只认玄枢砧板 + 玄枢菜刀</b>（第 59 批）。
 *
 * <p>为什么走事件而不是配方：农夫乐事的砧板配方是「按物品 + 工具」匹配的，跟<b>哪块砧板</b>无关，
 * 只要加一条 JSON，任何砧板都能切。这里反过来做 ——</p>
 * <ol>
 *   <li>JSON 配方全部删掉（所以农夫乐事的砧板根本没有这几条，切不了）；</li>
 *   <li>右击砧板时先看「手里是不是玄枢菜刀、板子上是不是可切的药材」；</li>
 *   <li>是的话取消原交互：玄枢砧板 → 扣 1 个药材、弹出 2 片生片子、菜刀扣 1 点耐久；
 *       别的砧板 → 什么都不做，只提示「药材只能在玄枢砧板上切」。</li>
 * </ol>
 *
 * <p>手感一刀即出：不走农夫乐事的 {@code processStoredItemUsingTool}（那条路要查它的砧板配方）。
 * 第 61 批曾按口径撤掉粒子 / 刀声，**第 69 批改回**：直接复用砧板 BE 自己的
 * {@code spawnCuttingParticles} / {@code playProcessingSound}（都是 public，不用自己写）——
 * 传 null 音效让它走刀具分支，玄枢菜刀在 {@code c:tools/knife} 标签里，正好播出它的刀切声；
 * 摆手由取消事件的 SUCCESS 结果自带。</p>
 *
 * <p>客户端也要取消（否则会补发一次使用包），但真正动物品只在服务端做。</p>
 */
@EventBusSubscriber(modid = SkydeityHerbs.MODID)
public final class HerbSlicingEvents {

    private HerbSlicingEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (!held.is(HerbsItems.XUANSHU_CLEAVER.get())) {
            return;                     // 别的刀：连配方都没有，交给农夫乐事原逻辑（什么也不会发生）
        }
        ItemStack slices = HerbSlicing.slicesOf(board.getStoredItem());
        if (slices.isEmpty()) {
            return;
        }

        Player player = event.getEntity();
        boolean onOurBoard = level.getBlockState(pos).is(HerbsBlocks.XUANSHU_CUTTING_BOARD.get());

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level.isClientSide) {
            return;
        }
        if (!onOurBoard) {
            player.displayClientMessage(
                    Component.translatable("message." + SkydeityHerbs.MODID + ".need_board"), true);
            return;
        }

        // 复用农夫乐事的切割表现（69）：药渣碎屑粒子 + 刀切声（null 音效 → 按刀具分支走 FD 的刀切音）
        board.spawnCuttingParticles((net.minecraft.server.level.ServerLevel) level, pos, board.getStoredItem());
        board.playProcessingSound(null, held, board.getStoredItem());

        board.getInventory().extractItem(0, 1, false);
        Block.popResource(level, pos.above(), slices.copy());
        if (!player.isCreative()) {
            HerbSlicing.wearKnife(held);
        }
    }
}
