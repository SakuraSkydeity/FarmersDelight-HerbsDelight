package skydeity.herbs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;

/**
 * 高树丛（{@code tall_thicket}）—— 两格高的野生灌木，长得像原版高草丛，但更密。
 *
 * <p>打掉（不带剪刀）会从 {@code skydeityherbs:thicket_seeds} 这个<b>物品标签</b>里随机掉种子，
 * 四叶草与狐星花的种子不在标签里，所以不会掉。以后加新作物只要把种子加进那个 JSON 就行，
 * 不用改代码、也不用改战利品表。</p>
 *
 * <p>带剪刀打掉掉自身（战利品表里用 {@code minecraft:match_tool} 判）。</p>
 */
public class TallThicketBlock extends DoublePlantBlock {

    public TallThicketBlock(Properties properties) {
        super(properties);
    }

    /** 与高草丛一致：能立在 {@code #minecraft:dirt} 上（草方块 / 泥土 / 灰化土 / 菌丝体都算）。 */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT);
    }
}
