package skydeity.herbs.kitchen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.StoveBlock;

import javax.annotation.Nullable;

/**
 * 玄枢炉灶（第 3 批）—— 农夫乐事炉灶的同款玩法：点火 / 熄火、顶面摆六样食物、
 * 用营火配方烤熟、踩在烧着的面上会烫脚。
 *
 * <p>本类只把方块实体与 ticker 换到自己的类型。作为<b>热源</b>这件事不在代码里，
 * 而是把它写进 {@code data/farmersdelight/tags/block/heat_sources.json} ——
 * 厨锅的 {@code HeatableBlockEntity} 认标签，且炉灶有 {@code lit} 属性，
 * 只有点着了才供热，熄了就断。</p>
 */
public class XuanShuStoveBlock extends StoveBlock {

    public static final MapCodec<StoveBlock> CODEC = simpleCodec(XuanShuStoveBlock::new);

    public XuanShuStoveBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<StoveBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new XuanShuStoveBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> blockEntityType) {
        if (level.isClientSide && state.getValue(LIT)) {
            return createTickerHelper(blockEntityType, HerbsBlockEntities.STOVE.get(),
                    XuanShuStoveBlockEntity::particleTick);
        }
        return createStoveTicker(level, blockEntityType, HerbsBlockEntities.STOVE.get());
    }
}
