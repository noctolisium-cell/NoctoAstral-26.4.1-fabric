package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class SnowmanCustomizeScreen extends AbstractWinterDialogScreen {
    private static final String[] SCARVES = new String[]{"Алый", "Ледяной", "Золотой", "Хвойный", "Лаванда"};
    private static final String[] SCARF_FULL_NAMES = new String[]{"Алый вязаный", "Ледяной голубой", "Золотой шёлк", "Хвойный изумруд", "Звёздная лаванда"};
    private static final int[] SCARF_COLORS = new int[]{-3002822, -11094034, -1525950, -13328556, -5867304};
    private static final String[] HATS = new String[]{"Бархатный цилиндр", "Новогодний колпак", "Звёздная шапка", "Без шляпы"};
    private final BlockPos pos;
    private int scarfStyle;
    private int hatStyle;
    private final FestiveButton[] scarfButtons = new FestiveButton[SCARVES.length];
    private final FestiveButton[] hatButtons = new FestiveButton[HATS.length];

    public SnowmanCustomizeScreen(BlockPos pos, int scarfStyle, int hatStyle) {
        super(Component.literal("Мастерская Снеговичка"), 356, 236);
        this.pos = pos;
        this.scarfStyle = Math.floorMod(scarfStyle, SCARVES.length);
        this.hatStyle = Math.floorMod(hatStyle, HATS.length);
    }

    protected void init() {
        this.clearWidgets();
        int pw = this.panelWidth();
        int px = this.panelLeft();
        int py = this.panelTop();
        int innerX = px + 20;
        int innerW = pw - 40;
        int scarfBtnGap = 4;
        int scarfBtnW = (innerW - scarfBtnGap * (SCARVES.length - 1)) / SCARVES.length;
        int scarfRowY = py + 62;

        for (int i = 0; i < SCARVES.length; i++) {
            int index = i;
            int bx = innerX + i * (scarfBtnW + scarfBtnGap);
            FestiveButton btn = new FestiveButton(
                bx, scarfRowY, scarfBtnW, 22, Component.literal(SCARVES[i]), this.font, FestiveButton.Style.WOOD, null, i == this.scarfStyle, b -> {
                    this.scarfStyle = index;
                    this.updateSelectionStates();
                    this.sendUpdate(false);
                }
            );
            this.scarfButtons[i] = btn;
            this.addRenderableWidget(btn);
        }

        int hatGapX = 6;
        int hatGapY = 5;
        int hatBtnW = (innerW - hatGapX) / 2;
        int hatStartY = py + 122;

        for (int i = 0; i < HATS.length; i++) {
            int index = i;
            int col = i % 2;
            int row = i / 2;
            int bx = innerX + col * (hatBtnW + hatGapX);
            int by = hatStartY + row * (22 + hatGapY);
            FestiveButton btn = new FestiveButton(
                bx, by, hatBtnW, 22, Component.literal(HATS[i]), this.font, FestiveButton.Style.WOOD, WinterGuiIcons.SNOWMAN, i == this.hatStyle, b -> {
                    this.hatStyle = index;
                    this.updateSelectionStates();
                    this.sendUpdate(false);
                }
            );
            this.hatButtons[i] = btn;
            this.addRenderableWidget(btn);
        }

        int actionY = py + this.panelHeight() - 36;
        int actionW = (innerW - 8) / 2;
        this.addRenderableWidget(
            new FestiveButton(
                innerX,
                actionY,
                actionW,
                22,
                Component.literal("Помахать рукой"),
                this.font,
                FestiveButton.Style.WOOD,
                WinterGuiIcons.WINTER,
                false,
                b -> this.sendUpdate(true)
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                innerX + actionW + 8,
                actionY,
                actionW,
                22,
                Component.literal("Готово"),
                this.font,
                FestiveButton.Style.ACCENT,
                WinterGuiIcons.CHECK,
                false,
                b -> {
                    this.sendUpdate(false);
                    this.onClose();
                }
            )
        );
    }

    private void updateSelectionStates() {
        for (int i = 0; i < this.scarfButtons.length; i++) {
            if (this.scarfButtons[i] != null) {
                this.scarfButtons[i].setSelected(i == this.scarfStyle);
            }
        }

        for (int ix = 0; ix < this.hatButtons.length; ix++) {
            if (this.hatButtons[ix] != null) {
                this.hatButtons[ix].setSelected(ix == this.hatStyle);
            }
        }
    }

    private void sendUpdate(boolean waveNow) {
        ClientPlayNetworking.send(new WinterNetworking.UpdateBlockGuiPayload("snowman", this.pos, this.scarfStyle, this.hatStyle, "", waveNow));
    }

    public void extractRenderState(GuiGraphicsExtractor gui) {
        this.renderDialogFrame(gui, -1878257123, WinterGuiIcons.SNOWMAN, 20, 16, -3908, false);
        int pw = this.panelWidth();
        int px = this.panelLeft();
        int py = this.panelTop();
        int innerX = px + 14;
        int innerW = pw - 28;
        renderSectionBox(gui, innerX, py + 44, innerW, 50);
        gui.text(this.font, Component.literal("Шарф: " + SCARF_FULL_NAMES[this.scarfStyle]), innerX + 8, py + 50, -1385536);
        renderColorSwatch(gui, innerX + innerW - 24, py + 46, SCARF_COLORS[this.scarfStyle]);
        renderSectionBox(gui, innerX, py + 102, innerW, 76);
        gui.text(this.font, Component.literal("Головной убор: " + HATS[this.hatStyle]), innerX + 8, py + 108, -1385536);
        super.extractRenderState(gui);
    }
}
