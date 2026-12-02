package skydeity.herbs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 灌木类作物（紫苏）—— <b>一格高、5 个阶段</b>，照水果乐事的蓝莓灌木做。
 *
 * <ul>
 *   <li>{@code age 0/1} 幼苗（同一模型）、{@code 2} 成株、{@code 3} 开花、{@code 4} 结果；</li>
 *   <li>种在<b>耕地</b>上；随机刻 1/7、骨粉一次一级；</li>
 *   <li>成熟（age 4）后空手右键摘叶 → 掉 1~2 份紫苏，退回 <b>age 2</b>，再长回开花/结果；</li>
 *   <li>左键打掉按战利品表结算（成熟掉产物 + 1 种子）。</li>
 * </ul>
 */
public class HerbsBushBlock extends BushBlock implements BonemealableBlock {

    public static final MapCodec<HerbsBushBlock> CODEC = simpleCodec(HerbsBushBlock::new);

    /** 阶段 0..4：幼苗 / 幼苗 / 成株 / 开花 / 结果。 */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_4;
    public static final int MAX_AGE = 4;

    /** 摘完之后退回的阶段。 */
    private static final int HARVEST_AGE = 2;

    public HerbsBushBlock(Properties properties) {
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

    /** 只种在耕地上（和普通作物一致）。 */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlock() instanceof FarmBlock;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.mayPlaceOn(level.getBlockState(pos.below()), level, pos);
    }

    // ------------------------------------------------------------------ 成长

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1) || level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        int age = state.getValue(AGE);
        if (age >= MAX_AGE) {
            return;
        }
        if (random.nextInt(7) == 0) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        }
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
        level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1)), 2);
    }

    // ------------------------------------------------------------------ 右键采收

    /** 成熟时空手右键：掉 1~2 份紫苏，退回成株阶段继续长。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < MAX_AGE) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (!level.isClientSide) {
            int count = 1 + level.random.nextInt(2);
            popResource(level, pos, new ItemStack(HerbsItems.ZISU.get(), count));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.3F);
            level.setBlock(pos, state.setValue(AGE, HARVEST_AGE), 2);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
