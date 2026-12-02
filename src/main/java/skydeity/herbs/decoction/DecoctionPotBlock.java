package skydeity.herbs.decoction;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import skydeity.herbs.kitchen.HerbsBlockEntities;

import javax.annotation.Nullable;

/**
 * 玄枢药砂锅 —— 现实里熬中药那口带盖的陶砂锅。
 *
 * <p>玩法：三行两列（界面里 2 行 × 3 列）一共 <b>6 个药格</b>，把药材丢进去、
 * <b>正下方放一口点着的玄枢炉灶</b>，就会慢慢熬出一杯 {@link HerbalCupItem}。
 * 没有配方表 —— 放什么就得什么，见 {@link HerbBrewing}。</p>
 *
 * <p>只认玄枢炉灶这一点与厨锅保持一致（营火 / 岩浆块 / 火把一律不算），
 * 免得两件厨房设备的口径对不上。</p>
 */
public class DecoctionPotBlock extends BaseEntityBlock {

    public static final MapCodec<DecoctionPotBlock> CODEC = simpleCodec(DecoctionPotBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /**
     * 碰撞箱 / 选中框，与模型逐块对齐：锅身 / 口沿 / 盖 / 盖钮 / 两只提耳。
     *
     * <p>★ 提耳是**唯一不随旋转对称**的部分：模型按 {@link #FACING} 绕 Y 轴转，
     * 朝向为东 / 西时提耳会跑到南北两侧。所以这里备两套形状 —— 不跟着转的话，
     * 黑色选中框会和看到的锅对不上（提耳那两疙瘩框在空处）。</p>
     *
     * <p>两套形状的换算方式与 blockstate 的 {@code y} 旋转一致：
     * {@code y=90} 把模型坐标 {@code (x, z)} 映射成 {@code (16-z, x)}，
     * 也就是原先的「东西两耳」变成「南北两耳」。</p>
     */
    private static final VoxelShape EARS_ON_X = Shapes.or(
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 9.0D, 14.0D),      // 锅身
            Block.box(1.0D, 9.0D, 1.0D, 15.0D, 11.0D, 15.0D),     // 口沿
            Block.box(2.0D, 11.0D, 2.0D, 14.0D, 13.0D, 14.0D),    // 锅盖
            Block.box(7.0D, 13.0D, 7.0D, 9.0D, 15.0D, 9.0D),      // 盖钮
            Block.box(0.0D, 6.0D, 5.0D, 2.0D, 9.0D, 11.0D),       // 西耳
            Block.box(14.0D, 6.0D, 5.0D, 16.0D, 9.0D, 11.0D));    // 东耳

    /** 朝向为东 / 西时：提耳在南、北两侧（x 5..11，z 0..2 与 14..16）。 */
    private static final VoxelShape EARS_ON_Z = Shapes.or(
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 9.0D, 14.0D),      // 锅身
            Block.box(1.0D, 9.0D, 1.0D, 15.0D, 11.0D, 15.0D),     // 口沿
            Block.box(2.0D, 11.0D, 2.0D, 14.0D, 13.0D, 14.0D),    // 锅盖
            Block.box(7.0D, 13.0D, 7.0D, 9.0D, 15.0D, 9.0D),      // 盖钮
            Block.box(5.0D, 6.0D, 0.0D, 11.0D, 9.0D, 2.0D),       // 北耳
            Block.box(5.0D, 6.0D, 14.0D, 11.0D, 9.0D, 16.0D));    // 南耳

    public DecoctionPotBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // 提耳跟着模型转：东西朝向时提耳在南北，选中框与碰撞箱也要跟着换一套
        Direction facing = state.getValue(FACING);
        return facing == Direction.EAST || facing == Direction.WEST ? EARS_ON_Z : EARS_ON_X;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DecoctionPotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, HerbsBlockEntities.DECOCTION_POT.get(),
                DecoctionPotBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof DecoctionPotBlockEntity pot)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                            (id, inventory, p) -> new DecoctionPotMenu(id, inventory, pot, pot.getData()),
                            pot.getDisplayName()),
                    buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 拆掉时把锅里剩下的药材撒出来（熬好的杯子也一样）。 */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof DecoctionPotBlockEntity pot) {
                pot.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
