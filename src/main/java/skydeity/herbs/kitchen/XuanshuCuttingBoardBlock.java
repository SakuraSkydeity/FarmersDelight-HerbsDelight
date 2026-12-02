package skydeity.herbs.kitchen;

import net.minecraft.world.level.block.state.BlockBehaviour;
import vectorwing.farmersdelight.common.block.CuttingBoardBlock;

/**
 * 玄枢砧板：贴图换成玄枢的星辰紫粉，<b>逻辑整块继承农夫乐事的砧板</b>。
 *
 * <p>继承而不是重写，是为了「适配所有砧板配方」这件事一劳永逸：
 * 交互（放物品 / 用刀切 / 用手取回 / 水logged / 比较器输出）全在
 * {@link CuttingBoardBlock} 里，方块实体用的是农夫乐事的
 * {@code CuttingBoardBlockEntity}，配方查的是 {@code farmersdelight:cutting}，
 * 所以任何模组往砧板里加的配方都直接能用。</p>
 *
 * <p>因为方块实体类型复用了农夫乐事那一个，我们只需要在
 * {@code BlockEntityTypeAddBlocksEvent} 里把本方块登记进它的 {@code validBlocks}
 * （见 {@code SkydeityHerbs#addCuttingBoardBlocks}）—— 这样物品渲染器、
 * 漏斗交互等也一并继承，不用自己写渲染器。</p>
 */
public class XuanshuCuttingBoardBlock extends CuttingBoardBlock {

    public XuanshuCuttingBoardBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }
}
