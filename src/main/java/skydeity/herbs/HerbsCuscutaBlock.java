package skydeity.herbs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * 菟丝子（{@code tusizi_crop}）—— 靠寄主才会长的作物。
 *
 * <p>真实的菟丝子没有叶绿素，靠吸器缠在寄主身上过活。所以这里只有一条规矩：
 * <b>贴着这一格的四个水平邻居（前后左右）里要有树叶</b>（{@code #minecraft:leaves}），
 * 否则随机刻 / 骨粉都不生效（种下去就是一株小苗，一直等着）。不查上下，也不长藤蔓 ——
 * 视觉上就是田里那株菟丝子，寄主在它旁边。</p>
 */
public class HerbsCuscutaBlock extends HerbsCropBlock {

    public HerbsCuscutaBlock(Properties properties, Supplier<? extends ItemLike> seed) {
        super(properties, seed);
    }

    // ------------------------------------------------------------------ 寄主判定

    /** 贴着作物这一格的四个水平邻居里有没有树叶（不看上下）。 */
    public static boolean hasHost(LevelReader level, BlockPos pos) {
        return hostSide(level, pos) != null;
    }

    /**
     * 找一株寄主并返回它所在的方向。
     *
     * <p>★ 只认<b>贴着这一格</b>的四个水平邻居（前后左右），<b>不查上下</b>：
     * 菟丝子是从地面那格开始缠的，寄主只要挨着作物就行，树冠长多高不影响判定。</p>
     *
     * @return 没有寄主时返回 {@code null}
     */
    public static Direction hostSide(LevelReader level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(dir)).is(BlockTags.LEAVES)) {
                return dir;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ 成长

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!hasHost(level, pos)) {
            return;
        }
        super.randomTick(state, level, pos, random);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return hasHost(level, pos) && super.isValidBonemealTarget(level, pos, state);
    }

}
