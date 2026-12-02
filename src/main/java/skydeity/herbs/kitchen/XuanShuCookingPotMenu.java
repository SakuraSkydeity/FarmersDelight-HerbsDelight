package skydeity.herbs.kitchen;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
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
public class XuanShuCookingPotMenu extends CookingPotMenu implements SideIoSource {

    /** 农夫乐事自己的 4 条数据槽之后，接着放六个面的传输模式。 */
    public static final int SIDE_DATA_START = 4;
    public static final int DATA_COUNT = SIDE_DATA_START + 6;

    /** 拼好的数据槽（农夫乐事 4 条 + 面模式 6 条），客户端读它画面板。 */
    private ContainerData sideData = new SimpleContainerData(DATA_COUNT);

    /** 父类的字段是农夫乐事那个类型，取不到 {@code getSideIo()}，这里另存一份自己的。 */
    private XuanShuCookingPotBlockEntity pot;

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SkydeityHerbs.MODID);

    public static final Supplier<MenuType<XuanShuCookingPotMenu>> TYPE =
            MENUS.register("xuanshu_cooking_pot",
                    () -> IMenuTypeExtension.create(XuanShuCookingPotMenu::new));

    /** 客户端构造：从打开界面的数据包读方块坐标，找回方块实体。 */
    public XuanShuCookingPotMenu(int windowId, Inventory playerInventory, FriendlyByteBuf data) {
        this(windowId, playerInventory, findBlockEntity(playerInventory, data),
                new SimpleContainerData(DATA_COUNT));
    }

    public XuanShuCookingPotMenu(int windowId, Inventory playerInventory,
                                 XuanShuCookingPotBlockEntity blockEntity, ContainerData cookingPotData) {
        this(windowId, playerInventory, blockEntity, cookingPotData, wrap(blockEntity, cookingPotData));
    }

    private XuanShuCookingPotMenu(int windowId, Inventory playerInventory,
                                  XuanShuCookingPotBlockEntity blockEntity,
                                  ContainerData cookingPotData, ContainerData wrapped) {
        super(windowId, playerInventory, blockEntity, wrapped);
        this.pot = blockEntity;
        this.sideData = wrapped;

        // 农夫乐事给容器槽贴了一张「碗」的虚影图（它的成品都要碗）。我们的派 / 卷饼不用容器，
        // 换回普通槽位，免得玩家以为这口锅也得放碗。
        this.slots.set(INDEX_CONTAINER, new net.neoforged.neoforge.items.SlotItemHandler(
                this.inventory, INDEX_CONTAINER, 92, 55));
    }

    /** 把「农夫乐事的 4 条 + 我们加的 6 条面模式」拼成一条数据槽。 */
    private static ContainerData wrap(XuanShuCookingPotBlockEntity blockEntity, ContainerData base) {
        // 客户端收到的面模式（同步数据槽走 set；以前这里直接丢掉，点面板不变色）
        int[] synced = new int[6];
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= SIDE_DATA_START) {
                    if (blockEntity.getLevel() != null && blockEntity.getLevel().isClientSide) {
                        return synced[index - SIDE_DATA_START];
                    }
                    return blockEntity.getSideIo().getMode(Direction.values()[index - SIDE_DATA_START]);
                }
                return base.get(index);
            }

            @Override
            public void set(int index, int value) {
                if (index >= SIDE_DATA_START) {
                    synced[index - SIDE_DATA_START] = value;
                } else {
                    base.set(index, value);
                }
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    // ------------------------------------------------------------------ 侧配面板

    @Override
    public int sideMode(int face) {
        return this.sideData.get(SIDE_DATA_START + face);
    }

    @Override
    public int neighbourId(int face) {
        return MachineSideIo.neighbourBlockId(this.pot.getLevel(),
                this.pot.getBlockPos(), Direction.values()[face]);
    }

    @Override
    public AbstractContainerMenu menu() {
        return this;
    }

    /** 面板点了某个面：循环切换那一面的传输模式。 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < 6) {
            this.pot.getSideIo().cycleMode(Direction.values()[id]);
            return true;
        }
        return false;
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
