package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.client.config.WinterClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public abstract class AbstractWinterDialogScreen extends Screen {
    private static final int DIALOG_TEX_WIDTH = 340;
    private static final int DIALOG_TEX_HEIGHT = 220;
    private static final int DIALOG_SLICE_BORDER = 16;
    private static final int TITLE_PLATE_BG = -1441066739;
    private static final int TITLE_DIVIDER_TOP = -1713390994;
    private static final int TITLE_DIVIDER_BOTTOM = -1726870776;
    private static final int SWATCH_OUTER_BORDER = -15068658;
    private static final int SWATCH_INNER_BORDER = -1783422;
    private static final int SWATCH_SPECULAR = 1442840575;
    protected final int maxPanelWidth;
    protected final int maxPanelHeight;

    protected AbstractWinterDialogScreen(Component title, int maxPanelWidth, int maxPanelHeight) {
        super(title);
        this.maxPanelWidth = maxPanelWidth;
        this.maxPanelHeight = maxPanelHeight;
    }

    protected int panelWidth() {
        return Math.min(this.maxPanelWidth, this.width - 16);
    }

    protected int panelHeight() {
        return Math.min(this.maxPanelHeight, this.height - 16);
    }

    protected int panelLeft() {
        return (this.width - this.panelWidth()) / 2;
    }

    protected int panelTop() {
        return (this.height - this.panelHeight()) / 2;
    }

    public static void playUiSound(SoundEvent sound, float volume, float pitch) {
        if (sound != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null && mc.player != null) {
                mc.level
                    .playLocalSound(
                        mc.player.getX(),
                        mc.player.getY(),
                        mc.player.getZ(),
                        sound,
                        SoundSource.PLAYERS,
                        volume * WinterClientConfig.winterSoundVolume,
                        pitch,
                        false
                    );
            }
        }
    }

    protected void renderDialogFrame(
        GuiGraphicsExtractor gui, int backdropColor, Identifier icon, int titleOffsetY, int iconOffsetY, int titleColor, boolean drawTitlePlate
    ) {
        gui.fill(0, 0, this.width, this.height, backdropColor);
        int pw = this.panelWidth();
        int ph = this.panelHeight();
        int px = this.panelLeft();
        int py = this.panelTop();
        blitNineSlice(gui, WinterGuiIcons.DIALOG_PANEL, px, py, pw, ph, 16, 340, 220);
        int centerX = px + pw / 2;
        int titleW = this.font.width(this.title);
        int halfTitleW = titleW / 2;
        if (drawTitlePlate) {
            gui.fill(centerX - halfTitleW - 24, py + titleOffsetY - 4, centerX + halfTitleW + 24, py + titleOffsetY + 12, -1441066739);
        }

        gui.centeredText(this.font, this.title, centerX, py + titleOffsetY, titleColor);
        if (icon != null) {
            gui.blit(GuiPipeline.TEXTURED, icon, centerX - halfTitleW - 20, py + iconOffsetY, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.blit(GuiPipeline.TEXTURED, icon, centerX + halfTitleW + 6, py + iconOffsetY, 0.0F, 0.0F, 14, 14, 14, 14);
        }

        int dividerY = py + titleOffsetY + 15;
        gui.fill(px + 20, dividerY, px + pw - 20, dividerY + 1, -1713390994);
        gui.fill(px + 20, dividerY + 1, px + pw - 20, dividerY + 2, -1726870776);
    }

    public static void renderSectionBox(GuiGraphicsExtractor gui, int x, int y, int width, int height) {
        gui.fill(x, y, x + width, y + height, -2145906932);
        gui.fill(x, y, x + width, y + 1, -1720692938);
        gui.fill(x, y + height - 1, x + width, y + height, -1341257722);
        gui.fill(x, y, x + 1, y + height, -2007483094);
        gui.fill(x + width - 1, y, x + width, y + height, -1341257722);
    }

    public static void renderColorSwatch(GuiGraphicsExtractor gui, int x, int y, int argbColor) {
        gui.fill(x - 2, y - 2, x + 18, y + 18, -15068658);
        gui.fill(x - 1, y - 1, x + 17, y + 17, -1783422);
        gui.fill(x, y, x + 16, y + 16, argbColor);
        gui.fill(x, y, x + 16, y + 2, 1442840575);
    }

    public static void blitNineSlice(GuiGraphicsExtractor gui, Identifier texture, int x, int y, int width, int height, int border, int texW, int texH) {
        if (width > 0 && height > 0) {
            int b = Math.min(border, Math.min(width / 2, height / 2));
            b = Math.min(b, Math.min(texW / 2, texH / 2));
            int centerW = width - b * 2;
            int centerH = height - b * 2;
            int srcCenterW = Math.max(1, texW - b * 2);
            int srcCenterH = Math.max(1, texH - b * 2);
            gui.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, b, b, texW, texH);
            gui.blit(GuiPipeline.TEXTURED, texture, x + width - b, y, texW - b, 0.0F, b, b, texW, texH);
            gui.blit(GuiPipeline.TEXTURED, texture, x, y + height - b, 0.0F, texH - b, b, b, texW, texH);
            gui.blit(GuiPipeline.TEXTURED, texture, x + width - b, y + height - b, texW - b, texH - b, b, b, texW, texH);

            for (int ox = 0; ox < centerW; ox += srcCenterW) {
                int segW = Math.min(srcCenterW, centerW - ox);
                gui.blit(GuiPipeline.TEXTURED, texture, x + b + ox, y, b, 0.0F, segW, b, texW, texH);
                gui.blit(GuiPipeline.TEXTURED, texture, x + b + ox, y + height - b, b, texH - b, segW, b, texW, texH);
            }

            for (int oy = 0; oy < centerH; oy += srcCenterH) {
                int segH = Math.min(srcCenterH, centerH - oy);
                gui.blit(GuiPipeline.TEXTURED, texture, x, y + b + oy, 0.0F, b, b, segH, texW, texH);
                gui.blit(GuiPipeline.TEXTURED, texture, x + width - b, y + b + oy, texW - b, b, b, segH, texW, texH);
            }

            for (int oy = 0; oy < centerH; oy += srcCenterH) {
                int segH = Math.min(srcCenterH, centerH - oy);

                for (int ox = 0; ox < centerW; ox += srcCenterW) {
                    int segW = Math.min(srcCenterW, centerW - ox);
                    gui.blit(GuiPipeline.TEXTURED, texture, x + b + ox, y + b + oy, b, b, segW, segH, texW, texH);
                }
            }
        }
    }

    public boolean isPauseScreen() {
        return false;
    }
}
