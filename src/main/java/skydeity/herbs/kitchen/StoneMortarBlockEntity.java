package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 石臼（{@code stone_mortar}）的方块实体：六格进料 → 捣 → 产物。
 *
 * <p>现实里石臼是「把东西放进去、拿杵往下砸」，所以配方表 {@link ProcessingRecipes#milling()}
 * 既收「捣碎」类的活（甘蔗 → 糖、骨头 → 骨粉），也收药材磨粉。</p>
 */
public class StoneMortarBlockEntity extends ProcessingBlockEntity {

    public StoneMortarBlockEntity(BlockPos pos, BlockState state) {
        super(HerbsBlockEntities.STONE_MORTAR.get(), pos, state);
    }

    @Override
    protected List<ProcessingRecipe> recipes() {
        return ProcessingRecipes.milling();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.skydeityherbs.stone_mortar");
    }
}
