package skydeity.herbs.kitchen.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import skydeity.herbs.SkydeityHerbs;
import skydeity.herbs.decoction.DecoctionPotMenu;

import java.awt.Rectangle;

/**
 * 砂锅界面（第 25 批）—— 与玄枢厨锅同一套 AE 亮色画法，底图全用 {@link GuiPaint} 的 {@code fill} 画。
 *
 * <p>布局照用户口径：<b>2 行 × 3 列</b>药格 → 右侧<b>符文箭头</b> → 成品格；
 * 药格下方是<b>加热指示</b>（点着的玄枢炉灶才亮，未加热时是一个灰框）。</p>
 */
public class DecoctionPotScreen extends AbstractContainerScreen<DecoctionPotMenu> {

    /** 原版熔炉的火苗精灵（14×14）。 */
    private static final ResourceLocation LIT_SPRITE =
            ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");

    private static final Rectangle HEAT_ICON = new Rectangle(47, 55, 17, 15);

    /** 水位条（在水桶位右边，6×18）。 */
    private static final Rectangle WATER_BAR = new Rectangle(136, 55, 6, 18);

    private static final int WATER_COLOR = 0xFF4A78C8;
    private static final Rectangle ARROW = new Rectangle(89, 25, 24, 17);

    /** 左缘的六面传输配置面板（第 52 批）。 */
    private final IoConfigPanel ioPanel = new IoConfigPanel(this.menu);

    public DecoctionPotScreen(DecoctionPotMenu menu, Inventory inventory, Component title) {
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
        if (this.isHovering(HEAT_ICON.x, HEAT_ICON.y, HEAT_ICON.width, HEAT_ICON.height, mouseX, mouseY)) {
            String key = "gui." + SkydeityHerbs.MODID + ".decoction_pot."
                    + (this.isHeated() ? "heated" : "not_heated");
            gui.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        } else if (this.isHovering(WATER_BAR.x - 1, WATER_BAR.y - 1,
                WATER_BAR.width + 2, WATER_BAR.height + 2, mouseX, mouseY)) {
            gui.renderTooltip(this.font, Component.translatable(
                    "gui." + SkydeityHerbs.MODID + ".decoction_pot.water",
                    this.menu.getWater(),
                    skydeity.herbs.decoction.DecoctionPotBlockEntity.WATER_CAPACITY), mouseX, mouseY);
        }
    }

    /** 数据槽 + 客户端自己看一眼脚下，两边都说是热的才灭灯。 */
    private boolean isHeated() {
        if (this.menu.isHeated()) {
            return true;
        }
        if (this.minecraft == null || this.minecraft.level == null) {
            return false;
        }
        return skydeity.herbs.decoction.DecoctionPotBlockEntity.isHeated(
                this.minecraft.level, this.menu.getBlockEntity().getBlockPos());
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        GuiPaint.panel(gui, x, y, this.imageWidth, this.imageHeight);

        for (Slot slot : this.menu.slots) {
            GuiPaint.slot(gui, x + slot.x - 1, y + slot.y - 1);
        }

        // 药格 → 成品格的符文箭头
        GuiPaint.progressArrow(gui, x + ARROW.x, y + ARROW.y, ARROW.width, ARROW.height,
                this.menu.getProgressRatio());

        // 缺什么就直接写出来，免得以为锅坏了。
        // 空杯只在「已经熬到满进度」时才提示 —— 没有杯子不耽误开熬，只卡最后一下。
        if (this.menu.hasHerbs() && !this.menu.hasCup()
                && this.menu.getProgress() >= this.menu.getMaxProgress()) {
            gui.drawString(this.font,
                    Component.translatable("gui." + SkydeityHerbs.MODID + ".decoction_pot.need_cup"),
                    x + 86, y + 74, 0xFF7A5C86, false);
        } else if (this.menu.hasHerbs() && this.menu.getWater() < skydeity.herbs.decoction.DecoctionPotBlockEntity.WATER_PER_BREW) {
            gui.drawString(this.font,
                    Component.translatable("gui." + SkydeityHerbs.MODID + ".decoction_pot.need_water"),
                    x + 110, y + 74, 0xFF7A5C86, false);
        }

        // 水位条：从下往上灌
        int bx = x + WATER_BAR.x;
        int by = y + WATER_BAR.y;
        gui.fill(bx - 1, by - 1, bx + WATER_BAR.width + 1, by + WATER_BAR.height + 1, GuiPaint.PANEL_HI);
        gui.fill(bx, by, bx + WATER_BAR.width, by + WATER_BAR.height, GuiPaint.SLOT_FILL);
        // 灌满整个内框（上下都贴着边框），比留 1 px 边更好看也更好读
        int fill = Math.round(WATER_BAR.height
                * Math.min(1.0F, this.menu.getWater()
                / (float) skydeity.herbs.decoction.DecoctionPotBlockEntity.WATER_CAPACITY));
        if (fill > 0) {
            gui.fill(bx, by + WATER_BAR.height - fill,
                    bx + WATER_BAR.width, by + WATER_BAR.height, WATER_COLOR);
        }

        this.ioPanel.render(gui, this.font, x, y);

        // 加热指示：点着的玄枢炉灶才亮
        int fx = x + HEAT_ICON.x;
        int fy = y + HEAT_ICON.y;
        if (this.isHeated()) {
            gui.blitSprite(LIT_SPRITE, 14, 14, 0, 0, fx, fy, 14, 14);
        } else {
            gui.fill(fx, fy, fx + 14, fy + 14, 0xFFB4B9CB);
            gui.fill(fx + 1, fy + 1, fx + 13, fy + 13, 0xFFDDE0EC);
        }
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
