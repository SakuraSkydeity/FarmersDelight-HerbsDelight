package skydeity.herbs.kitchen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 中药储物柜（{@code herb_cabinet}，第 62 批）—— 一只<b>紫檀双开门药柜</b>。
 *
 * <h2>能装什么</h2>
 * <p>{@link HerbCabinetFilter}：22 味药材本体 + 20 件炮制品（生的 / 晒过的都算）+ 中药杯。
 * 类型数量<b>不设上限</b>（存多少种就长多少条记录），每种最多 {@value HerbCabinetStorage#MAX_PER_TYPE} 个。</p>
 *
 * <h2>界面</h2>
 * <p>右键开 8 列 × 6 行 = 48 格一页的柜面，条目多了用底下两枚箭头翻页。
 * 格子里画的是<b>真实存量</b>（65536 会缩写成 {@code 65k}），鼠标移上去的提示里写精确值。</p>
 *
 * <h2>掉落</h2>
 * <p>玩家破坏时把<b>整个柜子连内容一起</b>装进掉落物（{@code minecraft:block_entity_data} 组件），
 * 重新放下东西还在 —— 65536 × N 个物品散一地会直接把客户端卡死，所以不走「一件件弹出来」。
 * 代价是：<b>被爆炸炸掉 / 被活塞推掉时内容会丢</b>（那两条路拿不到方块实体，也就无法打包）。</p>
 */
public class HerbCabinetBlock extends BaseEntityBlock {

    public static final MapCodec<HerbCabinetBlock> CODEC = simpleCodec(HerbCabinetBlock::new);

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D);

    public HerbCabinetBlock(Properties properties) {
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /**
     * ★ 必须显式返回 MODEL：{@code BaseEntityBlock} 的默认实现是 {@code INVISIBLE}
     * （基类要把渲染交给方块实体），不覆盖的话方块放下去什么都看不见（第 65 批修）。
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HerbCabinetBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, HerbsBlockEntities.HERB_CABINET.get(),
                (lvl, pos, st, be) -> ((HerbCabinetBlockEntity) be).tick(lvl, pos));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof HerbCabinetBlockEntity cabinet)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            MenuProvider provider = new SimpleMenuProvider(
                    (id, inventory, p) -> new HerbCabinetMenu(id, inventory, cabinet),
                    Component.translatable("container." + skydeity.herbs.SkydeityHerbs.MODID + ".herb_cabinet"));
            // 把坐标带过去：客户端要凭它找回自己的方块实体
            serverPlayer.openMenu(provider, buffer -> buffer.writeBlockPos(pos));
        }
        level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        // 不调 super：super 走战利品表只会掉一个空柜子，内容全丢
        if (level.isClientSide || player.isCreative()) {
            return;
        }
        ItemStack drop = new ItemStack(this);
        if (blockEntity instanceof HerbCabinetBlockEntity cabinet && !cabinet.storage().isEmpty()) {
            CompoundTag data = cabinet.saveWithoutMetadata(level.registryAccess());
            drop.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(data));
        }
        Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, drop);
    }
}
