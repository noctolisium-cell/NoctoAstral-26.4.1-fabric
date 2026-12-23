package com.noctolisium.noctostarsiege.crusher.client;

import com.noctolisium.noctostarsiege.crusher.HandCrusherMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Индустриальный GUI ручного дробителя (в стиле AE2 Grindstone / Simple Grinder):
 * - Слот сырья слева, слот готовой пыли справа, шестерня-дробилка и шкала помола по центру.
 * - Интерактивная кнопка «Крутить» (Shift+клик — полный цикл сразу).
 * - 100% нативный GuiGraphicsExtractor (Vulkan + OpenGL safe).
 */
public class HandCrusherScreen extends AbstractContainerScreen<HandCrusherMenu> {
    private Button crankButton;
    private int visualSpinStep = 0;

    public HandCrusherScreen(HandCrusherMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 166);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int btnX = this.leftPos + 63;
        int btnY = this.topPos + 56;
        this.crankButton = Button.builder(Component.translatable("gui.noctostarsiege.hand_crusher.crank"), btn -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                boolean fullCycle = this.minecraft.hasShiftDown();
                int buttonId = fullCycle ? HandCrusherMenu.BUTTON_CRANK_FULL : HandCrusherMenu.BUTTON_CRANK_STEP;
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
                this.visualSpinStep = (this.visualSpinStep + (fullCycle ? 4 : 1)) & 3;
            }
        }).bounds(btnX, btnY, 50, 16).build();
        this.addRenderableWidget(this.crankButton);
        updateButtonState();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtonState();
    }

    private void updateButtonState() {
        if (this.crankButton != null) {
            this.crankButton.active = this.menu.canCrushNow();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        // Внешняя тёмная индустриальная рамка + фаска (металл/камень)
        graphics.fill(x, y, x + w, y + h, 0xFF1A1E24);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF3A414D);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF2B303A);

        // Внутренняя верхняя рабочая камера дробителя
        graphics.fill(x + 8, y + 17, x + w - 8, y + 76, 0xFF20242C);
        graphics.fill(x + 9, y + 18, x + w - 9, y + 75, 0xFF262B35);

        // Декоративные латунные заклёпки по углам
        drawRivet(graphics, x + 5, y + 5);
        drawRivet(graphics, x + w - 8, y + 5);
        drawRivet(graphics, x + 5, y + h - 8);
        drawRivet(graphics, x + w - 8, y + h - 8);

        // Слоты входа (44, 35) и выхода (116, 35) с акцентными рамками
        drawSlotFrame(graphics, x + 43, y + 34, 0xFF8C7343);  // латунный акцент входа
        drawSlotFrame(graphics, x + 115, y + 34, 0xFFD4A73C); // золотисто-серный акцент выхода

        // Слот-сетка инвентаря игрока (3x9 + хотбар)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(graphics, x + 7 + col * 18, y + 83 + row * 18, 0xFF454C59);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(graphics, x + 7 + col * 18, y + 141, 0xFF454C59);
        }

        // Механизм дробления по центру (x + 68 .. x + 108, y + 32 .. y + 52)
        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        float pct = Math.clamp((float) progress / (float) maxProgress, 0.0f, 1.0f);

        // Стрелка-шкала прогресса
        int barX = x + 68;
        int barY = y + 39;
        int barW = 40;
        int barH = 8;
        graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF14181F);
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF1E242E);

        int fillW = (int) (barW * pct);
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + barH, 0xFFE5B83B);
            graphics.fill(barX, barY, barX + fillW, barY + 2, 0xFFFFE57F);
        }

        // Деления 4 этапов помола на шкале
        for (int i = 1; i < maxProgress; i++) {
            int sepX = barX + (barW * i) / maxProgress;
            graphics.fill(sepX, barY, sepX + 1, barY + barH, 0xFF14181F);
        }

        // Мини-шестерёнка над шкалой, вращающаяся при каждом обороте рукоятки
        int gearCx = x + 88;
        int gearCy = y + 27;
        boolean diag = ((progress + this.visualSpinStep) & 1) == 1;
        int gearCol = this.menu.canCrushNow() ? 0xFFE0B44A : 0xFF6B7380;
        graphics.fill(gearCx - 3, gearCy - 3, gearCx + 4, gearCy + 4, gearCol);
        graphics.fill(gearCx - 1, gearCy - 1, gearCx + 2, gearCy + 2, 0xFF20242C);
        if (!diag) {
            graphics.fill(gearCx - 1, gearCy - 5, gearCx + 2, gearCy - 3, gearCol);
            graphics.fill(gearCx - 1, gearCy + 4, gearCx + 2, gearCy + 6, gearCol);
            graphics.fill(gearCx - 5, gearCy - 1, gearCx - 3, gearCy + 2, gearCol);
            graphics.fill(gearCx + 4, gearCy - 1, gearCx + 6, gearCy + 2, gearCol);
        } else {
            graphics.fill(gearCx - 5, gearCy - 5, gearCx - 3, gearCy - 3, gearCol);
            graphics.fill(gearCx + 4, gearCy - 5, gearCx + 6, gearCy - 3, gearCol);
            graphics.fill(gearCx - 5, gearCy + 4, gearCx - 3, gearCy + 6, gearCol);
            graphics.fill(gearCx + 4, gearCy + 4, gearCx + 6, gearCy + 6, gearCol);
        }
    }

    private static void drawSlotFrame(GuiGraphicsExtractor graphics, int sx, int sy, int border) {
        graphics.fill(sx, sy, sx + 18, sy + 18, border);
        graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF181C22);
    }

    private static void drawRivet(GuiGraphicsExtractor graphics, int rx, int ry) {
        graphics.fill(rx, ry, rx + 3, ry + 3, 0xFF6E5A35);
        graphics.fill(rx, ry, rx + 2, ry + 2, 0xFFB89652);
    }
}
