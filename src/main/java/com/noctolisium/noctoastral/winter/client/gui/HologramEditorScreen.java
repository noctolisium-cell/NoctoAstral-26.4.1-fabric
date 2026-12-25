package com.noctolisium.noctoastral.winter.client.gui;

import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.winter.network.WinterNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class HologramEditorScreen extends Screen {
    private static final Identifier DIALOG_PANEL = WinterModule.id("textures/gui/dialog_panel.png");
    private static final Identifier ICO_HOLO = WinterModule.id("textures/gui/icon_hologram.png");
    private static final Identifier ICO_AURA = WinterModule.id("textures/gui/icon_aura.png");
    private static final Identifier ICO_CLOSE = WinterModule.id("textures/gui/icon_close.png");
    private static final String[] COLORS = new String[]{"Ледяной сапфир", "Золотой янтарь", "Аметист заката", "Северное сияние"};
    private static final int[] GLOW_COLS = new int[]{-11087105, -15274, -4031233, -10947912};
    private static final int KEY_ENTER = 257;
    private static final int KEY_KP_ENTER = 335;

    private final BlockPos pos;
    private int colorIndex;
    private final String initialText;
    private MultiLineEditBox textInput;

    public HologramEditorScreen(BlockPos pos, int colorIndex, String initialText) {
        super(Component.literal("Проектор Звёздной Голограммы"));
        this.pos = pos;
        this.colorIndex = Math.floorMod(colorIndex, COLORS.length);
        this.initialText = initialText != null ? initialText : "";
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int panelW = Math.min(340, this.width - 16);
        int panelH = Math.min(252, this.height - 16);
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2;
        int innerW = panelW - 56;
        int innerX = panelX + 28;

        this.textInput = MultiLineEditBox.builder()
            .setX(innerX)
            .setY(panelY + 64)
            .setPlaceholder(Component.literal("Введите текст..."))
            .build(this.font, innerW, 56, Component.literal("Текст голограммы"));
        this.textInput.setCharacterLimit(160);
        this.textInput.setLineLimit(5);
        this.textInput.setValue(this.initialText);
        this.addRenderableWidget(this.textInput);
        this.setInitialFocus(this.textInput);

        this.addRenderableWidget(
            new FestiveButton(
                innerX,
                panelY + 130,
                innerW - 24,
                24,
                Component.literal("Свечение: " + COLORS[this.colorIndex]),
                this.font,
                FestiveButton.Style.WOOD,
                ICO_HOLO,
                false,
                btn -> {
                    this.colorIndex = (this.colorIndex + 1) % COLORS.length;
                    btn.setMessage(Component.literal("Свечение: " + COLORS[this.colorIndex]));
                }
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                innerX,
                panelY + 162,
                innerW,
                26,
                Component.literal("Применить и зажечь кристалл"),
                this.font,
                FestiveButton.Style.ACCENT,
                ICO_AURA,
                false,
                btn -> this.applyAndClose()
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                panelX + panelW / 2 - 52,
                panelY + panelH - 32,
                104,
                22,
                Component.literal("Отмена"),
                this.font,
                FestiveButton.Style.WOOD,
                ICO_CLOSE,
                false,
                btn -> this.onClose()
            )
        );
    }

    private void applyAndClose() {
        String value = this.textInput != null ? this.textInput.getValue() : "";
        ClientPlayNetworking.send(new WinterNetworking.UpdateBlockGuiPayload("hologram", this.pos, this.colorIndex, 0, value, true));
        this.onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.textInput != null && this.getFocused() == this.textInput
                && (event.key() == KEY_ENTER || event.key() == KEY_KP_ENTER)) {
            if (event.hasShiftDown()) {
                return this.textInput.keyPressed(new KeyEvent(event.key(), 0, 0, false));
            }
            this.applyAndClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, -1878257120);
        int panelW = Math.min(340, this.width - 16);
        int panelH = Math.min(252, this.height - 16);
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2;
        graphics.blit(GuiPipeline.TEXTURED, DIALOG_PANEL, panelX, panelY, 0.0F, 0.0F, panelW, panelH, panelW, panelH);
        int centerX = panelX + panelW / 2;
        graphics.centeredText(this.font, this.title, centerX, panelY + 22, -3908);
        int titleW = this.font.width(this.title);
        graphics.blit(GuiPipeline.TEXTURED, ICO_HOLO, centerX - titleW / 2 - 20, panelY + 18, 0.0F, 0.0F, 14, 14, 14, 14);
        graphics.blit(GuiPipeline.TEXTURED, ICO_HOLO, centerX + titleW / 2 + 6, panelY + 18, 0.0F, 0.0F, 14, 14, 14, 14);
        graphics.text(this.font, "Надпись (Shift+Enter — перенос):", panelX + 28, panelY + 51, -6502);
        super.extractRenderState(graphics);
        int swatchX = panelX + panelW - 46;
        int swatchY = panelY + 134;
        graphics.fill(swatchX - 1, swatchY - 1, swatchX + 17, swatchY + 17, -8062);
        graphics.fill(swatchX, swatchY, swatchX + 16, swatchY + 16, GLOW_COLS[this.colorIndex]);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
