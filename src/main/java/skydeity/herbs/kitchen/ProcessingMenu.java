package skydeity.herbs.kitchen;

import net.minecraft.core.Direction;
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
import net.neoforged.neoforge.items.SlotItemHandler;
import skydeity.herbs.HerbsBlocks;

import java.util.Objects;

/**
 * 石臼 / 玄枢晒网共用的菜单：<b>2 行 × 3 列</b>进料格 → 符文箭头 → <b>3 列 × 2 行</b>产物格 + 玩家背包。
 *
 * <p>整块机器区在 176 宽的面板里左右居中：进料格从 (16, 20) 起、产物格从 (106, 20) 起，各 54 px 宽，
 * 中间 24×17 的箭头 (76, 30) 两边各留 6 px；上下两行在 20 / 38，机器区占 y 20..56，
 * 背包仍然 (8, 84)、快捷栏 (8, 142)。无配方时进料格下方写一行提示。</p>
 *
 * <p>两个类型 id 共用这一个类：{@link #getType()} 按方块实体反推是石臼还是晒网。</p>
 */
public class ProcessingMenu extends AbstractContainerMenu implements SideIoSource {

    public static final int INPUT_X = 16;
    public static final int INPUT_Y = 20;
    public static final int OUTPUT_X = 106;
    public static final int OUTPUT_Y = 20;

    private static final int MACHINE_SLOTS = ProcessingBlockEntity.SLOT_COUNT;
    private static final int INV_START = MACHINE_SLOTS;
    private static final int INV_END = INV_START + 36;

    private final ProcessingBlockEntity blockEntity;
    private final ContainerData data;
    private final Block block;

    /** 客户端构造：从数据包读方块坐标，找回方块实体。 */
    public ProcessingMenu(int windowId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(windowId, playerInventory, findBlockEntity(playerInventory, buffer),
                new SimpleContainerData(ProcessingBlockEntity.DATA_COUNT));
    }

    public ProcessingMenu(int windowId, Inventory playerInventory,
                          ProcessingBlockEntity blockEntity, ContainerData data) {
        super(typeFor(blockEntity), windowId);
        this.blockEntity = blockEntity;
        this.data = data;
        this.block = blockEntity.getBlockState().getBlock();

        for (int row = 0; row < ProcessingBlockEntity.ROWS; row++) {
            for (int col = 0; col < ProcessingBlockEntity.COLUMNS; col++) {
                int index = row * ProcessingBlockEntity.COLUMNS + col;
                this.addSlot(new SlotItemHandler(blockEntity.getInventory(), index,
                        INPUT_X + col * 18, INPUT_Y + row * 18));
            }
        }

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                int index = ProcessingBlockEntity.OUTPUT_SLOT + row * 3 + col;
                this.addSlot(new SlotItemHandler(blockEntity.getInventory(), index,
                        OUTPUT_X + col * 18, OUTPUT_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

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

    private static MenuType<?> typeFor(ProcessingBlockEntity blockEntity) {
        return blockEntity.getBlockState().is(HerbsBlocks.STONE_MORTAR.get())
                ? ProcessingMenus.STONE_MORTAR.get()
                : ProcessingMenus.DRYING_RACK.get();
    }

    private static ProcessingBlockEntity findBlockEntity(Inventory playerInventory, FriendlyByteBuf buffer) {
        Objects.requireNonNull(playerInventory, "playerInventory cannot be null");
        Objects.requireNonNull(buffer, "data cannot be null");
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(buffer.readBlockPos());
        if (blockEntity instanceof ProcessingBlockEntity processing) {
            return processing;
        }
        throw new IllegalStateException("Block entity is not correct! " + blockEntity);
    }

    public ProcessingBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    public int getProgress() {
        return this.data.get(0);
    }

    public int getMaxProgress() {
        return Math.max(1, this.data.get(1));
    }

    public float getProgressRatio() {
        if (this.data.get(1) <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, this.getProgress() / (float) this.data.get(1));
    }

    public boolean hasRecipe() {
        return this.data.get(2) == 1;
    }

    public boolean hasInputs() {
        return this.data.get(3) == 1;
    }

    // ------------------------------------------------------------------ 侧配面板

    @Override
    public int sideMode(int face) {
        return this.data.get(ProcessingBlockEntity.SIDE_DATA_START + face);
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

    /** 面板点了某个面：循环切换那一面的传输模式（0 → 1 → 2 → 3）。 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < 6) {
            this.blockEntity.getSideIo().cycleMode(Direction.values()[id]);
            return true;
        }
        return false;
    }

    @Override
    public MenuType<?> getType() {
        return typeFor(this.blockEntity);
    }

    @Override
    public boolean stillValid(Player player) {
        BlockEntity be = this.blockEntity;
        if (be.getLevel() == null) {
            return false;
        }
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()), player, this.block);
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

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, ProcessingBlockEntity.INPUT_SLOTS, false)) {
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
