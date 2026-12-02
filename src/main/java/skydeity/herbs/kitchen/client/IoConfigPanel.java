package skydeity.herbs.kitchen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import skydeity.herbs.kitchen.SideIoSource;

/**
 * 六面「传输配置」面板 —— 第 65 批<b>整套照抄玄枢学</b>（{@code SkydeityThaumcraft_1.21}
 * 的 {@code skydeity.mysticpivot.IoConfigPanel}）：页签、窗口、面格的位置与尺寸逐像素对齐。
 *
 * <h2>与玄枢学一致的部分</h2>
 * <ul>
 *   <li>页签 14×16，贴在左缘、{@code TAB_Y = 62}，1 像素圆角；</li>
 *   <li>窗口 84×130，{@code GRID_Y = 35}、色例 105 / 116，位置 {@code leftPos - 84 - 22}
 *       （左边放不下就翻到右边）；</li>
 *   <li>面格 20×20、间距 3、3×3 展开图（上中 / 左中 / 正中 / 右中 / 下左 / 下中）；</li>
 *   <li>配色、描边、高光、灰影、色例（输入 / 输出 / 进出）、格内 1.125 倍方块图标，全部同源。</li>
 * </ul>
 *
 * <h2>本模组多出来的一处</h2>
 * <p>砂锅有「物品」和「流体」两套六面配置，所以窗口里标题下方（玄枢学给「严格输入」按钮留的
 * 那一行，{@code y + 17}）放了两个 34×13 的立体小页签切换（第 68 批照 AE 亮色浮雕重画，
 * 选中页签底部 1 像素主题色条：物品蓝 / 流体青）；没有流体侧的机器不画，位置与玄枢学原样一致。</p>
 *
 * <p>★ 为什么服务端不直接读 {@code MachineSideIo}：客户端拿到的方块实体是另一份实例，
 * 面模式必须走菜单的数据槽同步过来，所以 {@link SideIoSource#sideMode} 读的是菜单数据槽。</p>
 */
public final class IoConfigPanel {

    // ---------------------------------------------------------------- 几何（照抄玄枢学 standard）

    /** 页签（贴在界面左缘）。 */
    private static final int TAB_W = 14, TAB_H = 16, TAB_GAP = 4, TAB_Y = 62;

    /** 配置窗。 */
    private static final int WIN_W = 84, WIN_H = 130;
    private static final int CELL = 20, GAP = 3;
    private static final int GRID_W = CELL * 3 + GAP * 2;
    private static final int GRID_X = (WIN_W - GRID_W) / 2;
    private static final int GRID_Y = 35;
    private static final int LEGEND_Y = 105, LEGEND_ROW = 11;

    /** 物品 / 流体两个小页签（占玄枢学「严格输入」按钮那一行，第 68 批起做成立体小按钮）。 */
    private static final int MODE_TAB_W = 34, MODE_TAB_H = 13, MODE_TAB_GAP = 2, MODE_TAB_Y = 17;

    /** 六个面在 3×3 展开图里的行列：上中 / 左中 / 正中 / 右中 / 下左 / 下中。 */
    private static final int[][] CELL_POS = new int[6][];

    static {
        CELL_POS[Direction.UP.ordinal()] = new int[]{0, 1};
        CELL_POS[Direction.WEST.ordinal()] = new int[]{1, 0};
        CELL_POS[Direction.NORTH.ordinal()] = new int[]{1, 1};
        CELL_POS[Direction.EAST.ordinal()] = new int[]{1, 2};
        CELL_POS[Direction.DOWN.ordinal()] = new int[]{2, 0};
        CELL_POS[Direction.SOUTH.ordinal()] = new int[]{2, 1};
    }

    // ---------------------------------------------------------------- 配色（与玄枢学同一套）

    private static final int COL_TITLE = 0xFF3F3F3F;
    private static final int COL_OFF = 0xFF8B8B8B, COL_OFF_DK = 0xFF6E6E6E;
    private static final int COL_INPUT = 0xFF3B6FD4, COL_INPUT_DK = 0xFF27498F;
    private static final int COL_OUTPUT = 0xFFE07A1F, COL_OUTPUT_DK = 0xFF9A4E10;
    private static final int COL_BOTH = 0xFF915DCD, COL_BOTH_DK = 0xFF5B2E96;

    /** 流体页签的标识色（青），与物品页签的蓝区分开。 */
    private static final int COL_FLUID = 0xFF2E9E9E;

    /** 未选中页签的下 / 右压暗（比槽底更暗一档，做出凹面）。 */
    private static final int COL_TAB_SUNKEN = 0xFF9AA0B8;

    // ---------------------------------------------------------------- 数据源

    private final SideIoSource source;
    private boolean open;

    /** 当前在配哪一套：false = 物品（默认），true = 流体（只有砂锅有）。 */
    private boolean fluidTab;

    public IoConfigPanel(SideIoSource source) {
        this.source = source;
    }

    // ---------------------------------------------------------------- 绘制

    /** 放在 {@code renderBg} 末尾调；位置每帧传入（{@code leftPos} 要等 {@code init()} 才定）。 */
    public void render(GuiGraphics graphics, Font font, int leftPos, int topPos) {
        drawTab(graphics, leftPos, topPos);
        if (this.open) {
            drawWindow(graphics, font, configX(leftPos), configY(topPos));
        }
    }

    private void drawTab(GuiGraphics graphics, int leftPos, int topPos) {
        int tx = leftPos - TAB_W - TAB_GAP;
        int ty = topPos + TAB_Y;

        roundedFill(graphics, tx - 1, ty - 1, tx + TAB_W + 1, ty + TAB_H + 1,
                GuiPaint.PANEL_EDGE);
        roundedFill(graphics, tx, ty, tx + TAB_W, ty + TAB_H, GuiPaint.PANEL_BODY);
        graphics.fill(tx + 1, ty, tx + TAB_W - 1, ty + 1, GuiPaint.PANEL_HI);
        graphics.fill(tx, ty + 1, tx + 1, ty + TAB_H - 1, GuiPaint.PANEL_HI);
        graphics.fill(tx + 1, ty + TAB_H - 1, tx + TAB_W - 1, ty + TAB_H, GuiPaint.PANEL_LO);
        graphics.fill(tx + TAB_W - 1, ty + 1, tx + TAB_W, ty + TAB_H - 1, GuiPaint.PANEL_LO);

        // 图标：玄枢学那枚「三条滑杆 + 错开滑钮」
        int ink = COL_TITLE;
        graphics.fill(tx + 3, ty + 4, tx + 11, ty + 5, ink);
        graphics.fill(tx + 3, ty + 8, tx + 11, ty + 9, ink);
        graphics.fill(tx + 3, ty + 12, tx + 11, ty + 13, ink);
        graphics.fill(tx + 5, ty + 3, tx + 7, ty + 6, ink);
        graphics.fill(tx + 9, ty + 7, tx + 11, ty + 10, ink);
        graphics.fill(tx + 4, ty + 11, tx + 6, ty + 14, ink);
    }

    private void drawWindow(GuiGraphics graphics, Font font, int wx, int wy) {
        roundedFill(graphics, wx - 1, wy - 1, wx + WIN_W + 1, wy + WIN_H + 1,
                GuiPaint.PANEL_EDGE);
        roundedFill(graphics, wx, wy, wx + WIN_W, wy + WIN_H, GuiPaint.PANEL_BODY);
        graphics.fill(wx + 1, wy, wx + WIN_W - 1, wy + 1, GuiPaint.PANEL_HI);
        graphics.fill(wx, wy + 1, wx + 1, wy + WIN_H - 1, GuiPaint.PANEL_HI);
        graphics.fill(wx + 1, wy + WIN_H - 1, wx + WIN_W - 1, wy + WIN_H, GuiPaint.PANEL_LO);
        graphics.fill(wx + WIN_W - 1, wy + 1, wx + WIN_W, wy + WIN_H - 1, GuiPaint.PANEL_LO);

        Component title = Component.translatable("gui.skydeityherbs.io.title");
        graphics.drawString(font, title, wx + (WIN_W - font.width(title)) / 2,
                wy + 5, COL_TITLE, false);

        if (this.source.hasFluid()) {
            drawModeTabs(graphics, font, wx, wy);
        }

        for (int face = 0; face < 6; face++) {
            drawFace(graphics, wx, wy, face);
        }

        int ly = wy + LEGEND_Y;
        drawLegend(graphics, font, wx + 7, ly, COL_INPUT, "gui.skydeityherbs.io.input");
        drawLegend(graphics, font, wx + 45, ly, COL_OUTPUT, "gui.skydeityherbs.io.output");
        drawLegend(graphics, font, wx + 7, ly + LEGEND_ROW, COL_BOTH, "gui.skydeityherbs.io.both");
    }

    /** 「物品 / 流体」两个小页签：位置就是玄枢学「严格输入」按钮那一行。 */
    private void drawModeTabs(GuiGraphics graphics, Font font, int wx, int wy) {
        int total = MODE_TAB_W * 2 + MODE_TAB_GAP;
        int x0 = wx + (WIN_W - total) / 2;
        int y = wy + MODE_TAB_Y;
        drawModeTab(graphics, font, x0, y,
                Component.translatable("gui.skydeityherbs.io.tab_item"), !this.fluidTab, COL_INPUT);
        drawModeTab(graphics, font, x0 + MODE_TAB_W + MODE_TAB_GAP, y,
                Component.translatable("gui.skydeityherbs.io.tab_fluid"), this.fluidTab, COL_FLUID);
    }

    /**
     * 立体小按钮（AE 亮色风）：最外 1 像素近黑圆角描边，里面做成 1 像素浮雕——
     * 选中的是凸面（面板体 + 上左冷白 + 下右灰影，底部再加 1 像素主题色条），
     * 未选中的是凹面（槽底 + 下右压暗）。
     */
    private void drawModeTab(GuiGraphics graphics, Font font, int x, int y,
                             Component text, boolean active, int accent) {
        int x1 = x + MODE_TAB_W, y1 = y + MODE_TAB_H;
        roundedFill(graphics, x, y, x1, y1, GuiPaint.PANEL_EDGE);
        if (active) {
            roundedFill(graphics, x + 1, y + 1, x1 - 1, y1 - 1, GuiPaint.PANEL_BODY);
            graphics.fill(x + 1, y + 1, x1 - 2, y + 2, GuiPaint.PANEL_HI);
            graphics.fill(x + 1, y + 2, x + 2, y1 - 2, GuiPaint.PANEL_HI);
            graphics.fill(x1 - 2, y + 1, x1 - 1, y1 - 1, GuiPaint.PANEL_LO);
            graphics.fill(x + 2, y1 - 2, x1 - 2, y1 - 1, GuiPaint.PANEL_LO);
            graphics.fill(x + 2, y1 - 3, x1 - 2, y1 - 2, accent);
            graphics.drawString(font, text, x + (MODE_TAB_W - font.width(text)) / 2, y + 2,
                    COL_TITLE, false);
        } else {
            roundedFill(graphics, x + 1, y + 1, x1 - 1, y1 - 1, GuiPaint.SLOT_FILL);
            graphics.fill(x1 - 2, y + 1, x1 - 1, y1 - 1, COL_TAB_SUNKEN);
            graphics.fill(x + 2, y1 - 2, x1 - 2, y1 - 1, COL_TAB_SUNKEN);
            graphics.drawString(font, text, x + (MODE_TAB_W - font.width(text)) / 2, y + 2,
                    GuiPaint.TEXT_SOFT, false);
        }
    }

    private void drawLegend(GuiGraphics graphics, Font font, int lx, int ly, int color, String key) {
        graphics.fill(lx, ly + 1, lx + 6, ly + 7, color);
        graphics.drawString(font, Component.translatable(key), lx + 8, ly, COL_TITLE, false);
    }

    /** 一个面：粗描边 + 模式底色 + 底部暗条，格内画该面外侧的方块（与玄枢学逐像素一致）。 */
    private void drawFace(GuiGraphics graphics, int wx, int wy, int face) {
        int bx = wx + GRID_X + CELL_POS[face][1] * (CELL + GAP);
        int by = wy + GRID_Y + CELL_POS[face][0] * (CELL + GAP);
        int mode = this.fluidTab ? this.source.fluidMode(face) : this.source.sideMode(face);

        graphics.fill(bx, by, bx + CELL, by + CELL, GuiPaint.PANEL_EDGE);
        graphics.fill(bx + 1, by + 1, bx + CELL - 1, by + CELL - 1, modeColor(mode));
        graphics.fill(bx + 1, by + CELL - 4, bx + CELL - 1, by + CELL - 1, modeDark(mode));

        ItemStack neighbour = neighbourStack(face);
        if (!neighbour.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(bx + 1.0F, by + 1.0F, 1.0F);
            graphics.pose().scale(1.125F, 1.125F, 1.0F);
            graphics.renderItem(neighbour, 0, 0);
            graphics.pose().popPose();
        }
    }

    private ItemStack neighbourStack(int face) {
        Block block = BuiltInRegistries.BLOCK.byId(this.source.neighbourId(face));
        return block == null ? ItemStack.EMPTY : new ItemStack(block);
    }

    private static int modeColor(int mode) {
        return switch (mode) {
            case 1 -> COL_INPUT;
            case 2 -> COL_OUTPUT;
            case 3 -> COL_BOTH;
            default -> COL_OFF;
        };
    }

    private static int modeDark(int mode) {
        return switch (mode) {
            case 1 -> COL_INPUT_DK;
            case 2 -> COL_OUTPUT_DK;
            case 3 -> COL_BOTH_DK;
            default -> COL_OFF_DK;
        };
    }

    /** 圆角 1 像素的实心矩形：四角各缺一格（玄枢学的 {@code roundedFill}）。 */
    private static void roundedFill(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0 + 1, y0, x1 - 1, y1, color);
        graphics.fill(x0, y0 + 1, x1, y1 - 1, color);
    }

    // ---------------------------------------------------------------- 交互

    /** 返回 true 表示这次点击被面板吃掉。 */
    public boolean mouseClicked(double mouseX, double mouseY, int button,
                                Minecraft minecraft, int leftPos, int topPos) {
        if (button != 0) {
            return false;
        }
        if (overTab(mouseX, mouseY, leftPos, topPos)) {
            this.open = !this.open;
            clickSound(minecraft);
            return true;
        }
        if (!this.open) {
            return false;
        }
        if (this.source.hasFluid()) {
            if (overModeTab(mouseX, mouseY, leftPos, topPos, false)) {
                this.fluidTab = false;
                clickSound(minecraft);
                return true;
            }
            if (overModeTab(mouseX, mouseY, leftPos, topPos, true)) {
                this.fluidTab = true;
                clickSound(minecraft);
                return true;
            }
        }
        for (int face = 0; face < 6; face++) {
            if (overCell(face, mouseX, mouseY, leftPos, topPos)) {
                if (minecraft != null && minecraft.gameMode != null) {
                    // 流体那一套用 6~11，物品仍是 0~5
                    minecraft.gameMode.handleInventoryButtonClick(
                            this.source.menu().containerId, this.fluidTab ? 6 + face : face);
                }
                clickSound(minecraft);
                return true;
            }
        }
        return false;
    }

    private static void clickSound(Minecraft minecraft) {
        if (minecraft != null && minecraft.getSoundManager() != null) {
            minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
        }
    }

    private int configX(int leftPos) {
        int left = leftPos - WIN_W - 22;
        return left >= 2 ? left : leftPos + 176 + 22;
    }

    private int configY(int topPos) {
        return topPos + 12;
    }

    private boolean overTab(double mouseX, double mouseY, int leftPos, int topPos) {
        int x = leftPos - TAB_W - TAB_GAP;
        int y = topPos + TAB_Y;
        return mouseX >= x - 1 && mouseX < x + TAB_W + 1
                && mouseY >= y - 1 && mouseY < y + TAB_H + 1;
    }

    private boolean overModeTab(double mouseX, double mouseY, int leftPos, int topPos, boolean fluid) {
        int wx = configX(leftPos), wy = configY(topPos);
        int total = MODE_TAB_W * 2 + MODE_TAB_GAP;
        int x0 = wx + (WIN_W - total) / 2;
        int x = fluid ? x0 + MODE_TAB_W + MODE_TAB_GAP : x0;
        int y = wy + MODE_TAB_Y;
        return mouseX >= x && mouseX < x + MODE_TAB_W
                && mouseY >= y && mouseY < y + MODE_TAB_H;
    }

    private boolean overCell(int face, double mouseX, double mouseY, int leftPos, int topPos) {
        int wx = configX(leftPos), wy = configY(topPos);
        int x = wx + GRID_X + CELL_POS[face][1] * (CELL + GAP);
        int y = wy + GRID_Y + CELL_POS[face][0] * (CELL + GAP);
        return mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
    }
}
