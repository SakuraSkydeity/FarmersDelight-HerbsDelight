package skydeity.herbs.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.HerbsItems;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.inventory.CookingPotItemHandler;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * 玄枢厨锅的方块实体。
 *
 * <p><b>配方</b>：不硬编码任何一张表 —— 每 tick 用 {@code RecipeManager} 现查
 * {@code farmersdelight:cooking} 这一类（内部带缓存），所以任何模组 / 数据包往这个类型里加配方都自动生效。</p>
 *
 * <p><b>产物翻倍</b>：配方本身原样执行（消耗同样的材料、同样的时间），只在成品落进展示槽时把数量 ×2
 * （{@link #OUTPUT_MULTIPLIER}）。</p>
 *
 * <p><b>热源</b>：只认正下方的<b>玄枢炉灶</b>，且炉灶必须点着（{@code lit=true}）。
 * 不再读农夫乐事的 {@code heat_sources} 标签，营火 / 岩浆块 / 火堆一律不算。</p>
 *
 * <p>其余（菜单、名字、掉落物）仍复用农夫乐事；{@link #getType()} 与 {@link #getAsItem()}
 * 指回自己的注册项，存档里存的是 {@code skydeityherbs:xuanshu_cooking_pot}。</p>
 */
public class XuanShuCookingPotBlockEntity extends CookingPotBlockEntity {

    /** 成品翻倍。 */
    public static final int OUTPUT_MULTIPLIER = 2;

    /**
     * 个别配方不翻倍。
     *
     * <p>炸牛奶是「一桶牛奶换一块」的 1:1 配方（{@code skydeityherbs:fried_milk}），
     * 翻倍会变成一桶出两块，所以单独放行。</p>
     */
    private static int multiplierFor(ItemStack result) {
        return result.is(skydeity.herbs.HerbsItems.FRIED_MILK.get()) ? 1 : OUTPUT_MULTIPLIER;
    }

    /** 只查 {@code farmersdelight:cooking}，配方表每 tick 现读（内部有缓存）。 */
    private final RecipeManager.CachedCheck<RecipeWrapper, CookingPotRecipe> quickCheck =
            RecipeManager.createCheck(ModRecipeTypes.COOKING.get());

    private final IItemHandler inputHandler;
    private final IItemHandler outputHandler;

    /** 六面自动输入输出（第 50 批）：默认顶面进、底面出、四个侧面收发都行。 */
    private final MachineSideIo sideIo;

    public XuanShuCookingPotBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        this.inputHandler = new CookingPotItemHandler(this.getInventory(), Direction.UP);
        this.outputHandler = new CookingPotItemHandler(this.getInventory(), Direction.DOWN);
        this.sideIo = new MachineSideIo(this.inputHandler, this.outputHandler);
    }

    // ------------------------------------------------------------------ 注册项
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

    public MachineSideIo getSideIo() {
        return this.sideIo;
    }

    /** 按面暴露给管道 / 漏斗：模式决定能不能塞、能不能抽。 */
    public IItemHandler getAutomationHandler(@Nullable Direction face) {
        return this.sideIo.view(face);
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

    // ------------------------------------------------------------------ 热源
    @Override
    public boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(HerbsBlocks.XUANSHU_STOVE.get())) {
            return false;
        }
        return !below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT);
    }

    // ------------------------------------------------------------------ 烹饪
    public static void cookingTick(Level level, BlockPos pos, BlockState state, XuanShuCookingPotBlockEntity pot) {
        pot.sideIo.tick(level, pos, pot);
        boolean changed = false;

        if (pot.isHeated(level, pos) && pot.hasInputs()) {
            Optional<RecipeHolder<CookingPotRecipe>> recipe =
                    pot.quickCheck.getRecipeFor(new RecipeWrapper(pot.getInventory()), level);
            if (recipe.isPresent() && pot.canCook(recipe.get().value())) {
                changed = pot.cookOne(recipe.get(), level);
            } else {
                pot.coolDown();
            }
        } else {
            pot.coolDown();
        }

        changed |= pot.flushMeal();
        if (changed) {
            pot.inventoryChanged();
        }
    }

    private boolean hasInputs() {
        ItemStackHandler inv = this.getInventory();
        for (int i = 0; i < MEAL_DISPLAY_SLOT; i++) {
            if (!inv.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** 没在煮的时候进度回落（与农夫乐事同速：每 tick -2）。 */
    private void coolDown() {
        int time = this.cookingPotData.get(0);
        if (time > 0) {
            this.cookingPotData.set(0, Mth.clamp(time - 2, 0, this.cookingPotData.get(1)));
        }
    }

    private boolean cookOne(RecipeHolder<CookingPotRecipe> recipe, Level level) {
        ItemStackHandler inv = this.getInventory();
        ItemStack preview = recipe.value().assemble(new RecipeWrapper(inv), level.registryAccess());
        if (preview.isEmpty()) {
            return false;
        }
        preview.setCount(preview.getCount() * multiplierFor(preview));

        int total = recipe.value().getCookTime();
        this.cookingPotData.set(1, total);
        int time = this.cookingPotData.get(0) + 1;
        if (time < total) {
            this.cookingPotData.set(0, time);
            return false;
        }

        ItemStack stored = inv.getStackInSlot(MEAL_DISPLAY_SLOT);
        if (!stored.isEmpty() && (!ItemStack.isSameItemSameComponents(stored, preview)
                || stored.getCount() + preview.getCount() > stored.getMaxStackSize())) {
            // 展示槽放不下双份，就顶着满进度等玩家取走，别把材料吞了
            this.cookingPotData.set(0, total);
            return false;
        }

        this.cookingPotData.set(0, 0);
        if (stored.isEmpty()) {
            inv.setStackInSlot(MEAL_DISPLAY_SLOT, preview.copy());
        } else {
            stored.grow(preview.getCount());
        }
        this.setRecipeUsed(recipe);

        for (int i = 0; i < MEAL_DISPLAY_SLOT; i++) {
            ItemStack slot = inv.getStackInSlot(i);
            if (slot.isEmpty()) {
                continue;
            }
            if (slot.hasCraftingRemainingItem()) {
                this.ejectIngredientRemainder(slot.getCraftingRemainingItem());
            }
            slot.shrink(1);
        }
        return true;
    }

    /** 成品 → 输出槽；需要容器（碗之类）的先扣容器。 */
    private boolean flushMeal() {
        ItemStackHandler inv = this.getInventory();
        ItemStack meal = inv.getStackInSlot(MEAL_DISPLAY_SLOT);
        if (meal.isEmpty()) {
            return false;
        }

        ItemStack container = this.getContainer();
        if (container.isEmpty()) {
            return pushToOutput(meal, meal.getCount());
        }

        ItemStack stored = inv.getStackInSlot(CONTAINER_SLOT);
        if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, container)) {
            return false;
        }
        int count = Math.min(meal.getCount(), stored.getCount());
        if (!pushToOutput(meal, count)) {
            return false;
        }
        stored.shrink(count);
        return true;
    }

    private boolean pushToOutput(ItemStack meal, int count) {
        ItemStackHandler inv = this.getInventory();
        ItemStack out = inv.getStackInSlot(OUTPUT_SLOT);
        if (out.isEmpty()) {
            inv.setStackInSlot(OUTPUT_SLOT, meal.split(count));
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(out, meal)) {
            return false;
        }
        int move = Math.min(count, out.getMaxStackSize() - out.getCount());
        if (move <= 0) {
            return false;
        }
        meal.shrink(move);
        out.grow(move);
        return true;
    }
}
