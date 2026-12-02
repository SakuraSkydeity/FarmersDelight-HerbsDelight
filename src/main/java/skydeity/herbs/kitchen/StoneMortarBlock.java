package skydeity.herbs.kitchen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 石臼（{@code stone_mortar}）—— 第 59 批改成<b>研钵 + 研杵</b>：圈足 → 鎏金装饰带 → 素铜上腹 →
 * 外挑的鎏金厚沿，膛里是金色内壁与研磨底；研杵（鎏金雕花杵头 + 漆木柄）绕 z 轴斜 45° 插在钵里。
 * 杵只往东西方向倒，南北对称，所以方块不需要朝向。
 *
 * <p>右键开界面：2 行 × 3 列进料 → 粉色符文箭头 → 产物格，见 {@link ProcessingMenu}。</p>
 */
public class StoneMortarBlock extends BaseEntityBlock {

    public static final MapCodec<StoneMortarBlock> CODEC = simpleCodec(StoneMortarBlock::new);

    /** 碰撞箱（第 59 批随模型重做）：圈足 → 下腹 → 上腹 → 厚沿，外加斜插的研杵（全部落在方块内）。 */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4.0D, 0.0D, 4.0D, 12.0D, 1.5D, 12.0D),       // 圈足
            Block.box(2.5D, 1.5D, 2.5D, 13.5D, 5.0D, 13.5D),       // 下腹（装饰带）
            Block.box(2.0D, 5.0D, 2.0D, 14.0D, 9.0D, 14.0D),       // 上腹
            Block.box(1.0D, 9.0D, 1.0D, 15.0D, 11.0D, 15.0D),      // 厚沿
            Block.box(5.9D, 7.2D, 5.9D, 9.1D, 9.6D, 9.1D),        // 杵头（泡在钵里）
            Block.box(7.5D, 9.6D, 6.1D, 14.0D, 15.9D, 8.9D));     // 杵柄 + 末端（斜着的外包框）

    public StoneMortarBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoneMortarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, HerbsBlockEntities.STONE_MORTAR.get(), ProcessingBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof StoneMortarBlockEntity mortar)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(mortar, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof StoneMortarBlockEntity mortar) {
                mortar.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
