package skydeity.herbs.kitchen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.CookingPotBlock;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import javax.annotation.Nullable;

/**
 * 玄枢厨锅（第 3 批）—— 农夫乐事 {@code farmersdelight:cooking_pot} 的同款玩法，换个壳。
 *
 * <p>形状、水淹、托盘支撑、比较器信号、拆掉时把肚子里的东西撒出来、煮开时的咕嘟声，
 * 全部继承 {@link CookingPotBlock}；本类只换方块实体与 ticker 指向自己的类型。</p>
 *
 * <p>热源口径与农夫乐事完全一致：<b>正下方必须是 {@code farmersdelight:heat_sources}</b>
 * （火 / 营火 / 岩浆块 / 农夫乐事炉灶 / 我们的玄枢炉灶），隔一层 {@code heat_conductors} 也算。</p>
 */
public class XuanShuCookingPotBlock extends CookingPotBlock {

    public static final MapCodec<XuanShuCookingPotBlock> CODEC = simpleCodec(XuanShuCookingPotBlock::new);

    public XuanShuCookingPotBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new XuanShuCookingPotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> blockEntityType) {
        if (level.isClientSide) {
            return createTickerHelper(blockEntityType, HerbsBlockEntities.COOKING_POT.get(),
                    CookingPotBlockEntity::animationTick);
        }
        return createTickerHelper(blockEntityType, HerbsBlockEntities.COOKING_POT.get(),
                XuanShuCookingPotBlockEntity::cookingTick);
    }
}
