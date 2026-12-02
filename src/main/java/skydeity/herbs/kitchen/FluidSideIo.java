package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * 每台机器共用的「六面自动流体输入输出」（第 63 批）。
 *
 * <p>和 {@link MachineSideIo} 是同一套四档，只是搬的东西从物品换成流体：</p>
 * <ul>
 *   <li>{@link #MODE_OFF} 关闭：不拉不推，管道也灌不进、抽不出；</li>
 *   <li>{@link #MODE_INPUT} 自动输入：每 {@value #TRANSFER_INTERVAL} tick 从这一面外侧的流体容器<b>抽</b>进自己的箱；</li>
 *   <li>{@link #MODE_OUTPUT} 自动输出：把自己的流体<b>推</b>给这一面外侧的容器；</li>
 *   <li>{@link #MODE_IO} 输入输出：既抽也推。</li>
 * </ul>
 *
 * <p>★ 第 63 批的口径：<b>物品的六面配置和流体的六面配置是两套独立的数据</b>。砂锅以前是
 * 「物品能按面关，流体从哪一面都能灌」，现在流体也有自己的六面开关，两者互不影响
 * （侧配面板顶部多两个小页签切换）。</p>
 *
 * <p>出厂默认同样是六个面全关。</p>
 */
public final class FluidSideIo {

    public static final int MODE_OFF = 0;
    public static final int MODE_INPUT = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_IO = 3;
    public static final int MODE_COUNT = 4;

    /** 与物品那边同周期：每 tick（第 65 批：要最快）。 */
    public static final int TRANSFER_INTERVAL = 1;

    /**
     * 单次最多搬多少 mB：直接给 {@code Integer.MAX_VALUE}，
     * 实际搬多少由「自己箱里的量」和「对面剩余空间」取小的那个决定 —— 一次搬空。
     */
    private static final int CARRY = Integer.MAX_VALUE;

    private final IFluidHandler tank;
    private final Predicate<FluidStack> filter;

    /** 六个面的模式，下标 = {@link Direction#ordinal()}。 */
    private final byte[] modes = new byte[6];

    private int timer;

    /**
     * @param tank   机器自己的流体箱（必须是单箱，或多箱里只有第 0 箱）
     * @param filter 什么流体能进来（砂锅传 {@code c:water} 标签）
     */
    public FluidSideIo(IFluidHandler tank, Predicate<FluidStack> filter) {
        this.tank = tank;
        this.filter = filter;
    }

    // ------------------------------------------------------------------ 面模式

    public int getMode(@Nullable Direction face) {
        return face == null ? MODE_OFF : this.modes[face.ordinal()];
    }

    public void setMode(@Nullable Direction face, int mode) {
        if (face == null) {
            return;
        }
        this.modes[face.ordinal()] = (byte) Math.floorMod(mode, MODE_COUNT);
    }

    public void cycleMode(@Nullable Direction face) {
        setMode(face, getMode(face) + 1);
    }

    public static boolean isIntakeMode(int mode) {
        return mode == MODE_INPUT || mode == MODE_IO;
    }

    public static boolean isOutputMode(int mode) {
        return mode == MODE_OUTPUT || mode == MODE_IO;
    }

    // ------------------------------------------------------------------ 对外暴露

    /** 按面暴露给管道：关闭的面既灌不进也抽不出。 */
    public IFluidHandler view(@Nullable Direction face) {
        return new SideView(getMode(face));
    }

    private final class SideView implements IFluidHandler {

        private final int mode;

        private SideView(int mode) {
            this.mode = mode;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            // 关闭面照样给读数（第 68 批）：Jade / 悬停提示按命中面读能力，
            // 全关时读成空箱会让「明明满着」的砂锅显示成「空 10B」。
            // 灌 / 抽仍被 fill / drain 挡住，管道接上去也搬不动东西。
            return FluidSideIo.this.tank.getFluidInTank(0);
        }

        @Override
        public int getTankCapacity(int tank) {
            return FluidSideIo.this.tank.getTankCapacity(0);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return isIntakeMode(this.mode) && FluidSideIo.this.filter.test(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isIntakeMode(this.mode) || !FluidSideIo.this.filter.test(resource)) {
                return 0;
            }
            return FluidSideIo.this.tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!isOutputMode(this.mode)) {
                return FluidStack.EMPTY;
            }
            return FluidSideIo.this.tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!isOutputMode(this.mode)) {
                return FluidStack.EMPTY;
            }
            return FluidSideIo.this.tank.drain(maxDrain, action);
        }
    }

    // ------------------------------------------------------------------ 搬运

    /** 每 tick 调一次（内部按 {@link #TRANSFER_INTERVAL} 节流）。 */
    public void tick(Level level, BlockPos pos, BlockEntity owner) {
        if (++this.timer < TRANSFER_INTERVAL) {
            return;
        }
        this.timer = 0;
        pull(level, pos, owner);
        push(level, pos, owner);
    }

    private static boolean sameMachine(Level level, BlockPos pos, Direction dir, BlockEntity owner) {
        BlockEntity other = level.getBlockEntity(pos.relative(dir));
        return other != null && other.getType() == owner.getType();
    }

    /** 从「自动输入 / 输入输出」那几面外侧的流体容器里抽。 */
    private void pull(Level level, BlockPos pos, BlockEntity owner) {
        for (Direction dir : Direction.values()) {
            if (!isIntakeMode(this.modes[dir.ordinal()]) || sameMachine(level, pos, dir, owner)) {
                continue;
            }
            IFluidHandler other = level.getCapability(Capabilities.FluidHandler.BLOCK,
                    pos.relative(dir), dir.getOpposite());
            if (other == null || other == this.tank) {
                continue;
            }
            for (int slot = 0; slot < other.getTanks(); slot++) {
                FluidStack available = other.getFluidInTank(slot);
                if (available.isEmpty() || !this.filter.test(available)) {
                    continue;
                }
                FluidStack want = available.copyWithAmount(Math.min(CARRY, available.getAmount()));
                FluidStack drained = other.drain(want, IFluidHandler.FluidAction.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }
                int filled = this.tank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                if (filled < drained.getAmount()) {
                    // 装不下的还回去，别吞
                    other.fill(drained.copyWithAmount(drained.getAmount() - filled),
                            IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    /** 把自己的流体推给「自动输出 / 输入输出」那几面的相邻容器。 */
    private void push(Level level, BlockPos pos, BlockEntity owner) {
        for (Direction dir : Direction.values()) {
            if (!isOutputMode(this.modes[dir.ordinal()]) || sameMachine(level, pos, dir, owner)) {
                continue;
            }
            IFluidHandler other = level.getCapability(Capabilities.FluidHandler.BLOCK,
                    pos.relative(dir), dir.getOpposite());
            if (other == null || other == this.tank) {
                continue;
            }
            FluidStack current = this.tank.getFluidInTank(0);
            if (current.isEmpty() || !this.filter.test(current)) {
                continue;
            }
            FluidStack want = current.copyWithAmount(Math.min(CARRY, current.getAmount()));
            FluidStack drained = this.tank.drain(want, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                continue;
            }
            int filled = other.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            if (filled < drained.getAmount()) {
                this.tank.fill(drained.copyWithAmount(drained.getAmount() - filled),
                        IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    // ------------------------------------------------------------------ 存档

    public void save(CompoundTag tag, String key) {
        tag.putByteArray(key, this.modes.clone());
    }

    public void load(CompoundTag tag, String key) {
        byte[] saved = tag.getByteArray(key);
        if (saved.length == 6) {
            System.arraycopy(saved, 0, this.modes, 0, 6);
            for (int i = 0; i < 6; i++) {
                this.modes[i] = (byte) Math.floorMod(this.modes[i], MODE_COUNT);
            }
        }
    }
}
