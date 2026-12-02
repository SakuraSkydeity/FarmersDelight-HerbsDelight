package skydeity.herbs.kitchen.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import skydeity.herbs.SkydeityHerbs;
import skydeity.herbs.kitchen.XuanShuCookingPotMenu;
import vectorwing.farmersdelight.client.gui.CookingPotRecipeBookComponent;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * 玄枢厨锅界面（第 3 批立，第 4 批改代码绘制，第 6 批换符文箭 + 原版火苗 + 恢复配方书）。
 *
 * <p>面板、槽位、进度箭由 {@link GuiPaint} 用 {@code fill} 画（AE 亮色风，与玄枢学三台机器同一套）；
 * 火苗直接用原版熔炉的 {@code container/furnace/lit_progress} 精灵，加热时整枚点亮。
 * 槽位坐标与农夫乐事逐像素对齐（输入 30/17 起 3×2、成品 124/26、容器 92/55、输出 124/55、
 * 背包 8/84、快捷栏 8/142），所以搬运逻辑一行没改。</p>
 *
 * <p>配方书复用农夫乐事的 {@link CookingPotRecipeBookComponent} —— 第 6 批把配方类型
 * 用回 {@code farmersdelight:cooking} 之后，书里又能查到我们的菜了。</p>
 */
@ParametersAreNonnullByDefault
public class XuanShuCookingPotScreen extends AbstractContainerScreen<XuanShuCookingPotMenu>
        implements RecipeUpdateListener {

    private static final WidgetSprites RECIPE_BUTTON = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("recipe_book/button"),
            ResourceLocation.withDefaultNamespace("recipe_book/button"));

    /** 原版熔炉的火苗精灵（14×14，自下而上点亮）。 */
    private static final ResourceLocation LIT_SPRITE =
            ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");

    private static final int FLAME_W = 14;
    private static final int FLAME_H = 14;

    /** 热源图标位（火苗画在这格里）。 */
    private static final Rectangle HEAT_ICON = new Rectangle(47, 55, 17, 15);

    /** 进度箭所在格：24×17。 */
    private static final Rectangle PROGRESS_ARROW = new Rectangle(89, 25, 24, 17);

    private final CookingPotRecipeBookComponent recipeBookComponent = new CookingPotRecipeBookComponent();

    /** 左缘的六面传输配置面板（第 52 批）。 */
    private final IoConfigPanel ioPanel = new IoConfigPanel(this.menu);
    private boolean widthTooNarrow;

    public XuanShuCookingPotScreen(XuanShuCookingPotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void init() {
        super.init();
        this.widthTooNarrow = this.width < 379;
        this.titleLabelX = 28;
        this.recipeBookComponent.init(this.width, this.height, this.minecraft, this.widthTooNarrow, this.menu);
        this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
        this.addRenderableWidget(new ImageButton(this.leftPos + 5, this.height / 2 - 49, 20, 18, RECIPE_BUTTON,
                button -> {
                    this.recipeBookComponent.toggleVisibility();
                    this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
                    button.setPosition(this.leftPos + 5, this.height / 2 - 49);
                }));
        this.addWidget(this.recipeBookComponent);
        this.setInitialFocus(this.recipeBookComponent);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.recipeBookComponent.tick();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTicks) {
        if (this.recipeBookComponent.isVisible() && this.widthTooNarrow) {
            this.renderBackground(gui, mouseX, mouseY, partialTicks);
            this.recipeBookComponent.render(gui, mouseX, mouseY, partialTicks);
        } else {
            super.render(gui, mouseX, mouseY, partialTicks);
            this.recipeBookComponent.render(gui, mouseX, mouseY, partialTicks);
            this.recipeBookComponent.renderGhostRecipe(gui, this.leftPos, this.topPos, false, partialTicks);
        }

        this.renderMealDisplayTooltip(gui, mouseX, mouseY);
        this.renderHeatIndicatorTooltip(gui, mouseX, mouseY);
        this.recipeBookComponent.renderTooltip(gui, this.leftPos, this.topPos, mouseX, mouseY);
    }

    private void renderHeatIndicatorTooltip(GuiGraphics gui, int mouseX, int mouseY) {
        if (this.isHovering(HEAT_ICON.x, HEAT_ICON.y, HEAT_ICON.width, HEAT_ICON.height, mouseX, mouseY)) {
            String key = "gui." + SkydeityHerbs.MODID + ".cooking_pot."
                    + (this.menu.isHeated() ? "heated" : "not_heated");
            gui.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        }
    }

    private void renderMealDisplayTooltip(GuiGraphics gui, int mouseX, int mouseY) {
        if (this.minecraft != null && this.minecraft.player != null && this.menu.getCarried().isEmpty()
                && this.hoveredSlot != null && this.hoveredSlot.hasItem()) {
            if (this.hoveredSlot.index == 6) {
                List<Component> tooltip = new ArrayList<>();

                ItemStack mealStack = this.hoveredSlot.getItem();
                tooltip.add(((MutableComponent) mealStack.getItem().getDescription())
                        .withStyle(mealStack.getRarity().getStyleModifier()));

                ItemStack containerStack = this.menu.blockEntity.getContainer();
                if (!containerStack.isEmpty()) {
                    String container = containerStack.getItem().getDescription().getString();
                    tooltip.add(Component.translatable("gui." + SkydeityHerbs.MODID + ".cooking_pot.served_on", container)
                            .withStyle(ChatFormatting.GRAY));
                }

                gui.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
            } else {
                gui.renderTooltip(this.font, this.hoveredSlot.getItem(), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        super.renderLabels(gui, mouseX, mouseY);
        gui.drawString(this.font, this.playerInventoryTitle, 8, (this.imageHeight - 96 + 2), GuiPaint.TEXT_SOFT, false);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        GuiPaint.panel(gui, x, y, this.imageWidth, this.imageHeight);

        for (Slot slot : this.menu.slots) {
            GuiPaint.slot(gui, x + slot.x - 1, y + slot.y - 1);
        }

        // 成品格 → 输出格的流向小箭头（第 7 批；原来那道竖分隔线按用户口径删掉）
        GuiPaint.downTriangle(gui, x + 131.5D, y + 46, 12, 6);

        // 火苗：原版熔炉精灵（我们这口锅没有「烧到一半」的进度，加热就整枚点亮）
        if (this.menu.isHeated()) {
            gui.blitSprite(LIT_SPRITE, FLAME_W, FLAME_H, 0, 0,
                    x + HEAT_ICON.x, y + HEAT_ICON.y, FLAME_W, FLAME_H);
        }

        GuiPaint.progressArrow(gui, x + PROGRESS_ARROW.x, y + PROGRESS_ARROW.y,
                PROGRESS_ARROW.width, PROGRESS_ARROW.height,
                this.menu.getCookProgressionScaled() / (float) PROGRESS_ARROW.width);

        this.ioPanel.render(gui, this.font, x, y);
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return (!this.widthTooNarrow || !this.recipeBookComponent.isVisible())
                && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int buttonId) {
        if (this.ioPanel.mouseClicked(mouseX, mouseY, buttonId, this.minecraft, this.leftPos, this.topPos)) {
            return true;
        }
        if (this.recipeBookComponent.mouseClicked(mouseX, mouseY, buttonId)) {
            this.setFocused(this.recipeBookComponent);
            return true;
        }
        return this.widthTooNarrow && this.recipeBookComponent.isVisible()
                || super.mouseClicked(mouseX, mouseY, buttonId);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int x, int y, int buttonIdx) {
        boolean outside = mouseX < (double) x || mouseY < (double) y
                || mouseX >= (double) (x + this.imageWidth) || mouseY >= (double) (y + this.imageHeight);
        return outside && this.recipeBookComponent.hasClickedOutside(mouseX, mouseY, this.leftPos, this.topPos,
                this.imageWidth, this.imageHeight, buttonIdx);
    }

    @Override
    protected void slotClicked(Slot slot, int mouseX, int mouseY, ClickType clickType) {
        super.slotClicked(slot, mouseX, mouseY, clickType);
        this.recipeBookComponent.slotClicked(slot);
    }

    @Override
    public void recipesUpdated() {
        this.recipeBookComponent.recipesUpdated();
    }

    @Override
    @Nonnull
    public RecipeBookComponent getRecipeBookComponent() {
        return this.recipeBookComponent;
    }
}
