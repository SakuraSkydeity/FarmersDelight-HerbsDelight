package skydeity.herbs.kitchen;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.SkydeityHerbs;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 玄枢厨锅的菜单（第 3 批）。槽位布局、快速搬运、配方书全部继承农夫乐事的
 * {@link CookingPotMenu}，只覆盖两处：</p>
 *
 * <ul>
 *   <li>{@link #getType()} —— 父类在构造时把菜单类型写死成 {@code farmersdelight:cooking_pot}，
 *       那样客户端会去开农夫乐事的界面。改指自己的类型，才能配到自己的界面；</li>
 *   <li>{@link #stillValid} —— 父类判定「玩家还在农夫乐事那口锅旁边」，对我们这口锅永远为假。</li>
 * </ul>
 */
public class XuanShuCookingPotMenu extends CookingPotMenu {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SkydeityHerbs.MODID);

    public static final Supplier<MenuType<XuanShuCookingPotMenu>> TYPE =
            MENUS.register("xuanshu_cooking_pot",
                    () -> IMenuTypeExtension.create(XuanShuCookingPotMenu::new));

    /** 客户端构造：从打开界面的数据包读方块坐标，找回方块实体。 */
    public XuanShuCookingPotMenu(int windowId, Inventory playerInventory, FriendlyByteBuf data) {
        this(windowId, playerInventory, findBlockEntity(playerInventory, data), new SimpleContainerData(4));
    }

    public XuanShuCookingPotMenu(int windowId, Inventory playerInventory,
                                 XuanShuCookingPotBlockEntity blockEntity, ContainerData cookingPotData) {
        super(windowId, playerInventory, blockEntity, cookingPotData);

        // 农夫乐事给容器槽贴了一张「碗」的虚影图（它的成品都要碗）。我们的派 / 卷饼不用容器，
        // 换回普通槽位，免得玩家以为这口锅也得放碗。
        this.slots.set(INDEX_CONTAINER, new net.neoforged.neoforge.items.SlotItemHandler(
                this.inventory, INDEX_CONTAINER, 92, 55));
    }

    private static XuanShuCookingPotBlockEntity findBlockEntity(Inventory playerInventory, FriendlyByteBuf data) {
        Objects.requireNonNull(playerInventory, "playerInventory cannot be null");
        Objects.requireNonNull(data, "data cannot be null");
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(data.readBlockPos());
        if (blockEntity instanceof XuanShuCookingPotBlockEntity pot) {
            return pot;
        }
        throw new IllegalStateException("Block entity is not correct! " + blockEntity);
    }

    @Override
    public MenuType<?> getType() {
        return TYPE.get();
    }

    @Override
    public boolean stillValid(Player player) {
        CookingPotBlockEntity be = this.blockEntity;
        if (be.getLevel() == null) return false;
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
                player, HerbsBlocks.XUANSHU_COOKING_POT.get());
    }
}
