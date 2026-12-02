package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 玄枢晒网（{@code xuanshu_drying_rack}）的方块实体：六格摊开 → 晒 → 产物。
 *
 * <p>配方表 {@link ProcessingRecipes#drying()} 既收「晒干」类的活（海带 → 干海带、湿海绵 → 海绵），也负责把所有炮制品晒成「已炮制」，
 * 时长比其他机器长得多（30 秒），符合「靠天吃饭」的节奏。</p>
 */
public class DryingRackBlockEntity extends ProcessingBlockEntity {

    public DryingRackBlockEntity(BlockPos pos, BlockState state) {
        super(HerbsBlockEntities.DRYING_RACK.get(), pos, state);
    }

    @Override
    protected List<ProcessingRecipe> recipes() {
        return ProcessingRecipes.drying();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.skydeityherbs.xuanshu_drying_rack");
    }
}
