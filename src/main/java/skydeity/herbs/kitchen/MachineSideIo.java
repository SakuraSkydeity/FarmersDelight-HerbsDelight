package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;

/**
 * 每台机器共用的「六面自动输入输出」—— 照玄枢学「玄枢炎炉」那套搬过来的（第 50 批）。
 *
 * <h2>面模式</h2>
 * <p>六个面各自一档，和炎炉一样的四档循环：</p>
 * <ul>
 *   <li>{@link #MODE_OFF} 关闭：不拉不推，管道也塞不进来、抽不出去；</li>
 *   <li>{@link #MODE_INPUT} 自动输入：每 {@value #TRANSFER_INTERVAL} tick 从这一面外侧的容器<b>拉</b>东西；</li>
 *   <li>{@link #MODE_OUTPUT} 自动输出：把产物<b>推</b>给这一面外侧的容器；</li>
 *   <li>{@link #MODE_IO} 输入输出：既拉也推。</li>
 * </ul>
 *
 * <p>出厂默认（第 58 批改）：<b>六个面全部关闭</b> —— 装上去就是一台普通机器，
 * 要自动化得自己点开左缘页签逐面打开，免得玩家没注意就被莫名其妙地抽走 / 塞进东西。</p>
 *
 * <h2>为什么要传两个 handler</h2>
 * <p>每台机器的「进料」和「出料」本来就有各自的视图（农夫乐事的厨锅是
 * {@code CookingPotItemHandler}，砂锅是 {@code RangedItemHandler} 切出来的一段）。
 * 这里只管「按面决定允不允许塞 / 抽」，具体的槽位规则仍由那两个视图把关，
 * 所以机器本身的限制（药格只收药材、一格一个、产物格只出不进）一条都不会被绕过。</p>
 */
public final class MachineSideIo {

    public static final int MODE_OFF = 0;
    public static final int MODE_INPUT = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_IO = 3;
    public static final int MODE_COUNT = 4;

    /**
     * 自动搬运周期（tick）。第 65 批用户口径「最快」：<b>每 tick 都搬</b>，
     * 不再等 5 tick —— 有东西要传就立刻传。
     */
    public static final int TRANSFER_INTERVAL = 1;

    /** 单次每格最多搬多少。{@code ItemStack} 的绝对上限是 99，就取 99（原来 64）。 */
    private static final int CARRY = 99;

    /** 同一格连续搬几趟：大堆一次搬空，最多 4 × 99。 */
    private static final int PASSES = 4;

    /**
     * 一台机器一次最多扫多少个槽。
     *
     * <p>柜子可能有几百上千种药材，每 tick 从上到下全扫会拖慢服务器；
     * 4096 已经远超正常仓管的种类数，真到上限也只是分几 tick 搬完。</p>
     */
    private static final int MAX_SCAN = 4096;

    private final IItemHandler input;
    private final IItemHandler output;

    /** 六个面的模式，下标 = {@link Direction#ordinal()}。 */
    private final byte[] modes = new byte[6];

    private int timer;

    public MachineSideIo(IItemHandler input, IItemHandler output) {
        this.input = input;
        this.output = output;
        // 六面默认全关（数组初值就是 MODE_OFF）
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

    /** 循环切换：关闭 → 输入 → 输出 → 输入输出。 */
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

    /**
     * 给能力系统用的按面视图：塞只进「进料段」、抽只从「出料段」。
     *
     * <p>{@code face == null}（扳手 / 无面访问）按关闭处理，与炎炉一致。</p>
     */
    public IItemHandler view(@Nullable Direction face) {
        return new SideView(getMode(face));
    }

    private final class SideView implements IItemHandler {

        private final int mode;

        private SideView(int mode) {
            this.mode = mode;
        }

        /** 柜子那种「进料和出料是同一段」的机器：只算一份槽位，别让外部看到两倍。 */
        private boolean shared() {
            return input == output;
        }

        @Override
        public int getSlots() {
            return shared() ? input.getSlots() : input.getSlots() + output.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            int in = input.getSlots();
            if (slot < 0) {
                return ItemStack.EMPTY;
            }
            if (shared()) {
                return slot < in ? input.getStackInSlot(slot) : ItemStack.EMPTY;
            }
            return slot < in ? input.getStackInSlot(slot) : output.getStackInSlot(slot - in);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int in = input.getSlots();
            if (!isIntakeMode(this.mode) || slot < 0 || slot >= in) {
                return stack;
            }
            return input.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int in = input.getSlots();
            if (!isOutputMode(this.mode) || slot < 0) {
                return ItemStack.EMPTY;
            }
            if (shared()) {
                return slot < in ? output.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            return slot < in ? ItemStack.EMPTY : output.extractItem(slot - in, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            int in = input.getSlots();
            if (slot < 0) {
                return 0;
            }
            if (shared()) {
                return slot < in ? input.getSlotLimit(slot) : 0;
            }
            return slot < in ? input.getSlotLimit(slot) : output.getSlotLimit(slot - in);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isIntakeMode(this.mode) && slot >= 0 && slot < input.getSlots()
                    && input.isItemValid(slot, stack);
        }
    }

    // ------------------------------------------------------------------ 搬运

    /** 每 tick 调一次（内部按 {@link #TRANSFER_INTERVAL} 节流）。 */
    public void tick(Level level, BlockPos pos, net.minecraft.world.level.block.entity.BlockEntity owner) {
        if (++this.timer < TRANSFER_INTERVAL) {
            return;
        }
        this.timer = 0;
        pull(level, pos, owner);
        push(level, pos, owner);
    }

    /** 同类机器紧贴在一起时不互相搬 —— 否则 A 的产物会被 B 拉走再推回来，来回打架。 */
    private static boolean sameMachine(Level level, BlockPos pos, Direction dir,
                                       net.minecraft.world.level.block.entity.BlockEntity owner) {
        return level.getBlockEntity(pos.relative(dir)) != null
                && level.getBlockEntity(pos.relative(dir)).getType() == owner.getType();
    }

    /** 从「自动输入 / 输入输出」那几面外侧的容器里拉东西。 */
    private void pull(Level level, BlockPos pos, net.minecraft.world.level.block.entity.BlockEntity owner) {
        for (Direction dir : Direction.values()) {
            if (!isIntakeMode(this.modes[dir.ordinal()]) || sameMachine(level, pos, dir, owner)) {
                continue;
            }
            IItemHandler other = level.getCapability(Capabilities.ItemHandler.BLOCK,
                    pos.relative(dir), dir.getOpposite());
            if (other == null || other == this.input || other == this.output) {
                continue;
            }
            for (int slot = 0; slot < other.getSlots() && slot < MAX_SCAN; slot++) {
                for (int pass = 0; pass < PASSES; pass++) {
                    ItemStack stack = other.getStackInSlot(slot);
                    if (stack.isEmpty()) {
                        break;
                    }
                    ItemStack moved = other.extractItem(slot, Math.min(CARRY, stack.getCount()), false);
                    if (moved.isEmpty()) {
                        break;
                    }
                    ItemStack left = insertIntoInput(moved);
                    if (!left.isEmpty()) {
                        // 塞不进去就还回去，别吞了玩家的东西
                        other.insertItem(slot, left, false);
                        break;
                    }
                }
            }
        }
    }

    /** 把产物推给「自动输出 / 输入输出」那几面的相邻容器。 */
    private void push(Level level, BlockPos pos, net.minecraft.world.level.block.entity.BlockEntity owner) {
        for (Direction dir : Direction.values()) {
            if (!isOutputMode(this.modes[dir.ordinal()]) || sameMachine(level, pos, dir, owner)) {
                continue;
            }
            IItemHandler other = level.getCapability(Capabilities.ItemHandler.BLOCK,
                    pos.relative(dir), dir.getOpposite());
            if (other == null || other == this.input || other == this.output) {
                continue;
            }
            for (int slot = 0; slot < output.getSlots() && slot < MAX_SCAN; slot++) {
                for (int pass = 0; pass < PASSES; pass++) {
                    ItemStack stack = output.getStackInSlot(slot);
                    if (stack.isEmpty()) {
                        break;
                    }
                    ItemStack moving = output.extractItem(slot, Math.min(CARRY, stack.getCount()), true);
                    if (moving.isEmpty()) {
                        break;
                    }
                    ItemStack left = insertInto(other, moving);
                    if (left.getCount() == moving.getCount()) {
                        break;                    // 对面一件都塞不下，跳过这一格
                    }
                    output.extractItem(slot, moving.getCount() - left.getCount(), false);
                    if (!left.isEmpty()) {
                        break;                    // 对面塞不下更多了
                    }
                }
            }
        }
    }

    /** 往自己的进料段里塞，返回塞不下的那部分。 */
    private ItemStack insertIntoInput(ItemStack stack) {
        ItemStack rest = stack;
        for (int slot = 0; slot < input.getSlots() && !rest.isEmpty(); slot++) {
            rest = input.insertItem(slot, rest, false);
        }
        return rest;
    }

    /** 往别人的容器里塞，返回塞不下的那部分。 */
    private static ItemStack insertInto(IItemHandler handler, ItemStack stack) {
        ItemStack rest = stack;
        for (int slot = 0; slot < handler.getSlots() && !rest.isEmpty(); slot++) {
            rest = handler.insertItem(slot, rest, false);
        }
        return rest;
    }

    // ------------------------------------------------------------------ 侧配面板要用的

    /**
     * 某一面外侧挨着的方块注册 id（0 = 空气）—— 面板在格子里画的那个图标。
     *
     * <p>客户端直接读本地世界就行（方块状态是同步过来的），不用为它单独开数据槽。</p>
     */
    public static int neighbourBlockId(Level level, BlockPos pos, Direction face) {
        if (level == null) {
            return 0;
        }
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(
                level.getBlockState(pos.relative(face)).getBlock());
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
