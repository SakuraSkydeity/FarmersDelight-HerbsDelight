package skydeity.herbs.kitchen;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 把某个 {@link IItemHandler} 的<b>一段槽位</b>单独露出来。
 *
 * <p>自动化（漏斗 / 管道）只需要看到「进料那几格」和「出料那一格」，
 * 没必要把整个容器（含内部展示格）都摊开；用它切一段即可。</p>
 */
public final class RangedItemHandler implements IItemHandler {

    private final IItemHandler delegate;
    private final int offset;
    private final int count;

    public RangedItemHandler(IItemHandler delegate, int offset, int count) {
        this.delegate = delegate;
        this.offset = offset;
        this.count = count;
    }

    private boolean inRange(int slot) {
        return slot >= 0 && slot < this.count;
    }

    @Override
    public int getSlots() {
        return this.count;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inRange(slot) ? this.delegate.getStackInSlot(this.offset + slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return inRange(slot) ? this.delegate.insertItem(this.offset + slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return inRange(slot) ? this.delegate.extractItem(this.offset + slot, amount, simulate)
                : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return inRange(slot) ? this.delegate.getSlotLimit(this.offset + slot) : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return inRange(slot) && this.delegate.isItemValid(this.offset + slot, stack);
    }
}
