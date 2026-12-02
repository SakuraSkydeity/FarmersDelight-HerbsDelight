package skydeity.herbs.kitchen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.SkydeityHerbs;

import java.util.function.Supplier;

/**
 * 石臼 / 玄枢晒网共用的菜单类型（第 49 批）。
 *
 * <p>两台机器的容器一模一样（6 进 + 1 出），所以<b>只写一个 {@link ProcessingMenu}</b>，
 * 注册两个类型 id 分别指向它；界面里靠方块实体反推出 {@code getType()}。</p>
 */
public final class ProcessingMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SkydeityHerbs.MODID);

    public static final Supplier<MenuType<ProcessingMenu>> STONE_MORTAR =
            MENUS.register("stone_mortar", () -> IMenuTypeExtension.create(ProcessingMenu::new));

    public static final Supplier<MenuType<ProcessingMenu>> DRYING_RACK =
            MENUS.register("xuanshu_drying_rack", () -> IMenuTypeExtension.create(ProcessingMenu::new));

    private ProcessingMenus() {
    }
}
