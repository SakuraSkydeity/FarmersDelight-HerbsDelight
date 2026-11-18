package skydeity.herbs.kitchen.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * 厨锅界面的画笔（AE 亮色风）。
 *
 * <p>面板与槽位<b>照抄玄枢学那三台机器的 {@code XuanshuGui}</b>（AE2 1.21 压印器的骨架）：
 * 一层平色 + 上左 1 像素冷白 + 下右 1 像素灰影 + 最外 1 像素近黑；槽位是「冷白细框 +
 * 比面板更暗的底 + 顶上更深的影」。<b>不贴底图</b>，全部用 {@code fill} 画 ——
 * 跟着分辨率走，不会糊。</p>
 *
 * <p>进度箭是第 6 批从「玄枢炎炉」搬过来的<b>符文箭</b>：箭杆两端圆头、箭尾一道内凹缺口，
 * 轨道是深色凹槽，进度从左往右灌三段渐变，前沿 1 像素灵光。这里只把青绿换成自家的粉紫。</p>
 *
 * <p>第 12 批只动了「成品→输出」那枚<b>朝下小三角</b>：改成按行收窄的等腰三角，
 * 底边收成 1 像素尖，水平中心对齐输出槽 16×16 内容区的中心（{@code x + 124 + 8}）。</p>
 */
final class GuiPaint {

    // ---- AE2 面板调色板（与玄枢学三台机器同一套） ----

    /** 面板体（浅灰蓝）。 */
    static final int PANEL_BODY = 0xFFE4E7F2;
    /** 面板内上 / 左高光（冷白）。 */
    static final int PANEL_HI = 0xFFFFFFFF;
    /** 面板内下 / 右灰影。 */
    static final int PANEL_LO = 0xFFA7AEC6;
    /** 最外一圈近黑描边。 */
    static final int PANEL_EDGE = 0xFF454C68;

    /** 槽底（比面板暗一档）。 */
    static final int SLOT_FILL = 0xFFC8CCDE;
    /** 槽内顶部那道更深的影。 */
    static final int SLOT_TOP = 0xFFDADFED;

    // ---- 符文进度箭 ----

    private static final int ARROW_EDGE = 0xFF3B3B4F;
    private static final int ARROW_CHANNEL = 0xFFA6ABBE;
    private static final int ARROW_CHANNEL_TOP = 0xFF8B90A6;
    private static final int ARROW_HEAD = 0xFF8E93A8;
    private static final int ARROW_SHADOW = 0xFF9BA0B0;

    /** 填充三段：顶亮粉 / 腰粉紫 / 底深紫；前沿灵光近乎白粉。 */
    private static final int FILL_HI = 0xFFF3B4DE;
    private static final int FILL_MID = 0xFFD96FB4;
    private static final int FILL_LO = 0xFF8E3577;
    private static final int FILL_GLINT = 0xFFFFE8F6;

    /** 箭杆占高度的比例。 */
    private static final double ARROW_TAIL_RATIO = 0.46;
    /** 箭尾内凹缺口的深度（像素，正中最深）。 */
    private static final int ARROW_NOTCH = 2;

    /** 描边用：不内缩。 */
    private static final int EDGE = 0;
    /** 内芯用：左右各内缩 1 像素，保证不越出描边。 */
    private static final int INNER = 1;

    /** 正文与强调字色。 */
    static final int TEXT_SOFT = 0xFF6E7794;

    private GuiPaint() {
    }

    /** AE 面板：近黑描边 + 浅灰蓝面 + 上左冷白 + 下右灰影。 */
    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y, PANEL_EDGE);
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, PANEL_EDGE);
        g.fill(x - 1, y, x, y + h, PANEL_EDGE);
        g.fill(x + w, y, x + w + 1, y + h, PANEL_EDGE);
        g.fill(x, y, x + w, y + h, PANEL_BODY);
        g.fill(x, y, x + w - 1, y + 1, PANEL_HI);
        g.fill(x, y, x + 1, y + h - 1, PANEL_HI);
        g.fill(x + 1, y + h - 1, x + w, y + h, PANEL_LO);
        g.fill(x + w - 1, y + 1, x + w, y + h, PANEL_LO);
    }

    /** 一格 18×18 槽位（传左上角，即 {@code slot.x - 1}）。 */
    static void slot(GuiGraphics g, int sx, int sy) {
        g.fill(sx, sy, sx + 18, sy + 18, PANEL_HI);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT_FILL);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 2, SLOT_TOP);
    }

    /**
     * 朝下的小三角（成品格 → 输出格的流向指示）。
     *
     * <p>按行收窄的等腰三角：每行宽度 {@code round(width × 剩余比例)}，
     * 从 {@code width} 收到 2 像素的尖。宽度取<b>偶数</b>、中心用 {@code 131.5} 这种半数坐标，
     * 才能和 16×16 槽位内容区（{@code x+124 .. x+139}，中心 131.5）严格对齐 ——
     * 奇数宽度只能落在半像素上，看上去就会「歪」。</p>
     *
     * @param cx    三角形中心的列（可以是半数，例如 {@code x + 131.5}）
     * @param width 顶边宽度（偶数，12 → 12/10/8/6/4/2）
     * @param h     行数
     */
    static void downTriangle(GuiGraphics g, double cx, int y, int width, int h) {
        if (width < 2 || h < 2) {
            return;
        }
        for (int i = 0; i < h; i++) {
            int w = Math.max(1, (int) Math.round(width * (1.0D - (double) i / h)));
            int x0 = (int) Math.round(cx - (w - 1) / 2.0D);
            for (int k = 0; k < w; k++) {
                boolean edge = k == 0 || k == w - 1 || i == h - 1;
                int color = edge ? ARROW_EDGE : ARROW_CHANNEL;
                g.fill(x0 + k, y + i, x0 + k + 1, y + i + 1, color);
            }
        }
    }

    /**
     * 符文进度箭（画法照玄枢炎炉：圆头箭杆 + 内凹箭羽 + 三段灌色 + 前沿灵光）。
     *
     * @param ratio 进度 {@code [0,1]}，箭杆先满、最后才点亮箭头尖
     */
    static void progressArrow(GuiGraphics g, int x, int y, int w, int h, float ratio) {
        if (w < 6 || h < 4) {
            return;
        }
        int headW = headWidth(w, h);
        int tailW = Math.max(1, w - headW);
        int tailTop = shaftTop(h);
        int tailH = shaftHeight(h);

        // ① 投影 → ② 描边
        outline(g, x, y + 1, w, h, ARROW_SHADOW);
        outline(g, x, y, w, h, ARROW_EDGE);

        // ③ 轨道：箭杆是凹槽，箭头是实心灰
        int shaftY0 = y + tailTop;
        int shaftY1 = shaftY0 + tailH;
        g.fill(x + 1, shaftY0 + 1, x + tailW, shaftY1 - 1, ARROW_CHANNEL);
        g.fill(x + 1, shaftY0 + 1, x + tailW, shaftY0 + 2, ARROW_CHANNEL_TOP);
        headShape(g, x, y, x + tailW, headW, h, ARROW_HEAD, 0, h, INNER);

        // ④ 按进度灌粉芯：底(深紫) → 腰(粉紫) → 顶(亮粉)
        int span = w - 2;
        int fill = Mth.clamp(Mth.ceil(Mth.clamp(ratio, 0.0F, 1.0F) * span), 0, span);
        if (fill <= 0) {
            return;
        }
        int hiRow = 1 + (int) Math.ceil((h - 2) * 0.28);
        int midRow = 1 + (int) Math.ceil((h - 2) * 0.62);

        // 用裁剪把灌色限制在前 fill 列：箭头斜边也能严格止步，不会戳出描边
        g.enableScissor(x + 1, y + 1, x + 1 + fill, y + h - 1);
        g.fill(x + 1, shaftY0 + 1, x + tailW, shaftY1 - 1, FILL_LO);
        headShape(g, x, y, x + tailW, headW, h, FILL_LO, 1, h - 1, INNER);
        fillAbove(g, x + 1, shaftY0 + 1, x + tailW, shaftY1 - 1, FILL_MID, y + midRow);
        headShape(g, x, y, x + tailW, headW, h, FILL_MID, 1, midRow, INNER);
        fillAbove(g, x + 1, shaftY0 + 1, x + tailW, shaftY1 - 1, FILL_HI, y + hiRow);
        headShape(g, x, y, x + tailW, headW, h, FILL_HI, 1, hiRow, INNER);
        g.fill(x + 1, shaftY0 + 1, x + tailW, shaftY0 + 2, FILL_GLINT);
        g.disableScissor();

        // ⑤ 前沿 1 像素灵光
        int glintX = x + fill - 1;
        if (glintX <= x + tailW - 1) {
            g.fill(glintX, shaftY0 + 1, glintX + 1, shaftY1 - 1, FILL_GLINT);
        }
        headGlint(g, y, x + tailW, headW, h, glintX);
    }

    /** 前沿灵光：只在箭头三角形内部、且正好落在 {@code col} 这一列的若干行上落笔。 */
    private static void headGlint(GuiGraphics g, int y, int headLeft, int headW, int hRef, int col) {
        double half = Math.max(0.5, (hRef - 1) / 2.0);
        for (int row = 1; row < hRef - 1; row++) {
            double t = 1.0 - Math.abs(row - (hRef - 1) / 2.0) / half;
            if (t <= 0.0) {
                continue;
            }
            int back = headLeft + (int) Math.round(ARROW_NOTCH * t) + INNER;
            int front = headLeft + (int) Math.round(headW * t) - INNER;
            if (col >= back && col < front) {
                g.fill(col, y + row, col + 1, y + row + 1, FILL_GLINT);
            }
        }
    }

    private static int headWidth(int w, int h) {
        return Math.min(h, Math.max(2, w - 2));
    }

    private static int shaftTop(int h) {
        return (h - shaftHeight(h)) / 2;
    }

    private static int shaftHeight(int h) {
        return Math.max(2, (int) Math.round(h * ARROW_TAIL_RATIO));
    }

    /** 整支箭的外形：圆头箭杆 + 三角箭头。 */
    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        int headW = headWidth(w, h);
        int tailW = Math.max(1, w - headW);
        int tailTop = shaftTop(h);
        int tailH = shaftHeight(h);
        g.fill(x + 1, y + tailTop, x + tailW, y + tailTop + 1, color);
        g.fill(x, y + tailTop + 1, x + tailW, y + tailTop + tailH - 1, color);
        g.fill(x + 1, y + tailTop + tailH - 1, x + tailW, y + tailTop + tailH, color);
        headShape(g, x, y, x + tailW, headW, h, color, 0, h, EDGE);
    }

    /** 三角箭头：后缘按 {@code t} 收出内凹缺口（箭羽轮廓）。 */
    private static void headShape(GuiGraphics g, int x, int y, int headLeft, int headW,
                                  int hRef, int color, int rowFrom, int rowTo, int inset) {
        if (headW < 2) {
            return;
        }
        double half = Math.max(0.5, (hRef - 1) / 2.0);
        for (int row = Math.max(0, rowFrom); row < Math.min(hRef, rowTo); row++) {
            double t = 1.0 - Math.abs(row - (hRef - 1) / 2.0) / half;
            if (t <= 0.0) {
                continue;
            }
            int back = headLeft + (int) Math.round(ARROW_NOTCH * t) + inset;
            int front = headLeft + (int) Math.round(headW * t) - inset;
            if (back < front) {
                g.fill(back, y + row, front, y + row + 1, color);
            }
        }
    }

    /** 把一段矩形里「低于 {@code upperY}」的那部分换个颜色（叠竖直渐变用）。 */
    private static void fillAbove(GuiGraphics g, int x0, int y0, int x1, int y1, int color, int upperY) {
        int low = Math.max(y0, Math.min(y1, upperY));
        if (y0 < low) {
            g.fill(x0, y0, x1, low, color);
        }
    }
}
