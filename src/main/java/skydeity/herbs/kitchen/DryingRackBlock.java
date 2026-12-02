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
 * 玄枢晒网（{@code xuanshu_drying_rack}）—— 一座<b>古雕花晒架</b>（第 56 批照「金色雕花箱」重做）：
 * 鎏金铜柱 + 回纹横枨 + 四面斜格镂空雕花板，束腰一道绞绳箍、四面各压一枚方回纹结心，
 * 顶框四角外挑角件，框里绷一张深蓝斜格网，东西摊在网上晒。
 *
 * <p>雕花板和顶网是带洞的贴图，所以方块注册成 {@code noOcclusion} 并走 <b>cutout</b> 渲染层
 * （在 {@code HerbsClientEvents} 里登记），否则透明像素会被画成黑块。</p>
 *
 * <p>右键开界面：2 行 × 3 列 → 粉色符文箭头 → 产物格，与石臼同一个容器。</p>
 */
public class DryingRackBlock extends BaseEntityBlock {

    public static final MapCodec<DryingRackBlock> CODEC = simpleCodec(DryingRackBlock::new);

    /**
     * 碰撞箱（第 56 批随模型重做）：四根柱子 / 底座横枨 / 四面镂空雕花板 / 束腰绳箍 / 顶框 / 四角角件。
     * 只包「实体」的部分，雕花板的格子洞和顶网不算 —— 反正板面本身就是一整块碰撞。
     */
    private static final VoxelShape SHAPE = Shapes.or(
            // 四根柱子
            Block.box(1.0D, 0.0D, 1.0D, 3.0D, 10.0D, 3.0D),
            Block.box(13.0D, 0.0D, 1.0D, 15.0D, 10.0D, 3.0D),
            Block.box(1.0D, 0.0D, 13.0D, 3.0D, 10.0D, 15.0D),
            Block.box(13.0D, 0.0D, 13.0D, 15.0D, 10.0D, 15.0D),
            // 底座横枨（3 像素高）
            Block.box(1.0D, 0.0D, 1.0D, 15.0D, 3.0D, 3.0D),
            Block.box(1.0D, 0.0D, 13.0D, 15.0D, 3.0D, 15.0D),
            Block.box(1.0D, 0.0D, 3.0D, 3.0D, 3.0D, 13.0D),
            Block.box(13.0D, 0.0D, 3.0D, 15.0D, 3.0D, 13.0D),
            // 四面镂空雕花板（1 像素厚）
            Block.box(3.0D, 3.0D, 1.0D, 13.0D, 10.0D, 2.0D),
            Block.box(3.0D, 3.0D, 14.0D, 13.0D, 10.0D, 15.0D),
            Block.box(1.0D, 3.0D, 3.0D, 2.0D, 10.0D, 13.0D),
            Block.box(14.0D, 3.0D, 3.0D, 15.0D, 10.0D, 13.0D),
            // 束腰绳箍（外挑到方块边）
            Block.box(0.0D, 5.0D, 0.0D, 16.0D, 7.0D, 1.0D),
            Block.box(0.0D, 5.0D, 15.0D, 16.0D, 7.0D, 16.0D),
            Block.box(0.0D, 5.0D, 1.0D, 1.0D, 7.0D, 15.0D),
            Block.box(15.0D, 5.0D, 1.0D, 16.0D, 7.0D, 15.0D),
            // 顶框（10 → 13）
            Block.box(1.0D, 10.0D, 1.0D, 15.0D, 13.0D, 3.0D),
            Block.box(1.0D, 10.0D, 13.0D, 15.0D, 13.0D, 15.0D),
            Block.box(1.0D, 10.0D, 3.0D, 3.0D, 13.0D, 13.0D),
            Block.box(13.0D, 10.0D, 3.0D, 15.0D, 13.0D, 13.0D),
            // 四角角件（外挑 1 像素、上面高 1 像素）
            Block.box(0.0D, 10.0D, 0.0D, 4.0D, 14.0D, 4.0D),
            Block.box(12.0D, 10.0D, 0.0D, 16.0D, 14.0D, 4.0D),
            Block.box(0.0D, 10.0D, 12.0D, 4.0D, 14.0D, 16.0D),
            Block.box(12.0D, 10.0D, 12.0D, 16.0D, 14.0D, 16.0D),
            // 顶网（与枨顶齐平）
            Block.box(3.0D, 12.0D, 3.0D, 13.0D, 13.0D, 13.0D));

    public DryingRackBlock(BlockBehaviour.Properties properties) {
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
        return new DryingRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, HerbsBlockEntities.DRYING_RACK.get(), ProcessingBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof DryingRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(rack, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof DryingRackBlockEntity rack) {
                rack.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
