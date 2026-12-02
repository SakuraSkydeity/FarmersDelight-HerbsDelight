package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 石臼 / 玄枢晒网共用的「六格进料 → 产物」方块实体（第 49 批）。
 *
 * <p>两台机器的差别只有三处：<b>标题</b>、<b>配方表</b>、<b>模型</b>。
 * 逻辑完全一致，所以抽成这个基类，子类各写 10 行就够：</p>
 *
 * <h2>流程</h2>
 * <ol>
 *   <li>六个进料格子里「有东西的格子」与配方表里的某一条逐一对上（{@link ProcessingRecipe#matches}）；</li>
 *   <li>产物格能放下 → 箭头开始走（数据槽 0 / 1 给界面画进度）；</li>
 *   <li>走满 → 每个有货的格子扣 1 个、产物进产物格，进度归零。</li>
 * </ol>
 *
 * <p>摆法一变（加料 / 拿料 / 换料）进度就清零 —— 用「格子内容签名」比对，和砂锅同一个做法。
 * 产物格被占时<b>原地停住</b>，不吞材料。</p>
 */
public abstract class ProcessingBlockEntity extends BlockEntity implements MenuProvider {

    public static final int COLUMNS = 3;
    public static final int ROWS = 2;
    public static final int INPUT_SLOTS = COLUMNS * ROWS;    // 0..5
    /** 产物格：3 列 × 2 行，从 6 起。 */
    public static final int OUTPUT_SLOTS = 6;
    public static final int OUTPUT_SLOT = INPUT_SLOTS;      // 6（产物格起始下标）
    public static final int SLOT_COUNT = INPUT_SLOTS + OUTPUT_SLOTS;

    /** 数据槽：0 进度 / 1 总时长 / 2 有配方 / 3 有料 / 4~9 六个面的传输模式。 */
    public static final int DATA_COUNT = 10;

    /** 六个面模式在数据槽里的起始下标（顺序 = {@link Direction#values()}）。 */
    public static final int SIDE_DATA_START = 4;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUT_SLOTS;      // 产物格只出不进
        }
    };

    /** 六面自动输入输出：前 6 格进料、后 6 格出料。 */
    private final MachineSideIo sideIo = new MachineSideIo(
            new RangedItemHandler(this.inventory, 0, INPUT_SLOTS),
            new RangedItemHandler(this.inventory, OUTPUT_SLOT, OUTPUT_SLOTS));

    private int progress;

    /** 上一次的输入签名（格子里是什么、几个）；一变就清零重来。 */
    private String lastSignature = "";

    /**
     * 客户端收到的面模式。
     *
     * <p>★ 自定义 {@code ContainerData} 的 {@code set()} 会被客户端调用（同步数据槽就是走它），
     * 以前这里只处理 index 0、把 4~9 直接丢掉，导致客户端读回来永远是 0 ——
     * 面板点完颜色不变（第 67 批修）。</p>
     */
    private final int[] syncedSideModes = new int[6];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ProcessingRecipe recipe = currentRecipe();
            if (index >= SIDE_DATA_START) {
                // 4~9：六面模式，给侧配面板画底色
                if (ProcessingBlockEntity.this.level != null
                        && ProcessingBlockEntity.this.level.isClientSide) {
                    return syncedSideModes[index - SIDE_DATA_START];
                }
                return sideIo.getMode(Direction.values()[index - SIDE_DATA_START]);
            }
            return switch (index) {
                case 0 -> progress;
                case 1 -> recipe == null ? 0 : recipe.time();
                case 2 -> recipe == null ? 0 : 1;
                case 3 -> hasInputs() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index >= SIDE_DATA_START) {
                syncedSideModes[index - SIDE_DATA_START] = value;
            } else if (index == 0) {
                progress = value;
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected ProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** 这台机器认哪些配方。 */
    protected abstract List<ProcessingRecipe> recipes();

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public ContainerData getData() {
        return this.data;
    }

    public MachineSideIo getSideIo() {
        return this.sideIo;
    }

    /** 按面暴露给管道 / 漏斗：模式决定能不能塞、能不能抽。 */
    public IItemHandler getAutomationHandler(@Nullable Direction face) {
        return this.sideIo.view(face);
    }

    public int getProgress() {
        return this.progress;
    }

    public boolean hasInputs() {
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (!this.inventory.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** 当前摆法对应的配方；对不上就 {@code null}（界面此时不显示进度）。 */
    @Nullable
    public ProcessingRecipe currentRecipe() {
        List<ItemStack> filled = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                filled.add(stack);
            }
        }
        if (filled.isEmpty()) {
            return null;
        }
        for (ProcessingRecipe recipe : this.recipes()) {
            if (recipe.matches(filled)) {
                return recipe;
            }
        }
        return null;
    }

    /** 输入签名：格子里是什么、有几个（顺序也算），用来判断「摆法变没变」。 */
    private String signatureOf() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                builder.append(stack.getItem().getDescriptionId())
                        .append('x').append(stack.getCount()).append(';');
            }
        }
        return builder.toString();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ProcessingBlockEntity be) {
        be.sideIo.tick(level, pos, be);

        String signature = be.signatureOf();
        if (!signature.equals(be.lastSignature)) {
            be.lastSignature = signature;
            be.progress = 0;
            be.setChanged();
        }

        ProcessingRecipe recipe = be.currentRecipe();
        if (recipe == null) {
            if (be.progress > 0) {
                be.progress = Math.max(0, be.progress - 2);
                be.setChanged();
            }
            return;
        }
        if (!be.canAccept(recipe.result())) {
            return;                     // 产物格满了：停住等取走，不吞材料
        }
        be.progress++;
        if (be.progress >= recipe.time()) {
            be.finish(recipe);
        }
        be.setChanged();
    }

    /** 六个产物格里找一格放得下这份产物的；没有就 -1。 */
    private int freeOutputFor(ItemStack result) {
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            int slot = OUTPUT_SLOT + i;
            ItemStack out = this.inventory.getStackInSlot(slot);
            if (out.isEmpty()) {
                return slot;
            }
            if (ItemStack.isSameItemSameComponents(out, result)
                    && out.getCount() + result.getCount() <= out.getMaxStackSize()) {
                return slot;
            }
        }
        return -1;
    }

    private boolean canAccept(ItemStack result) {
        return freeOutputFor(result) >= 0;
    }

    private void finish(ProcessingRecipe recipe) {
        ItemStack result = recipe.result();
        int slot = freeOutputFor(result);
        if (slot < 0) {
            return;
        }
        ItemStack out = this.inventory.getStackInSlot(slot);
        if (out.isEmpty()) {
            this.inventory.setStackInSlot(slot, result.copy());
        } else {
            out.grow(result.getCount());
        }
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                stack.shrink(1);
            }
        }
        this.progress = 0;
        this.setChanged();
    }

    /** 拆机器时把里面的东西撒出来。 */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Block.popResource(level, pos, stack);
                this.inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    // ------------------------------------------------------------------ 存档

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        tag.putInt("Progress", this.progress);
        tag.putString("Signature", this.lastSignature);
        this.sideIo.save(tag, "SideIo");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            this.inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        this.progress = tag.getInt("Progress");
        this.lastSignature = tag.getString("Signature");
        this.sideIo.load(tag, "SideIo");
    }

    // ------------------------------------------------------------------ 菜单

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ProcessingMenu(id, playerInventory, this, this.data);
    }

    /** 子类给标题（{@code container.skydeityherbs.xxx}）。 */
    @Override
    public abstract Component getDisplayName();
}
