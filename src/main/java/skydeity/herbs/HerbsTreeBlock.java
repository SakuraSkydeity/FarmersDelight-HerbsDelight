package skydeity.herbs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 木本作物（枸杞）—— <b>一格</b>高的小灌木，3 个阶段（第 18 批从两格高改回一格）。
 *
 * <ul>
 *   <li>{@code age 0} 幼苗 → {@code age 1} 成株 → {@code age 2} 结果（红果）；</li>
 *   <li>只能种在 {@code #minecraft:sand} 上（耐旱耐盐碱）；</li>
 *   <li>随机刻 1/7、骨粉一次一级；</li>
 *   <li>打掉按战利品表结算：成熟（age=2）掉 2 果 + 1 种子。</li>
 * </ul>
 *
 * <p>贴图沿用水果乐事柠檬树那一套（改名搬入的 {@code goji_tree_*}），
 * 但模型只取「一格装得下」的那几个：树冠与树干整体压到同一格内，
 * 保证红果（{@code goji_tree_fruits_*}）在方块表面上看得见。</p>
 */
public class HerbsTreeBlock extends BushBlock implements BonemealableBlock {

    public static final MapCodec<HerbsTreeBlock> CODEC = simpleCodec(HerbsTreeBlock::new);

    /** 阶段 0..2：幼苗 / 成株 / 结果。 */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final int MAX_AGE = 2;

    public HerbsTreeBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** 只能种在沙子上（含红沙）。 */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.SAND);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.mayPlaceOn(level.getBlockState(pos.below()), level, pos);
    }

    public int getAge(BlockState state) {
        return state.getValue(AGE);
    }

    public BlockState getStateForAge(int age) {
        return defaultBlockState().setValue(AGE, Math.min(MAX_AGE, age));
    }

    // ------------------------------------------------------------------ 成长

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1)) {
            return;
        }
        if (level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        int age = state.getValue(AGE);
        if (age >= MAX_AGE) {
            return;
        }
        if (random.nextInt(7) == 0) {
            level.setBlock(pos, getStateForAge(age + 1), 2);
        }
    }

    // ------------------------------------------------------------------ 右键收获

    /**
     * 成熟时空手右键摘果：掉 1~3 颗枸杞，然后<b>退回第二形态</b>（age 1），
     * 过一段时间自己再长回结果态。
     *
     * <p>左键打掉（挖掘）不再掉果实 —— 战利品表里只剩种子，果实只能靠手摘。</p>
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < MAX_AGE) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (!level.isClientSide) {
            int count = 1 + level.random.nextInt(3);
            popResource(level, pos, new ItemStack(HerbsItems.GOJI.get(), count));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            level.setBlock(pos, state.setValue(AGE, 1), 2);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------ 骨粉

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, getStateForAge(state.getValue(AGE) + 1), 2);
    }
}
