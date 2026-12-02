package skydeity.herbs.kitchen.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import skydeity.herbs.SkydeityHerbs;
import skydeity.herbs.kitchen.ProcessingMenu;

import java.awt.Rectangle;

/**
 * 石臼 / 玄枢晒网的界面（第 49 批）—— 与砂锅同一套 AE 亮色画法、<b>同款粉色符文箭头</b>。
 *
 * <p>布局：<b>2 行 × 3 列</b>进料格 (16, 20) 起 → 箭头 (76, 30) → <b>3 列 × 2 行</b>产物格 (106, 20) 起，
 * 机器区整体在面板里左右居中；摆法对不上配方时在进料格下方写一行「无可用配方」。</p>
 *
 * <p>★ 物品提示要自己画：{@code AbstractContainerScreen} 不会替子类调 {@code renderTooltip}，
 * 少了这一步鼠标移到物品上什么也不显示（砂锅界面一直是自己调的）。</p>
 *
 * <p>两台机器共用这一个界面：标题由菜单带过来（石臼 / 玄枢晒网）。</p>
 */
public class ProcessingScreen extends AbstractContainerScreen<ProcessingMenu> {

    private static final Rectangle ARROW = new Rectangle(76, 30, 24, 17);

    /** 左缘的六面传输配置面板（第 52 批）。 */
    private final IoConfigPanel ioPanel = new IoConfigPanel(this.menu);

    public ProcessingScreen(ProcessingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTicks) {
        super.render(gui, mouseX, mouseY, partialTicks);
        this.renderTooltip(gui, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        GuiPaint.panel(gui, x, y, this.imageWidth, this.imageHeight);

        for (Slot slot : this.menu.slots) {
            GuiPaint.slot(gui, x + slot.x - 1, y + slot.y - 1);
        }

        GuiPaint.progressArrow(gui, x + ARROW.x, y + ARROW.y, ARROW.width, ARROW.height,
                this.menu.getProgressRatio());

        if (this.menu.hasInputs() && !this.menu.hasRecipe()) {
            gui.drawString(this.font,
                    Component.translatable("gui." + SkydeityHerbs.MODID + ".processing.no_recipe"),
                    x + 16, y + 58, GuiPaint.TEXT_SOFT, false);
        }

        this.ioPanel.render(gui, this.font, x, y);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.ioPanel.mouseClicked(mouseX, mouseY, button, this.minecraft, this.leftPos, this.topPos)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        super.renderLabels(gui, mouseX, mouseY);
        gui.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX,
                this.inventoryLabelY, GuiPaint.TEXT_SOFT, false);
    }
}
