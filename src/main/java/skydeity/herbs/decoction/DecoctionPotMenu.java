package skydeity.herbs.decoction;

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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.SkydeityHerbs;
import skydeity.herbs.kitchen.MachineSideIo;
import skydeity.herbs.kitchen.SideIoSource;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 砂锅菜单：<b>2 行 × 3 列</b>药格 + 右侧成品格 + 玩家背包。
 *
 * <p>槽位坐标与 {@code DecoctionPotScreen} 里画的一致：
 * 药格从 (30, 17) 起、每格 18 px；箭头 (89, 25)；成品格 (124, 26)；
 * 空杯位 (92, 55)（箭头正下方，照玄枢锅的容器格）；水桶位 (114, 55)；背包 (8, 84)；快捷栏 (8, 142)。</p>
 *
 * <p>药格只收 {@link HerbBrewing} 里登记过的物品（{@link SlotItemHandler#mayPlace}），
 * 且<b>一格只放 1 个</b>（{@code getMaxStackSize() == 1}）—— 六格就是最多六剂 / 六味，
 * 漏斗一次塞一个，Shift 转移也会自动拆成一格一个。空杯位仍是普通上限（64）。
 * 成品格只出不进，这样「丢一把小麦进去」不会白占格子。</p>
 */
public class DecoctionPotMenu extends AbstractContainerMenu implements SideIoSource {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SkydeityHerbs.MODID);

    public static final Supplier<MenuType<DecoctionPotMenu>> TYPE =
            MENUS.register("decoction_pot", () -> IMenuTypeExtension.create(DecoctionPotMenu::new));

    public static final int INPUT_X = 30;
    public static final int INPUT_Y = 17;
    public static final int CUP_X = 92;
    public static final int CUP_Y = 55;
    public static final int WATER_X = 114;
    public static final int WATER_Y = 55;
    public static final int OUTPUT_X = 124;
    public static final int OUTPUT_Y = 26;

    private static final int POT_SLOTS = DecoctionPotBlockEntity.SLOT_COUNT;
    private static final int INV_START = POT_SLOTS;
    private static final int INV_END = INV_START + 36;

    private final DecoctionPotBlockEntity blockEntity;
    private final ContainerData data;

    /** 客户端构造：从数据包读方块坐标。 */
    public DecoctionPotMenu(int windowId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(windowId, playerInventory, findBlockEntity(playerInventory, buffer),
                new SimpleContainerData(DecoctionPotBlockEntity.DATA_COUNT));
    }

    public DecoctionPotMenu(int windowId, Inventory playerInventory,
                            DecoctionPotBlockEntity blockEntity, ContainerData data) {
        super(TYPE.get(), windowId);
        this.blockEntity = blockEntity;
        this.data = data;

        for (int row = 0; row < DecoctionPotBlockEntity.ROWS; row++) {
            for (int col = 0; col < DecoctionPotBlockEntity.COLUMNS; col++) {
                int index = row * DecoctionPotBlockEntity.COLUMNS + col;
                this.addSlot(new SlotItemHandler(blockEntity.getInventory(), index,
                        INPUT_X + col * 18, INPUT_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        // 药格只收药材；空杯走下面的杯位
                        return HerbBrewing.isHerb(stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        // 一格一个：手动放 / Shift 转移也只塞 1 个，与漏斗行为一致
                        return 1;
                    }
                });
            }
        }

        // 空杯位：箭头正下方，只收空的中药杯
        this.addSlot(new SlotItemHandler(blockEntity.getInventory(),
                DecoctionPotBlockEntity.CUP_SLOT, CUP_X, CUP_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return HerbalCupItem.isBlankCup(stack);
            }
        });

        // 水桶位：放水桶自动倒进水箱（空桶留在原位）
        this.addSlot(new SlotItemHandler(blockEntity.getInventory(),
                DecoctionPotBlockEntity.WATER_SLOT, WATER_X, WATER_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(net.minecraft.world.item.Items.WATER_BUCKET);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        this.addSlot(new SlotItemHandler(blockEntity.getInventory(),
                DecoctionPotBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        this.addDataSlots(data);
    }

    private static DecoctionPotBlockEntity findBlockEntity(Inventory playerInventory, FriendlyByteBuf buffer) {
        Objects.requireNonNull(playerInventory, "playerInventory cannot be null");
        Objects.requireNonNull(buffer, "data cannot be null");
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(buffer.readBlockPos());
        if (blockEntity instanceof DecoctionPotBlockEntity pot) {
            return pot;
        }
        throw new IllegalStateException("Block entity is not correct! " + blockEntity);
    }

    public boolean isHeated() {
        return this.data.get(2) == 1;
    }

    /** 锅里有空杯没有。 */
    public boolean hasCup() {
        return this.data.get(3) == 1;
    }

    /** 锅里有药材没有（用来提示「缺杯」）。 */
    public boolean hasHerbs() {
        return this.data.get(4) == 1;
    }

    /** 锅里现在几味药（界面显示「N 味 · 时长」）。 */
    public int getHerbCount() {
        return Math.max(0, this.data.get(5));
    }

    /** 水箱里现在多少 mB。 */
    public int getWater() {
        return Math.max(0, this.data.get(6));
    }

    public int getProgress() {
        return this.data.get(0);
    }

    public int getMaxProgress() {
        return Math.max(1, this.data.get(1));
    }

    public float getProgressRatio() {
        return Math.min(1.0F, this.getProgress() / (float) this.getMaxProgress());
    }

    public DecoctionPotBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    // ------------------------------------------------------------------ 侧配面板

    @Override
    public int sideMode(int face) {
        return this.data.get(DecoctionPotBlockEntity.SIDE_DATA_START + face);
    }

    @Override
    public int fluidMode(int face) {
        return this.data.get(DecoctionPotBlockEntity.FLUID_DATA_START + face);
    }

    @Override
    public boolean hasFluid() {
        return true;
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

    /** 面板点了某个面：循环切换那一面的传输模式。 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < 6) {
            this.blockEntity.getSideIo().cycleMode(Direction.values()[id]);
            return true;
        }
        // 第 63 批：6~11 是流体侧（面板切到「流体」页签后点格子发这个区间）
        if (id >= 6 && id < 12) {
            this.blockEntity.getFluidSideIo().cycleMode(Direction.values()[id - 6]);
            return true;
        }
        return false;
    }

    @Override
    public MenuType<?> getType() {
        return TYPE.get();
    }

    @Override
    public boolean stillValid(Player player) {
        BlockEntity be = this.blockEntity;
        if (be.getLevel() == null) {
            return false;
        }
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
                player, HerbsBlocks.DECOCTION_POT.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return copy;
        }
        ItemStack stack = slot.getItem();
        copy = stack.copy();

        if (index < POT_SLOTS) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (HerbalCupItem.isBlankCup(stack)) {
            if (!this.moveItemStackTo(stack, DecoctionPotBlockEntity.CUP_SLOT,
                    DecoctionPotBlockEntity.CUP_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(net.minecraft.world.item.Items.WATER_BUCKET)) {
            if (!this.moveItemStackTo(stack, DecoctionPotBlockEntity.WATER_SLOT,
                    DecoctionPotBlockEntity.WATER_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, DecoctionPotBlockEntity.INPUT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }
}
