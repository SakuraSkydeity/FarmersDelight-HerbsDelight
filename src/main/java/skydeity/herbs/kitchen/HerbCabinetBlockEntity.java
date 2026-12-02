package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 中药储物柜的方块实体（第 62 批）。
 *
 * <p>真正的数据在 {@link HerbCabinetStorage}：一条类型 = 一个样本 + 一个 {@code long} 存量，
 * 类型数量不设上限。这里只做三件事：<b>存档</b>、<b>标脏</b>、<b>给自动化一个只读窗口</b>。</p>
 *
 * <p>自动化（漏斗 / 管道）看到的是「一条类型一个槽」：每个槽只露出 1~64 个，
 * 抽的时候从存量里扣，放的时候并进同类 —— 单次搬运量受 {@code ItemStack} 限制，
 * 但柜子里的总数可以远超 64。</p>
 */
public class HerbCabinetBlockEntity extends BlockEntity {

    private final HerbCabinetStorage storage = new HerbCabinetStorage();
    private final IItemHandler automation = new CabinetItemHandler();

    /**
     * 六面自动输入输出（第 63 批）：进料和出料是同一段（柜子不分进出料区），
     * 所以两个参数传同一个 handler —— {@link MachineSideIo} 会只算一份槽位。
     */
    private final MachineSideIo sideIo = new MachineSideIo(this.automation, this.automation);

    public HerbCabinetBlockEntity(BlockPos pos, BlockState state) {
        super(HerbsBlockEntities.HERB_CABINET.get(), pos, state);
    }

    public HerbCabinetStorage storage() {
        return this.storage;
    }

    public MachineSideIo getSideIo() {
        return this.sideIo;
    }

    /** 每 tick 由方块的 ticker 调：按六面配置拉 / 推。 */
    public void tick(net.minecraft.world.level.Level level, BlockPos pos) {
        this.sideIo.tick(level, pos, this);
    }

    /** 内容变了：存档要重写（界面那边靠槽位比较，会自己刷新）。 */
    public void contentsChanged() {
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.storage.save(tag, registries);
        this.sideIo.save(tag, "SideIo");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.storage.load(tag, registries);
        this.sideIo.load(tag, "SideIo");
    }

    // ------------------------------------------------------------------ 自动化

    private final class CabinetItemHandler implements IItemHandler {

        @Override
        public int getSlots() {
            // 至少给 1 个：有些管道会拿 0 去取模
            return Math.max(1, HerbCabinetBlockEntity.this.storage.size());
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return HerbCabinetBlockEntity.this.storage.display(slot, 64);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !HerbCabinetFilter.accepts(stack)) {
                return stack;
            }
            // 柜子不分槽：能收多少收多少，剩下的原样退回去
            ItemStack rest = stack.copy();
            if (simulate) {
                long space = 0L;
                for (int i = 0; i < HerbCabinetBlockEntity.this.storage.size(); i++) {
                    HerbCabinetStorage.Entry entry = HerbCabinetBlockEntity.this.storage.entry(i);
                    if (entry != null && !entry.isEmpty()
                            && ItemStack.isSameItemSameComponents(entry.sample(), stack)) {
                        space += HerbCabinetStorage.MAX_PER_TYPE - entry.count();
                    }
                }
                space += HerbCabinetStorage.MAX_PER_TYPE;   // 还能新开一条
                rest.shrink((int) Math.min(rest.getCount(), space));
                return rest;
            }
            long remaining = HerbCabinetBlockEntity.this.storage.insert(stack);
            int moved = stack.getCount() - (int) remaining;
            if (moved > 0) {
                HerbCabinetBlockEntity.this.contentsChanged();
            }
            rest.setCount((int) remaining);
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return HerbCabinetBlockEntity.this.storage.previewExtract(slot, amount);
            }
            ItemStack out = HerbCabinetBlockEntity.this.storage.extract(slot, amount);
            if (!out.isEmpty()) {
                HerbCabinetBlockEntity.this.contentsChanged();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return HerbCabinetFilter.accepts(stack);
        }
    }
}
