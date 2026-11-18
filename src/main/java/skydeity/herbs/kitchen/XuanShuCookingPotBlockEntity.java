package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import skydeity.herbs.HerbsItems;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.inventory.CookingPotItemHandler;

/**
 * 玄枢厨锅的方块实体（第 3 批立，第 5 批曾改成自有配方类型，第 6 批改回）。
 *
 * <p><b>全部烹饪逻辑复用农夫乐事</b>：{@code cookingTick} 走
 * {@link CookingPotBlockEntity} 的静态实现（读 {@code farmersdelight:cooking} 配方、
 * 下方 {@code farmersdelight:heat_sources} 标签判热源、煮好把成品挪到输出槽、把容器套到成品上）。
 * 本类只改四件事：</p>
 * <ul>
 *   <li>{@link #getType()} —— 农夫乐事的父构造器把类型写死成它自己的，这里改指自己的类型，
 *       存档里才会按 {@code skydeityherbs:xuanshu_cooking_pot} 存/读；</li>
 *   <li>{@link #createMenu} —— 换成我们自己的菜单，界面才是 AE 亮色版；</li>
 *   <li>{@link #getName()} —— 界面上写「玄枢厨锅」；</li>
 *   <li>{@link #getAsItem()} —— 中键选取 / 拆下来时给的是我们的锅，不是农夫乐事那口。</li>
 * </ul>
 *
 * <p><b>为什么配方类型用回农夫乐事的</b>（第 6 批）：只有 {@code farmersdelight:cooking}
 * 才会被农夫乐事的 JEI / EMI 分类列出来；自有类型虽然能独占，但玩家在配方查看器里
 * 一条都看不到，得不偿失。副作用是农夫乐事那口锅同样能煮这些菜 —— 已知、可接受。</p>
 */
public class XuanShuCookingPotBlockEntity extends CookingPotBlockEntity {

    private final IItemHandler inputHandler;
    private final IItemHandler outputHandler;

    public XuanShuCookingPotBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        this.inputHandler = new CookingPotItemHandler(this.getInventory(), Direction.UP);
        this.outputHandler = new CookingPotItemHandler(this.getInventory(), Direction.DOWN);
    }

    @Override
    public BlockEntityType<?> getType() {
        return HerbsBlockEntities.COOKING_POT.get();
    }

    public IItemHandler getInputHandler() {
        return this.inputHandler;
    }

    public IItemHandler getOutputHandler() {
        return this.outputHandler;
    }

    @Override
    public Component getName() {
        return Component.translatable("container." + skydeity.herbs.SkydeityHerbs.MODID + ".xuanshu_cooking_pot");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new XuanShuCookingPotMenu(id, playerInventory, this, this.cookingPotData);
    }

    @Override
    public ItemStack getAsItem() {
        ItemStack stack = new ItemStack(HerbsItems.XUANSHU_COOKING_POT.get());
        if (this.getCustomName() != null) {
            stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        }
        return stack;
    }
}
