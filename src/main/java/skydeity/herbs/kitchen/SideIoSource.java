package skydeity.herbs.kitchen;

import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * 侧配面板向菜单要的三样东西（第 52 批）。
 *
 * <p>★ 接口必须放在<b>公共包</b>里、且只引 MC 的类：面板本体在 {@code kitchen.client}，
 * 里面引了 {@code GuiGraphics} 这类客户端类。若让菜单去实现「客户端类里的接口」，
 * 专用服务器加载菜单时就会连带加载那个客户端类 —— 直接 {@code NoClassDefFoundError}。</p>
 */
public interface SideIoSource {

    /** 某一面的传输模式：0 关 / 1 输入 / 2 输出 / 3 进出。 */
    int sideMode(int face);

    /** 流体侧的某一面模式；不支持流体自动化的机器返回 -1。 */
    default int fluidMode(int face) {
        return -1;
    }

    /** 这台机器有没有流体侧的六面配置（侧配面板据此显示「物品 / 流体」两个页签）。 */
    default boolean hasFluid() {
        return false;
    }

    /** 某一面外侧挨着的方块注册 id（0 = 空气）。 */
    int neighbourId(int face);

    /** 菜单本体，面板从它身上取 {@code containerId}。 */
    AbstractContainerMenu menu();
}
