package skydeity.herbs.kitchen.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import skydeity.herbs.kitchen.HerbCabinetMenu;
import skydeity.herbs.kitchen.HerbCabinetStorage;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 中药储物柜的界面（第 62 批）—— 和厨锅 / 砂锅同一套 AE 亮色画法。
 *
 * <p>第 66 批按用户口径<b>删掉翻页</b>：只有一页 8×6 = 48 格，柜子最多记 48 种，
 * 标题右上角写「共 N / 48 种」。格子下方直接接玩家背包。</p>
 *
 * <h2>为什么数量要自己画</h2>
 * <p>柜子每种能存 65536 个，而 {@code ItemStack} 最多 99 —— 原版那个右下角小数字根本
 * 表达不了。所以格子里的图标只用来认物品，<b>真实存量在图标右下角用缩放小字写</b>：
 * 一千以内写全，一万以上缩成 {@code 65k}；精确值放在鼠标提示里。</p>
 */
public class HerbCabinetScreen extends AbstractContainerScreen<HerbCabinetMenu> {

    /** 左缘的六面传输配置面板（第 63 批）。 */
    private final IoConfigPanel ioPanel = new IoConfigPanel(this.menu);

    public HerbCabinetScreen(HerbCabinetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = HerbCabinetMenu.WIDTH;
        this.imageHeight = HerbCabinetMenu.HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 132;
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

        this.ioPanel.render(gui, this.font, x, y);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        super.renderLabels(gui, mouseX, mouseY);

        String types = "共 " + this.menu.usedTypes() + " / " + HerbCabinetStorage.MAX_TYPES + " 种";
        gui.drawString(this.font, types,
                this.imageWidth - 8 - this.font.width(types), 6, GuiPaint.TEXT_SOFT, false);
    }

    /**
     * 柜子格子自己画：图标 + 真实存量。
     *
     * <p>背包格子仍然交给原版 —— 那边的数量就是 1~64，原版的小数字正好。</p>
     */
    @Override
    protected void renderSlotContents(GuiGraphics gui, ItemStack stack, Slot slot, @Nullable String countString) {
        if (slot.index >= HerbCabinetMenu.PAGE_SIZE) {
            super.renderSlotContents(gui, stack, slot, countString);
            return;
        }
        if (stack.isEmpty()) {
            return;
        }
        gui.renderItem(stack, slot.x, slot.y, slot.index);

        int amount = this.menu.amountAt(slot.index);
        if (amount <= 1) {
            return;
        }
        String text = shortCount(amount);
        float scale = 0.62F;
        gui.pose().pushPose();
        gui.pose().translate(slot.x, slot.y, 200.0F);
        gui.pose().scale(scale, scale, 1.0F);
        int right = (int) (16.0F / scale);
        // 白字 + 四向深色描边（不用字体阴影：0.62 缩放下阴影会落成半像素重影）
        int tx = right - this.font.width(text);
        int ty = right - 7;
        int outline = 0xFF2B2233;
        gui.drawString(this.font, text, tx - 1, ty, outline, false);
        gui.drawString(this.font, text, tx + 1, ty, outline, false);
        gui.drawString(this.font, text, tx, ty - 1, outline, false);
        gui.drawString(this.font, text, tx, ty + 1, outline, false);
        gui.drawString(this.font, text, tx, ty, 0xFFFFFFFF, false);
        gui.pose().popPose();
    }

    /** 一千以内写全；一万以上写 {@code 12k} / {@code 65k}。 */
    private static String shortCount(int amount) {
        if (amount < 10000) {
            return Integer.toString(amount);
        }
        return (amount / 1000) + "k";
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (this.hoveredSlot != null && this.hoveredSlot.index < HerbCabinetMenu.PAGE_SIZE) {
            int amount = this.menu.amountAt(this.hoveredSlot.index);
            lines.add(Component.literal("存量：" + amount + " / 65536")
                    .withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("左键取一组 · 右键取一个 · Shift 连续取")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.ioPanel.mouseClicked(mouseX, mouseY, button, this.minecraft, this.leftPos, this.topPos)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
