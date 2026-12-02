package skydeity.herbs.kitchen;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 「进料 + 出料」合成一个两面都能用的 {@link IItemHandler}。
 *
 * <p>用处：让设备的<b>任意一面</b>（前后左右，甚至上下）都能自动进料、自动抽产物 ——
 * 而不是像农夫乐事默认那样「顶面进、其余面出」。</p>
 *
 * <ul>
 *   <li>写入（{@link #insertItem}）只走进料那段，成品格永远塞不进去；</li>
 *   <li>抽取（{@link #extractItem}）只从出料那段抽，不会把锅里正在用的材料顺手抽走；</li>
 *   <li>前 {@code input.getSlots()} 格是进料，后面是出料，槽位号对漏斗是连续的。</li>
 * </ul>
 */
public final class CombinedItemHandler implements IItemHandler {

    private final IItemHandler input;
    private final IItemHandler output;

    public CombinedItemHandler(IItemHandler input, IItemHandler output) {
        this.input = input;
        this.output = output;
    }

    @Override
    public int getSlots() {
        return this.input.getSlots() + this.output.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < this.input.getSlots()) {
            return this.input.getStackInSlot(slot);
        }
        return this.output.getStackInSlot(slot - this.input.getSlots());
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot < 0 || slot >= this.input.getSlots()) {
            return stack;
        }
        return this.input.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot < this.input.getSlots()) {
            return ItemStack.EMPTY;
        }
        return this.output.extractItem(slot - this.input.getSlots(), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        if (slot < 0) {
            return 0;
        }
        if (slot < this.input.getSlots()) {
            return this.input.getSlotLimit(slot);
        }
        return this.output.getSlotLimit(slot - this.input.getSlots());
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < this.input.getSlots() && this.input.isItemValid(slot, stack);
    }
}
