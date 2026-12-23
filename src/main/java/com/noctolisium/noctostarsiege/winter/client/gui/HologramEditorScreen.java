package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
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
    private final BlockPos pos;
    private int colorIndex;
    private final String initialText;
    private EditBox textInput;

    public HologramEditorScreen(BlockPos var1, int var2, String var3) {
        super(Component.literal("Проектор Звёздной Голограммы"));
        this.pos = var1;
        this.colorIndex = Math.floorMod(var2, COLORS.length);
        this.initialText = var3 != null ? var3 : "";
    }

    protected void init() {
        this.clearWidgets();
        int var1 = Math.min(340, this.width - 16);
        int var2 = Math.min(220, this.height - 16);
        int var3 = (this.width - var1) / 2;
        int var4 = (this.height - var2) / 2;
        int var5 = var1 - 56;
        int var6 = var3 + 28;
        this.textInput = new EditBox(this.font, var6, var4 + 72, var5, 22, Component.literal("Текст голограммы"));
        this.textInput.setMaxLength(64);
        this.textInput.setValue(this.initialText);
        this.addRenderableWidget(this.textInput);
        this.addRenderableWidget(
            new FestiveButton(
                var6,
                var4 + 104,
                var5,
                24,
                Component.literal("Свечение: " + COLORS[this.colorIndex]),
                this.font,
                FestiveButton.Style.WOOD,
                ICO_HOLO,
                false,
                var1x -> {
                    this.colorIndex = (this.colorIndex + 1) % COLORS.length;
                    var1x.setMessage(Component.literal("Свечение: " + COLORS[this.colorIndex]));
                }
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                var6,
                var4 + 136,
                var5,
                26,
                Component.literal("Применить и зажечь кристалл"),
                this.font,
                FestiveButton.Style.ACCENT,
                ICO_AURA,
                false,
                var1x -> {
                    String var2x = this.textInput != null ? this.textInput.getValue() : "";
                    ClientPlayNetworking.send(new WinterNetworking.UpdateBlockGuiPayload("hologram", this.pos, this.colorIndex, 0, var2x, true));
                    this.onClose();
                }
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                var3 + var1 / 2 - 52,
                var4 + var2 - 32,
                104,
                22,
                Component.literal("Отмена"),
                this.font,
                FestiveButton.Style.WOOD,
                ICO_CLOSE,
                false,
                var1x -> this.onClose()
            )
        );
    }

    public void extractRenderState(GuiGraphicsExtractor var1) {
        var1.fill(0, 0, this.width, this.height, -1878257120);
        int var2 = Math.min(340, this.width - 16);
        int var3 = Math.min(220, this.height - 16);
        int var4 = (this.width - var2) / 2;
        int var5 = (this.height - var3) / 2;
        var1.blit(GuiPipeline.TEXTURED, DIALOG_PANEL, var4, var5, 0.0F, 0.0F, var2, var3, var2, var3);
        int var6 = var4 + var2 / 2;
        var1.centeredText(this.font, this.title, var6, var5 + 24, -3908);
        int var7 = this.font.width(this.title);
        var1.blit(GuiPipeline.TEXTURED, ICO_HOLO, var6 - var7 / 2 - 20, var5 + 20, 0.0F, 0.0F, 14, 14, 14, 14);
        var1.blit(GuiPipeline.TEXTURED, ICO_HOLO, var6 + var7 / 2 + 6, var5 + 20, 0.0F, 0.0F, 14, 14, 14, 14);
        var1.text(this.font, "Надпись над проектором:", var4 + 28, var5 + 59, -6502);
        int var8 = var4 + var2 - 42;
        int var9 = var5 + 108;
        var1.fill(var8 - 1, var9 - 1, var8 + 17, var9 + 17, -8062);
        var1.fill(var8, var9, var8 + 16, var9 + 16, GLOW_COLS[this.colorIndex]);
        super.extractRenderState(var1);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
