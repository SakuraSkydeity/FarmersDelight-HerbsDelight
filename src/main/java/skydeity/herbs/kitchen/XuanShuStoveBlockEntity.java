package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import vectorwing.farmersdelight.common.block.AbstractStoveBlock;
import vectorwing.farmersdelight.common.block.entity.AbstractStoveBlockEntity;

/**
 * 玄枢炉灶的方块实体（第 3 批）。
 *
 * <p>烤制逻辑整块复用农夫乐事的 {@link AbstractStoveBlockEntity}：六个槽位、每个槽位各自
 * 按 {@code minecraft:campfire_cooking} 计时、烤好原地换成产物、顶面被挡住就不收新食物。
 * 这里只补三样农夫乐事写在它自己子类里的东西：槽位数、六格的摆放坐标、冒烟粒子。</p>
 */
public class XuanShuStoveBlockEntity extends AbstractStoveBlockEntity {

    /** 六格错落摆放的偏移（与农夫乐事炉灶一致，两份三列）。 */
    private static final float X_OFFSET = 0.3F;
    private static final float Y_OFFSET = 0.2F;
    private static final Vec2[] OFFSETS = {
            new Vec2(X_OFFSET, Y_OFFSET),
            new Vec2(0.0F, Y_OFFSET),
            new Vec2(-X_OFFSET, Y_OFFSET),
            new Vec2(X_OFFSET, -Y_OFFSET),
            new Vec2(0.0F, -Y_OFFSET),
            new Vec2(-X_OFFSET, -Y_OFFSET),
    };

    public XuanShuStoveBlockEntity(BlockPos pos, BlockState state) {
        super(HerbsBlockEntities.STOVE.get(), pos, state, RecipeType.CAMPFIRE_COOKING);
    }

    @Override
    protected int getInventorySlotCount() {
        return 6;
    }

    @Override
    public Vec2 getStoveItemOffset(int index) {
        return OFFSETS[index];
    }

    /** 客户端 tick：有东西在烤就冒几缕烟（原版营火那股）。 */
    public static void particleTick(Level level, BlockPos pos, BlockState state, XuanShuStoveBlockEntity stove) {
        if (stove.isEmpty()) return;
        stove.addSmokeParticles();
    }

    private void addSmokeParticles() {
        var items = this.getItems();
        for (int i = 0; i < items.getSlots(); ++i) {
            if (items.getStackInSlot(i).isEmpty()) continue;
            if (this.level == null || this.level.random.nextFloat() >= 0.2F) continue;

            Vec2 itemOffset = this.getStoveItemOffset(i);
            var direction = this.getBlockState().getValue(AbstractStoveBlock.FACING);
            if (direction.get2DDataValue() % 2 != 0) {
                itemOffset = new Vec2(itemOffset.y, itemOffset.x);
            }

            double x = (this.worldPosition.getX() + 0.5D) - (direction.getStepX() * itemOffset.x)
                    + (direction.getClockWise().getStepX() * itemOffset.x);
            double y = this.worldPosition.getY() + 1.0D;
            double z = (this.worldPosition.getZ() + 0.5D) - (direction.getStepZ() * itemOffset.y)
                    + (direction.getClockWise().getStepZ() * itemOffset.y);

            for (int k = 0; k < 3; ++k) {
                this.level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 5.0E-4D, 0.0D);
            }
        }
    }
}
