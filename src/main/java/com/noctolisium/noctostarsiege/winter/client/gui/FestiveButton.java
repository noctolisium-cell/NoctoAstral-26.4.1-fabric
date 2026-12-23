package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.Button.Plain;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class FestiveButton extends Plain {
    public static final Identifier TEX_WOOD_NORMAL = WinterModule.id("textures/gui/btn_wood_normal.png");
    public static final Identifier TEX_WOOD_HOVER = WinterModule.id("textures/gui/btn_wood_hover.png");
    public static final Identifier TEX_WOOD_SELECTED = WinterModule.id("textures/gui/btn_wood_selected.png");
    public static final Identifier TEX_ACCENT_NORMAL = WinterModule.id("textures/gui/btn_wood_accent.png");
    public static final Identifier TEX_ACCENT_HOVER = WinterModule.id("textures/gui/btn_wood_accent_hover.png");
    public static final Identifier TEX_TAB_NORMAL = WinterModule.id("textures/gui/tab_normal.png");
    public static final Identifier TEX_TAB_HOVER = WinterModule.id("textures/gui/tab_hover.png");
    public static final Identifier TEX_TAB_SELECTED = WinterModule.id("textures/gui/tab_selected.png");
    private static final int BTN_TEX_W = 160;
    private static final int BTN_TEX_H = 24;
    private static final int TAB_TEX_W = 64;
    private static final int TAB_TEX_H = 22;
    private static final int SLICE_BORDER = 4;
    private final Font font;
    private final FestiveButton.Style style;
    private Identifier icon;
    private boolean selected;
    private SoundEvent customClickSound;
    private float customClickVolume = 0.45F;
    private float customClickPitch = 1.15F;

    public FestiveButton(
        int x, int y, int width, int height, Component message, Font font, FestiveButton.Style style, Identifier icon, boolean selected, OnPress onPress
    ) {
        super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
        this.font = font;
        this.style = style;
        this.icon = icon;
        this.selected = selected;
    }

    public FestiveButton withClickSound(SoundEvent sound, float volume, float pitch) {
        this.customClickSound = sound;
        this.customClickVolume = volume;
        this.customClickPitch = pitch;
        return this;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setIcon(Identifier icon) {
        this.icon = icon;
    }

    public void playDownSound(SoundManager soundManager) {
        SoundEvent sound = this.customClickSound != null ? this.customClickSound : WinterSounds.WINTER_FROST_CHIME;
        if (sound != null) {
            float jitter = (this.getX() * 31 + this.getY() * 17 & 7) * 0.015F;
            float basePitch = this.customClickSound != null
                ? this.customClickPitch
                : (this.style == FestiveButton.Style.TAB ? 1.24F : (this.style == FestiveButton.Style.ACCENT ? 1.05F : 1.12F));
            float volume = this.customClickSound != null ? this.customClickVolume : 0.35F;
            AbstractWinterDialogScreen.playUiSound(sound, volume, basePitch + jitter);
        } else {
            super.playDownSound(soundManager);
        }
    }

    protected void extractContents(GuiGraphicsExtractor gui) {
        int bx = this.getX();
        int by = this.getY();
        int bw = this.getWidth();
        int bh = this.getHeight();
        boolean hovered = this.isHovered() || this.isFocused();
        Identifier texture;
        int texW;
        int texH;
        switch (this.style) {
            case ACCENT:
                texture = hovered ? TEX_ACCENT_HOVER : TEX_ACCENT_NORMAL;
                texW = 160;
                texH = 24;
                break;
            case TAB:
                texture = this.selected ? TEX_TAB_SELECTED : (hovered ? TEX_TAB_HOVER : TEX_TAB_NORMAL);
                texW = 64;
                texH = 22;
                break;
            default:
                texture = this.selected ? TEX_WOOD_SELECTED : (hovered ? TEX_WOOD_HOVER : TEX_WOOD_NORMAL);
                texW = 160;
                texH = 24;
        }

        AbstractWinterDialogScreen.blitNineSlice(gui, texture, bx, by, bw, bh, 4, texW, texH);
        if (this.active && hovered) {
            gui.fill(bx + 2, by + 2, bx + bw - 2, by + 3, 1157625036);
            gui.fill(bx + 2, by + 2, bx + 3, by + bh - 2, 654305448);
            gui.fill(bx + bw - 3, by + 2, bx + bw - 2, by + bh - 2, 654305448);
        }

        if (this.selected) {
            gui.fill(bx + 3, by + bh - 2, bx + bw - 3, by + bh - 1, -1521286);
            gui.fill(bx + 3, by + 2, bx + bw - 3, by + 3, 872411320);
        }

        int textColor;
        if (!this.active) {
            textColor = -7631989;
        } else if (this.selected) {
            textColor = -2863;
        } else if (hovered) {
            textColor = -6754;
        } else {
            textColor = -1251624;
        }

        Component label = this.getMessage();
        int textY = by + (bh - 8) / 2;
        int textW = this.font.width(label);
        if (this.icon != null) {
            int iconSize = bh >= 22 ? 12 : 10;
            int padLeft = this.style == FestiveButton.Style.TAB ? 4 : 6;
            int gap = this.style == FestiveButton.Style.TAB ? 3 : 5;
            if (padLeft + iconSize + gap + textW + 3 <= bw) {
                int iconX = bx + padLeft;
                int iconY = by + (bh - iconSize) / 2;
                gui.blit(GuiPipeline.TEXTURED, this.icon, iconX, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
                gui.text(this.font, label, iconX + iconSize + gap, textY, textColor);
                return;
            }
        }

        gui.centeredText(this.font, label, bx + bw / 2, textY, textColor);
    }

    public static enum Style {
        WOOD,
        ACCENT,
        TAB;
    }
}
