package skydeity.herbs.decoction;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.kitchen.FluidSideIo;
import skydeity.herbs.kitchen.HerbsBlockEntities;
import skydeity.herbs.kitchen.MachineSideIo;
import skydeity.herbs.kitchen.RangedItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 砂锅的方块实体：收药材 + 水 → 熬 → 出一杯中药杯。
 *
 * <p><b>没有配方表</b>：格子里有几味登记过的药材、锅里有水、下方玄枢炉灶点着，就会开始熬；
 * 熬到 30 秒的最后一刻才要求杯位里有 1 只空杯 —— 没有空杯就停在满进度等杯子，
 * 塞进去立刻出锅（见 {@link HerbalCupItem#create}）。</p>
 *
 * <h2>时长口径</h2>
 * <p><b>固定 30 秒</b>（{@link #BREW_TIME}）：放几味、几剂都一样。
 * 剂数只影响杯里的效果强度 —— 状态叠时长（一剂 30 秒）、属性叠数值。</p>
 *
 * <h2>液体</h2>
 * <p>内部一个 10000 mB 的水箱：水桶塞「水桶位」会自动倒进去（空桶留在原位，取走再放下一桶），
 * 管道可以按面灌 / 抽（第 63 批起六面独立配置），<b>任意液体</b>都能灌（第 67 批）。
 * 每熬一锅消耗 {@link #WATER_PER_BREW} mB。</p>
 *
 * <h2>自动化</h2>
 * <p>前后左右（其实任意一面）都能进料、抽产物：{@link CombinedItemHandler} 把
 * 「药格 + 杯位 + 水桶位」与「成品格」拼起来，写入只进前者、抽取只出后者。</p>
 *
 * <p><b>药格一格一个</b>：六个药格的槽位上限是 1（{@link ItemStackHandler#getSlotLimit}）。
 * 漏斗一次塞一个、六格正好六剂，不会一叠药全堆进同一个格子；
 * 旧存档里超量的堆会在第一次 tick 拆出来弹到地上。空杯位 / 水桶位不受影响。</p>
 */
public class DecoctionPotBlockEntity extends BlockEntity implements MenuProvider {

    public static final int COLUMNS = 3;
    public static final int ROWS = 2;
    public static final int INPUT_SLOTS = COLUMNS * ROWS;       // 0..5 药格

    /** 空杯格（箭头下面）。 */
    public static final int CUP_SLOT = INPUT_SLOTS;             // 6
    /** 水桶格：放水桶自动倒进水箱，空桶吐到成品格。 */
    public static final int WATER_SLOT = INPUT_SLOTS + 1;       // 7
    public static final int OUTPUT_SLOT = INPUT_SLOTS + 2;      // 8
    public static final int SLOT_COUNT = INPUT_SLOTS + 3;       // 9

    /** 固定熬制时间：30 秒。放几味、几剂都一样 —— 剂数只影响杯子里的效果强度。 */
    public static final int BREW_TIME = 30 * 20;

    /** 水箱容量（10 桶）与每锅耗水。 */
    public static final int WATER_CAPACITY = 10000;
    public static final int WATER_PER_BREW = 500;

    /**
     * 数据槽：0 进度 / 1 总时长 / 2 加热 / 3 有空杯 / 4 有药材 / 5 味数 / 6 水量(mB)
     * / 7~12 物品六面模式 / 13~18 流体六面模式。
     */
    public static final int DATA_COUNT = 19;

    /** 物品六面模式在数据槽里的起始下标（顺序 = {@link Direction#values()}）。 */
    public static final int SIDE_DATA_START = 7;

    /** 流体六面模式的起始下标（第 63 批：与物品那一套完全分开）。 */
    public static final int FLUID_DATA_START = SIDE_DATA_START + 6;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            // 水桶一放进水桶位就立刻倒掉换空桶（不用等 tick，交互上立刻有反馈）
            if (slot == WATER_SLOT) {
                fillFromBucket();
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < INPUT_SLOTS) {
                return HerbBrewing.isHerb(stack);
            }
            if (slot == CUP_SLOT) {
                return HerbalCupItem.isBlankCup(stack);
            }
            if (slot == WATER_SLOT) {
                return stack.is(Items.WATER_BUCKET);
            }
            return false;   // 成品格只出
        }

        @Override
        public int getSlotLimit(int slot) {
            // 药格：一格只放 1 个 —— 漏斗一次只塞一个，不会把一叠药全灌进同一格；
            // 玩家手动放也自动拆成「一格一味」，六格正好是六剂 / 六味。
            // 空杯位放回 64 格上限，水桶位仍是 1（倒完变空桶）。
            if (slot < INPUT_SLOTS || slot == WATER_SLOT) {
                return 1;
            }
            return 64;
        }
    };

    /**
     * 液体箱（10 桶）。第 67 批按用户口径改成<b>任意液体都收</b>：
     * 水、岩浆、牛奶、别的模组的任何流体都能当「汤底」灌进来。
     */
    private final FluidTank waterTank = new FluidTank(WATER_CAPACITY,
            stack -> !stack.isEmpty()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    /** 六面自动输入输出（第 50 批）：前 7 格进料（药 6 + 杯 1 + 水桶 1），最后 1 格出料。 */
    private final MachineSideIo sideIo = new MachineSideIo(
            new RangedItemHandler(this.inventory, 0, INPUT_SLOTS + 2),
            new RangedItemHandler(this.inventory, OUTPUT_SLOT, 1));

    /** 流体的六面配置（第 63 批）：和物品那套独立，默认六面全关；第 67 批起任意液体都收。 */
    private final FluidSideIo fluidSideIo = new FluidSideIo(this.waterTank,
            stack -> !stack.isEmpty());

    private int progress;

    /** 正在把水桶换成空桶（防止 setStackInSlot 递归回调）。 */
    private boolean filling;

    /** 上一次的药材签名（去重后的 id 串）；一变就把进度清零，免得「换药不重新熬」。 */
    private String lastSignature = "";

    /** 旧存档里的「一叠药」是否已经拆过（每个方块实体只在第一次 tick 做一次）。 */
    private boolean overflowChecked;

    /** 客户端收到的物品 / 流体面模式（同步数据槽走 set，见 ProcessingBlockEntity 的说明）。 */
    private final int[] syncedSideModes = new int[12];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= SIDE_DATA_START) {
                if (DecoctionPotBlockEntity.this.level != null
                        && DecoctionPotBlockEntity.this.level.isClientSide) {
                    return syncedSideModes[index - SIDE_DATA_START];
                }
            }
            if (index >= FLUID_DATA_START) {
                // 13~18：流体六面模式
                return fluidSideIo.getMode(Direction.values()[index - FLUID_DATA_START]);
            }
            if (index >= SIDE_DATA_START) {
                // 7~12：物品六面模式，给侧配面板画底色
                return sideIo.getMode(Direction.values()[index - SIDE_DATA_START]);
            }
            return switch (index) {
                case 0 -> progress;
                case 1 -> requiredTime();
                case 2 -> isHeated() ? 1 : 0;
                case 3 -> hasBlankCup() ? 1 : 0;
                case 4 -> herbsInPot().isEmpty() ? 0 : 1;
                case 5 -> herbsInPot().size();
                case 6 -> waterTank.getFluidAmount();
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

    public DecoctionPotBlockEntity(BlockPos pos, BlockState state) {
        super(HerbsBlockEntities.DECOCTION_POT.get(), pos, state);
    }

    // ------------------------------------------------------------------ 访问

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public ContainerData getData() {
        return this.data;
    }

    public FluidTank getWaterTank() {
        return this.waterTank;
    }

    public MachineSideIo getSideIo() {
        return this.sideIo;
    }

    public FluidSideIo getFluidSideIo() {
        return this.fluidSideIo;
    }

    /** 按面暴露给管道 / 漏斗：模式决定能不能塞、能不能抽。 */
    public IItemHandler getAutomationHandler(@Nullable Direction face) {
        return this.sideIo.view(face);
    }

    /** 按面暴露给流体管道：和物品那一套互不影响。 */
    public IFluidHandler getFluidAutomationHandler(@Nullable Direction face) {
        return this.fluidSideIo.view(face);
    }

    public int getWaterAmount() {
        return this.waterTank.getFluidAmount();
    }

    public boolean hasWater() {
        return this.waterTank.getFluidAmount() >= WATER_PER_BREW;
    }

    public ItemStack getOutput() {
        return this.inventory.getStackInSlot(OUTPUT_SLOT);
    }

    /** 下方是不是点着的玄枢炉灶（与厨锅同一口径）。 */
    public boolean isHeated() {
        return this.level != null && isHeated(this.level, this.worldPosition);
    }

    /**
     * 热源判定（静态版）：正下方必须是<b>点着的玄枢炉灶</b>。
     *
     * <p>本模组的设备只认自家炉灶 —— 农夫乐事炉灶、营火、岩浆块一律不算。
     * 界面在客户端也会自己调一次，免得数据槽慢一拍时火苗显示成灰的。</p>
     */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(HerbsBlocks.XUANSHU_STOVE.get())) {
            return false;
        }
        return !below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT);
    }

    /**
     * 把超出「一格一个」的旧存档堆拆出来弹到地上。
     *
     * <p>药格上限改成 1 之后，老存档里可能还留着「一格好几味药」的堆 ——
     * 直接 clamp 会让多出来的凭空消失，所以拆出来掉在地上，玩家能捡回去。</p>
     */
    private void spillOverflow(Level level, BlockPos pos) {
        if (this.overflowChecked) {
            return;
        }
        this.overflowChecked = true;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            int limit = this.inventory.getSlotLimit(i);
            if (!stack.isEmpty() && stack.getCount() > limit) {
                ItemStack extra = stack.copyWithCount(stack.getCount() - limit);
                stack.setCount(limit);
                this.inventory.setStackInSlot(i, stack);
                Block.popResource(level, pos, extra);
            }
        }
    }

    /** 杯位里有没有空的中药杯（熬制要吃掉一只）。 */
    public boolean hasBlankCup() {
        return HerbalCupItem.isBlankCup(this.inventory.getStackInSlot(CUP_SLOT));
    }

    /** 锅里现在的药材（按格子顺序、<b>去重</b>）；只给数据槽 / 提示用。 */
    public List<HerbProfile> herbsInPot() {
        LinkedHashSet<HerbProfile> herbs = new LinkedHashSet<>();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            HerbBrewing.brewable(this.inventory.getStackInSlot(i)).ifPresent(herbs::add);
        }
        return new ArrayList<>(herbs);
    }

    /**
     * 锅里的药材，<b>按格子逐个列出、不去重</b>：同一味占 3 格就是 3 剂。
     *
     * <p>杯子按这个列表造，喝的时候再按重复次数叠时长 / 数值。
     * 因为药格是「一格一个」，六格最多就是六剂 / 六味。</p>
     */
    public List<HerbProfile> herbSlots() {
        List<HerbProfile> herbs = new ArrayList<>();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            HerbBrewing.brewable(this.inventory.getStackInSlot(i)).ifPresent(herbs::add);
        }
        return herbs;
    }

    /** 这一锅要熬多久（tick）：固定 30 秒，与味数 / 剂数无关。 */
    public int requiredTime() {
        return BREW_TIME;
    }

    /**
     * 方子签名：<b>按格子逐个</b>拼 id（不去重），用来判断「这一锅的方子有没有变」。
     *
     * <p>不去重是故意的：同一味从 2 格减到 1 格，杯里的剂数就变了（效果强度不一样），
     * 这种变化也必须让进度归零重算，否则会出现「一减药就立刻出锅」。</p>
     */
    private String signatureOf() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            HerbBrewing.brewable(this.inventory.getStackInSlot(i))
                    .ifPresent(herb -> builder.append(herb.id()).append(';'));
        }
        return builder.toString();
    }

    // ------------------------------------------------------------------ 熬

    public static void serverTick(Level level, BlockPos pos, BlockState state, DecoctionPotBlockEntity pot) {
        pot.sideIo.tick(level, pos, pot);
        pot.fluidSideIo.tick(level, pos, pot);
        pot.spillOverflow(level, pos);
        pot.fillFromBucket();

        List<HerbProfile> herbs = pot.herbSlots();

        // 方子一变（加药 / 拿药 / 换药），进度从头开始
        String signature = pot.signatureOf();
        if (!signature.equals(pot.lastSignature)) {
            pot.lastSignature = signature;
            pot.progress = 0;
            pot.setChanged();
        }

        int total = pot.requiredTime();
        // 只要「有药 + 有水 + 有火」就开熬：空杯不再卡住开局，只在**出锅那一刻**才要求
        boolean running = pot.isHeated() && !herbs.isEmpty() && pot.hasWater();

        if (running) {
            ItemStack result = HerbalCupItem.create(herbs);
            if (!pot.canAccept(result)) {
                // 成品格被占：原地停住等玩家取走 —— 不吞材料，也不让进度白跑
                return;
            }
            pot.progress = Math.min(total, pot.progress + 1);
            if (pot.progress >= total && pot.hasBlankCup()) {
                // 熬好了：杯位里有空杯才结算；没有就停在最后一刻，塞进杯子立刻出锅
                pot.finishBrew(result);
            }
            pot.setChanged();
            return;
        }

        if (pot.progress > 0) {
            // 断火 / 少药材 / 缺水：进度回退，与厨锅同速（缺空杯**不算**中断）
            pot.progress = Math.max(0, pot.progress - 2);
            pot.setChanged();
        }
    }

    /**
     * 水桶位里有水桶就倒进水箱：<b>空桶留在原位</b>，玩家取走再放下一桶。
     *
     * <p>不放成品格 —— 否则每次倒水都会占住成品格，把熬制卡停一拍。
     * 想全自动灌水请直接用管道（{@code Capabilities.FluidHandler.BLOCK}）。</p>
     */
    private void fillFromBucket() {
        if (this.filling) {
            return;
        }
        ItemStack bucket = this.inventory.getStackInSlot(WATER_SLOT);
        if (bucket.isEmpty() || !bucket.is(Items.WATER_BUCKET)) {
            return;
        }
        int amount = this.waterTank.getFluidAmount();
        if (amount + 1000 > this.waterTank.getCapacity()) {
            return;
        }
        this.filling = true;
        try {
            // 第 63 批改成走校验器：水箱收 c:water 标签，水桶的水一定在里面。
            // 0 = 箱里已经装着另一种「水」（比如别的模组的纯净水），这时不换桶，免得把桶吞了。
            int filled = this.waterTank.fill(new FluidStack(Fluids.WATER, 1000),
                    IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) {
                this.inventory.setStackInSlot(WATER_SLOT, new ItemStack(Items.BUCKET));
            }
        } finally {
            this.filling = false;
        }
    }

    private boolean canAccept(ItemStack result) {
        ItemStack out = this.inventory.getStackInSlot(OUTPUT_SLOT);
        if (out.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void finishBrew(ItemStack result) {
        ItemStack out = this.inventory.getStackInSlot(OUTPUT_SLOT);
        if (out.isEmpty()) {
            this.inventory.setStackInSlot(OUTPUT_SLOT, result.copy());
        } else {
            out.grow(result.getCount());
        }
        // 每个有货的格子扣 1 个 —— 同味多占几格就是多几剂，会体现在杯子强度里
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack slot = this.inventory.getStackInSlot(i);
            if (!slot.isEmpty()) {
                slot.shrink(1);
            }
        }
        ItemStack cup = this.inventory.getStackInSlot(CUP_SLOT);
        if (!cup.isEmpty()) {
            cup.shrink(1);
        }
        this.waterTank.drain(WATER_PER_BREW, IFluidHandler.FluidAction.EXECUTE);
        this.progress = 0;
        this.setChanged();
    }

    /** 拆锅时撒出内容物。 */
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
        // ★ FluidStack.save() 对空栈会抛 IllegalStateException（挖方块存快照时直接崩客户端），
        //   空箱就不写这个键，读的时候回退到旧的 Water int
        FluidStack fluid = this.waterTank.getFluid();
        if (!fluid.isEmpty()) {
            tag.put("Fluid", fluid.save(registries));
        }
        this.sideIo.save(tag, "SideIo");
        this.fluidSideIo.save(tag, "FluidSideIo");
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
        this.fluidSideIo.load(tag, "FluidSideIo");
        // 新存档存完整流体（可能是别的模组的水）；旧存档只有 int 的 Water
        if (tag.contains("Fluid")) {
            FluidStack fluid = FluidStack.parse(registries, tag.get("Fluid")).orElse(FluidStack.EMPTY);
            if (!fluid.isEmpty() && !this.waterTank.isFluidValid(0, fluid)) {
                fluid = FluidStack.EMPTY;
            }
            this.waterTank.setFluid(fluid.getAmount() > WATER_CAPACITY
                    ? fluid.copyWithAmount(WATER_CAPACITY) : fluid);
        } else {
            int water = Math.max(0, Math.min(WATER_CAPACITY, tag.getInt("Water")));
            this.waterTank.setFluid(water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY);
        }
    }

    // ------------------------------------------------------------------ 菜单

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + skydeity.herbs.SkydeityHerbs.MODID + ".decoction_pot");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new DecoctionPotMenu(id, playerInventory, this, this.data);
    }
}
