package skydeity.herbs.kitchen;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.SkydeityHerbs;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 中药储物柜的菜单（第 62 批）：<b>8 列 × 6 行 = 48 格</b> + 玩家背包。
 *
 * <p>第 66 批按用户口径删掉了翻页：<b>只有一页</b>，柜子最多记 48 种药材
 * （{@link HerbCabinetStorage#MAX_TYPES}），满 48 种后新种类不再收，已收的继续叠。</p>
 *
 * <h2>一个「格子」背后是什么</h2>
 * <p>不是原版的固定槽位，而是 {@link HerbCabinetStorage} 里第 {@code 格} 条记录。所以：</p>
 * <ul>
 *   <li>{@link CabinetSlot#getItem()} 只返回<b>最多 64 个</b>的展示栈（{@code ItemStack} 装不下 65536）；</li>
 *   <li>真实数量走 {@link ContainerData} 的 48 个数据槽，界面自己画（{@code 65k} / 精确值在提示里）；</li>
 *   <li>放东西时<b>按差值</b>记账：{@code 新显示数量 - 旧显示数量}，所以往一个存量 1000 的格子里
 *       再塞 32 个不会把 1000 覆盖成 96。</li>
 * </ul>
 *
 * <p>数据槽：0 = 种类数，1~48 = 各格真实存量，49~54 = 六个面的物品传输模式。</p>
 */
public class HerbCabinetMenu extends AbstractContainerMenu implements SideIoSource {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SkydeityHerbs.MODID);

    public static final Supplier<MenuType<HerbCabinetMenu>> TYPE =
            MENUS.register("herb_cabinet", () -> IMenuTypeExtension.create(HerbCabinetMenu::new));

    public static final int COLS = 8;
    public static final int ROWS = 6;
    /** 柜面格数 = 能存的种类上限（共用一个常量，改一处就够）。 */
    public static final int PAGE_SIZE = HerbCabinetStorage.MAX_TYPES;

    public static final int SIZE_INDEX = 0;
    public static final int AMOUNT_START = 1;
    /** 48 个真实数量之后接六个面的物品传输模式（第 63 批）。 */
    public static final int SIDE_DATA_START = AMOUNT_START + PAGE_SIZE;
    public static final int DATA_COUNT = SIDE_DATA_START + 6;

    public static final int GRID_X = 16;
    public static final int GRID_Y = 18;
    public static final int INV_X = 8;
    public static final int INV_Y = 142;
    public static final int HOTBAR_Y = 200;
    public static final int WIDTH = 176;
    public static final int HEIGHT = 220;

    private static final int INV_START = PAGE_SIZE;
    private static final int INV_END = INV_START + 36;

    private final HerbCabinetBlockEntity blockEntity;
    private final ContainerData data;
    private final Block block;

    /** 客户端缓存：服务端同步下来的「展示栈」，数量最多 64。 */
    private final ItemStack[] clientCache = new ItemStack[PAGE_SIZE];

    /** 客户端构造：从数据包读方块坐标。 */
    public HerbCabinetMenu(int windowId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(windowId, playerInventory, findBlockEntity(playerInventory, buffer),
                new SimpleContainerData(DATA_COUNT), false);
    }

    /** 服务端构造。 */
    public HerbCabinetMenu(int windowId, Inventory playerInventory, HerbCabinetBlockEntity blockEntity) {
        this(windowId, playerInventory, blockEntity, null, true);
    }

    private HerbCabinetMenu(int windowId, Inventory playerInventory, HerbCabinetBlockEntity blockEntity,
                            ContainerData syncedData, boolean server) {
        super(TYPE.get(), windowId);
        this.blockEntity = blockEntity;
        this.data = server ? createData() : syncedData;
        this.block = blockEntity == null ? null : blockEntity.getBlockState().getBlock();
        for (int i = 0; i < PAGE_SIZE; i++) {
            this.clientCache[i] = ItemStack.EMPTY;
        }

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = row * COLS + col;
                this.addSlot(new CabinetSlot(this, index,
                        GRID_X + col * 18, GRID_Y + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, INV_X + col * 18, HOTBAR_Y));
        }

        this.addDataSlots(this.data);
    }

    private static HerbCabinetBlockEntity findBlockEntity(Inventory inventory, FriendlyByteBuf buffer) {
        Objects.requireNonNull(inventory, "playerInventory cannot be null");
        Objects.requireNonNull(buffer, "data cannot be null");
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(buffer.readBlockPos());
        if (blockEntity instanceof HerbCabinetBlockEntity cabinet) {
            return cabinet;
        }
        throw new IllegalStateException("Block entity is not correct! " + blockEntity);
    }

    // ------------------------------------------------------------------ 数据

    /** 已经存了多少种（最多 48）。 */
    public int usedTypes() {
        return this.data.get(SIZE_INDEX);
    }

    /** 第 {@code slot} 格的**真实**存量（可能上万，画的时候缩写）。 */
    public int amountAt(int slot) {
        return this.data.get(AMOUNT_START + slot);
    }

    /** 客户端收到的六面模式（同步数据槽走 set）。 */
    private final int[] syncedSideModes = new int[6];

    private ContainerData createData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= SIDE_DATA_START) {
                    if (HerbCabinetMenu.this.isClient()) {
                        return syncedSideModes[index - SIDE_DATA_START];
                    }
                    return HerbCabinetMenu.this.blockEntity.getSideIo()
                            .getMode(Direction.values()[index - SIDE_DATA_START]);
                }
                if (index == SIZE_INDEX) {
                    return HerbCabinetMenu.this.storage().usedSize();
                }
                return (int) Math.min(Integer.MAX_VALUE,
                        HerbCabinetMenu.this.storage().count(index - AMOUNT_START));
            }

            @Override
            public void set(int index, int value) {
                if (index >= SIDE_DATA_START) {
                    syncedSideModes[index - SIDE_DATA_START] = value;
                }
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    private HerbCabinetStorage storage() {
        return this.blockEntity.storage();
    }

    private boolean isClient() {
        return this.blockEntity.getLevel() != null && this.blockEntity.getLevel().isClientSide();
    }

    // ------------------------------------------------------------------ 槽位读写

    ItemStack displayStack(int slot) {
        if (isClient()) {
            return this.clientCache[slot];
        }
        return this.storage().display(slot, 64);
    }

    /**
     * 把「这一格现在应该是 {@code stack}」翻译成对存量的一次加减。
     *
     * <p>差值记账：{@code stack} 是「旧显示 + 新放进来」的合并结果，直接当存量写会把
     * 大于 64 的部分冲掉。</p>
     */
    void setAt(int slot, ItemStack stack) {
        if (isClient()) {
            this.clientCache[slot] = stack.copy();
            return;
        }
        ItemStack old = displayStack(slot);
        if (stack.isEmpty()) {
            this.storage().clearAt(slot);
        } else if (old.isEmpty()) {
            this.storage().placeAt(slot, stack);
        } else if (ItemStack.isSameItemSameComponents(old, stack)) {
            int delta = stack.getCount() - old.getCount();
            if (delta > 0) {
                this.storage().addAt(slot, delta);
            } else if (delta < 0) {
                this.storage().extract(slot, -delta);
            }
        } else {
            return;   // 不同物品：不该发生（Slot.mayPlace 已经拦了）
        }
        this.blockEntity.contentsChanged();
    }

    ItemStack removeAt(int slot, int amount) {
        if (isClient()) {
            ItemStack current = this.clientCache[slot];
            int take = Math.min(amount, current.getCount());
            ItemStack out = current.copyWithCount(take);
            this.clientCache[slot] = take >= current.getCount()
                    ? ItemStack.EMPTY : current.copyWithCount(current.getCount() - take);
            return out;
        }
        ItemStack out = this.storage().extract(slot, amount);
        if (!out.isEmpty()) {
            this.blockEntity.contentsChanged();
        }
        return out;
    }

    // ------------------------------------------------------------------ 侧配面板

    /** 按钮 id 0~5 = 六个面的物品传输模式（没有翻页按钮了）。 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < 6) {
            this.blockEntity.getSideIo().cycleMode(Direction.values()[id]);
            return true;
        }
        return false;
    }

    @Override
    public int sideMode(int face) {
        return this.data.get(SIDE_DATA_START + face);
    }

    @Override
    public int neighbourId(int face) {
        return MachineSideIo.neighbourBlockId(this.blockEntity.getLevel(),
                this.blockEntity.getBlockPos(), Direction.values()[face]);
    }

    @Override
    public AbstractContainerMenu menu() {
        return this;
    }

    // ------------------------------------------------------------------ Shift 搬运

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < PAGE_SIZE) {
            // 柜 → 背包：一次最多搬 8 组（512 个），塞不下就把剩下的放回柜里
            for (int round = 0; round < 8; round++) {
                ItemStack piece = slot.remove(64);
                if (piece.isEmpty()) {
                    break;
                }
                this.moveItemStackTo(piece, INV_START, INV_END, false);
                if (!piece.isEmpty()) {
                    // 背包塞不下了：剩下的放回柜里，下次再取
                    if (!isClient()) {
                        this.storage().insert(piece);
                        this.blockEntity.contentsChanged();
                    }
                    break;
                }
            }
            return ItemStack.EMPTY;
        }

        // 背包 → 柜：同样最多搬 8 组
        ItemStack stack = slot.getItem();
        for (int round = 0; round < 8; round++) {
            int before = stack.getCount();
            this.moveItemStackTo(stack, 0, PAGE_SIZE, false);
            if (stack.getCount() == before) {
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public MenuType<?> getType() {
        return TYPE.get();
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.blockEntity.getLevel() == null || this.block == null) {
            return false;
        }
        return stillValid(ContainerLevelAccess.create(this.blockEntity.getLevel(), this.blockEntity.getBlockPos()),
                player, this.block);
    }

    // ------------------------------------------------------------------ 槽位

    /**
     * 柜子里的格子：显示与读写全部转给菜单，自己不存东西。
     *
     * <p>{@code Slot} 的原生取物 / 放物 / 拖拽 / Shift 都照常工作 —— 因为
     * {@code getItem}、{@code set}、{@code remove} 这三个方法已经被换掉了。</p>
     */
    static final class CabinetSlot extends Slot {

        private static final net.minecraft.world.Container EMPTY = new net.minecraft.world.SimpleContainer(0);

        private final HerbCabinetMenu menu;
        private final int slotIndex;

        CabinetSlot(HerbCabinetMenu menu, int index, int x, int y) {
            super(EMPTY, index, x, y);
            this.menu = menu;
            this.slotIndex = index;
        }

        @Override
        public ItemStack getItem() {
            return this.menu.displayStack(this.slotIndex);
        }

        @Override
        public boolean hasItem() {
            return !this.getItem().isEmpty();
        }

        @Override
        public void set(ItemStack stack) {
            this.menu.setAt(this.slotIndex, stack);
        }

        @Override
        public void setByPlayer(ItemStack stack, ItemStack oldStack) {
            this.menu.setAt(this.slotIndex, stack);
        }

        @Override
        public ItemStack remove(int amount) {
            return this.menu.removeAt(this.slotIndex, amount);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return HerbCabinetFilter.accepts(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !this.getItem().isEmpty();
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }
}
