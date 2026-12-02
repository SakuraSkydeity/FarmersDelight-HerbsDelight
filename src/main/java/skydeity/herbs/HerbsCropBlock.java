package skydeity.herbs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.BlockPos;

import java.util.function.Supplier;

/**
 * 三阶段作物方块（从玄枢学搬来的同名类，第 1 批迁入）。
 *
 * <p>原版 {@link CropBlock} 是 0..7 八阶段；这里把 {@link #getMaxAge()} 压成 <b>2</b>，
 * 正好对应「刚种 / 50% / 成熟」三张贴图，骨粉一次长一级。</p>
 *
 * <h2>落脚基质四档</h2>
 * <ul>
 *   <li>{@code 0} 耕地 —— 狐星花 / 四叶草 / 当归 / 淫羊藿 / 金银花 / 黄芪 / 何首乌；</li>
 *   <li>{@code 1} 任意原木（{@code #minecraft:logs}）—— 灵芝；</li>
 *   <li>{@code 2} 灰化土或菌丝体 —— 人参（林下腐殖）；</li>
 *   <li>{@code 3} <b>雪块</b> —— 天山雪莲（耕地 / 泥土 / 草方块 / 细雪都不行）；</li>
 *   <li>{@code 4} <b>沙子</b>（{@code #minecraft:sand}，含红沙）—— 肉苁蓉（沙地寄生）/ 枸杞（耐旱耐盐碱）。</li>
 * </ul>
 *
 * <p>种子用 {@link Supplier} 延迟解析，避免方块注册期去取还没绑定的物品。
 * 成熟替换方块（火把花式）走 {@link #getStateForAge(int)}：四叶草变花块、淫羊藿变成株。</p>
 *
 * <p><b>野生成熟株</b>（72 批起）：世界生成会按各档野外地面（草方块 / 覆雪草方块 / 沙 / 菌丝）
 * 撒「3~6 株连片、100% 成熟」的野生作物；{@link #canSurvive} 对<b>成熟株</b>放宽认这些地面，
 * 手种的种子仍只能落在正式基质上。</p>
 */
public class HerbsCropBlock extends CropBlock {

    private final Supplier<? extends ItemLike> seed;

    /**
     * 年龄达到上限时整块替换成的方块状态；{@code null} = 仍停在作物自身的最后阶段
     * （狐星花 / 灵芝 / 当归 / 金银花 / 黄芪 / 何首乌 / 天山雪莲走这一路）。
     */
    private final Supplier<BlockState> matureState;

    /** 落脚基质档位，见类注释。 */
    private final int groundType;

    public HerbsCropBlock(Properties properties, Supplier<? extends ItemLike> seed) {
        this(properties, seed, null, 0);
    }

    public HerbsCropBlock(Properties properties, Supplier<? extends ItemLike> seed,
                          Supplier<BlockState> matureState) {
        this(properties, seed, matureState, 0);
    }

    public HerbsCropBlock(Properties properties, Supplier<? extends ItemLike> seed,
                          Supplier<BlockState> matureState, int groundType) {
        super(properties);
        this.seed = seed;
        this.matureState = matureState;
        this.groundType = groundType;
    }

    private boolean isGround(BlockState state) {
        return switch (this.groundType) {
            case 1 -> state.is(BlockTags.LOGS);
            case 2 -> state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM);
            case 3 -> state.is(Blocks.SNOW_BLOCK);
            case 4 -> state.is(BlockTags.SAND);
            default -> state.getBlock() instanceof FarmBlock;
        };
    }

    @Override
    public int getMaxAge() {
        return 2;
    }

    /**
     * 火把花式成熟：{@code CropBlock#growCrops}（随机刻与骨粉都走它）用本方法取下一年龄的
     * 方块状态，所以只要在这里返回花方块 / 成株的默认状态，作物长满时就整块替换掉。
     */
    @Override
    public BlockState getStateForAge(int age) {
        if (this.matureState != null && age >= this.getMaxAge()) {
            return this.matureState.get();
        }
        return super.getStateForAge(age);
    }

    /**
     * 非耕地档直接按 {@link #isGround} 判落脚方块（同可可直接判标签的做法），
     * 不走 {@code CropBlock} 那套「耕地 + 光照」检查。
     */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        if (this.groundType != 0) {
            return this.isGround(state);
        }
        return super.mayPlaceOn(state, level, pos);
    }

    /**
     * 野生成熟株的「野外落脚」放宽（第 72 批世界生成用）：
     * 按野外基质档给出对应地面 —— 耕地 / 原木作物长在草方块上，雪莲长在覆雪草方块或雪面，
     * 沙地作物本就认沙，人参长在菌丝上。<b>只有长成熟（age 达上限）的株才算</b>，
     * 手种的种子（age 0）仍然只能落在正式基质上，玩法不受影响。
     */
    private boolean wildGround(BlockState below) {
        return switch (this.groundType) {
            case 0, 1 -> below.is(Blocks.GRASS_BLOCK);
            case 2 -> below.is(Blocks.MYCELIUM);
            case 3 -> below.is(Blocks.SNOW_BLOCK)
                    || below.is(Blocks.SNOW)
                    || (below.is(Blocks.GRASS_BLOCK) && below.getValue(BlockStateProperties.SNOWY));
            case 4 -> below.is(BlockTags.SAND);
            default -> false;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (this.getAge(state) >= this.getMaxAge() && this.wildGround(level.getBlockState(pos.below()))) {
            return true;
        }
        if (this.groundType != 0) {
            return this.isGround(level.getBlockState(pos.below()));
        }
        return super.canSurvive(state, level, pos);
    }

    /**
     * 随机刻。
     *
     * <p>★ 原版 {@link CropBlock#randomTick} 的生长速度来自 {@code getGrowthSpeed}：它只认
     * <b>耕地</b>周围的三档湿润加成，别的基质一律按 1.0 算。我们的灵芝 / 人参 / 雪莲 / 肉苁蓉
     * 种在原木、灰化土、雪块、沙子上，等于只有基础速度的 1/4 —— 玩家实测就是「种下去不长」。</p>
     *
     * <p>所以非耕地这一档直接自己掷点：按<b>湿耕地同级</b>的速度（4.0）算，
     * 每次随机刻 1/7 概率长一级，与田里的作物体感一致。</p>
     */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.groundType == 0) {
            super.randomTick(state, level, pos, random);
            return;
        }
        if (!level.isAreaLoaded(pos, 1)) {
            return;
        }
        if (level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        int age = this.getAge(state);
        if (age >= this.getMaxAge()) {
            return;
        }
        if (random.nextInt((int) (25.0F / 4.0F) + 1) == 0) {
            level.setBlock(pos, this.getStateForAge(age + 1), 2);
        }
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return this.seed.get();
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return 1;
    }
}
