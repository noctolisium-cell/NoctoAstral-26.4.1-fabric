package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class GiftBoxScreen extends AbstractWinterDialogScreen {
    private static final String[] WRAPS = new String[]{"Алый и золото", "Хвойная ель", "Сапфировый иней", "Золотой праздник"};
    private static final int[] WRAP_COLORS = new int[]{-3790794, -14123450, -13204778, -1921476};
    private final BlockPos pos;
    private int wrapColor;
    private String draftNote;
    private final String senderName;
    private final String giftItemSummary;
    private EditBox noteInput;
    private boolean openSoundPlayed = false;
    private final FestiveButton[] wrapButtons = new FestiveButton[WRAPS.length];

    public GiftBoxScreen(BlockPos pos, int wrapColor, String wishNote, String meta) {
        super(Component.literal("Новогодний Подарок"), 364, 256);
        this.pos = pos;
        this.wrapColor = Math.floorMod(wrapColor, WRAPS.length);
        this.draftNote = wishNote != null ? wishNote : "";
        String safeMeta = meta != null ? meta : "";
        String[] parts = safeMeta.split("\\|\\|", 2);
        this.senderName = parts.length > 0 ? parts[0] : "";
        this.giftItemSummary = parts.length > 1 ? parts[1] : "";
    }

    protected void init() {
        if (this.noteInput != null) {
            this.draftNote = this.noteInput.getValue();
        }

        if (!this.openSoundPlayed) {
            this.openSoundPlayed = true;
            playUiSound(WinterSounds.COSMETIC_GUI_OPEN, 0.65F, 1.08F);
        }

        this.clearWidgets();
        int pw = this.panelWidth();
        int ph = this.panelHeight();
        int px = this.panelLeft();
        int py = this.panelTop();
        int innerX = px + 26;
        int innerW = pw - 52;
        this.noteInput = new EditBox(this.font, innerX, py + 61, innerW, 20, Component.literal("Подпись и пожелание"));
        this.noteInput.setMaxLength(100);
        this.noteInput.setValue(this.draftNote);
        this.addRenderableWidget(this.noteInput);
        int wrapGapX = 6;
        int wrapGapY = 4;
        int wrapBtnW = (innerW - wrapGapX) / 2;
        int wrapStartY = py + 115;

        for (int i = 0; i < WRAPS.length; i++) {
            int index = i;
            int col = i % 2;
            int row = i / 2;
            int bx = innerX + col * (wrapBtnW + wrapGapX);
            int by = wrapStartY + row * (20 + wrapGapY);
            FestiveButton btn = new FestiveButton(
                bx, by, wrapBtnW, 20, Component.literal(WRAPS[i]), this.font, FestiveButton.Style.WOOD, WinterGuiIcons.GIFT, i == this.wrapColor, b -> {
                    this.wrapColor = index;
                    this.refreshSelection();
                    this.sendUpdate(0, false);
                }
            );
            this.wrapButtons[i] = btn;
            this.addRenderableWidget(btn);
        }

        String packLabel = this.giftItemSummary.isEmpty() ? "Положить предмет из руки" : "Внутри: " + this.giftItemSummary;
        this.addRenderableWidget(
            new FestiveButton(
                    innerX,
                    py + 168,
                    innerW,
                    22,
                    Component.literal(packLabel),
                    this.font,
                    FestiveButton.Style.WOOD,
                    WinterGuiIcons.GIFT,
                    !this.giftItemSummary.isEmpty(),
                    b -> {
                        this.sendUpdate(1, false);
                        this.onClose();
                    }
                )
                .withClickSound(WinterSounds.COSMETIC_AURA_EQUIP, 0.7F, 1.15F)
        );
        int footerY = py + ph - 36;
        int btnGap = 6;
        int saveW = 100;
        int openW = 104;
        int closeW = innerW - saveW - openW - btnGap * 2;
        this.addRenderableWidget(
            new FestiveButton(
                    innerX, footerY, saveW, 22, Component.literal("Сохранить"), this.font, FestiveButton.Style.WOOD, WinterGuiIcons.CHECK, false, b -> {
                        this.sendUpdate(0, false);
                        this.onClose();
                    }
                )
                .withClickSound(WinterSounds.COSMETIC_AURA_EQUIP, 0.6F, 1.1F)
        );
        this.addRenderableWidget(
            new FestiveButton(
                    innerX + saveW + btnGap,
                    footerY,
                    openW,
                    22,
                    Component.literal("Открыть!"),
                    this.font,
                    FestiveButton.Style.ACCENT,
                    WinterGuiIcons.AURA,
                    false,
                    b -> {
                        this.sendUpdate(0, true);
                        this.onClose();
                    }
                )
                .withClickSound(WinterSounds.WINTER_WISH_CAST, 0.75F, 1.05F)
        );
        this.addRenderableWidget(
            new FestiveButton(
                innerX + saveW + openW + btnGap * 2,
                footerY,
                closeW,
                22,
                Component.literal("Закрыть"),
                this.font,
                FestiveButton.Style.WOOD,
                WinterGuiIcons.CLOSE,
                false,
                b -> this.onClose()
            )
        );
    }

    private void refreshSelection() {
        for (int i = 0; i < this.wrapButtons.length; i++) {
            if (this.wrapButtons[i] != null) {
                this.wrapButtons[i].setSelected(i == this.wrapColor);
            }
        }
    }

    private void sendUpdate(int packFlag, boolean triggerOpen) {
        String note = this.noteInput != null ? this.noteInput.getValue() : this.draftNote;
        ClientPlayNetworking.send(new WinterNetworking.UpdateBlockGuiPayload("gift_box", this.pos, this.wrapColor, packFlag, note, triggerOpen));
    }

    public void extractRenderState(GuiGraphicsExtractor gui) {
        this.renderDialogFrame(gui, -1744171756, WinterGuiIcons.GIFT, 20, 17, -2876, true);
        int pw = this.panelWidth();
        int px = this.panelLeft();
        int py = this.panelTop();
        int innerX = px + 26;
        int innerW = pw - 52;
        renderSectionBox(gui, innerX - 6, py + 42, innerW + 12, 46);
        if (!this.senderName.isEmpty()) {
            gui.text(this.font, "Отправитель: " + this.senderName, innerX, py + 48, -6498);
        } else {
            gui.text(this.font, "Пожелание внутри подарка:", innerX, py + 48, -6498);
        }

        renderSectionBox(gui, innerX - 6, py + 94, innerW + 12, 68);
        gui.text(this.font, "Упаковка: " + WRAPS[this.wrapColor], innerX, py + 100, -2692353);
        renderColorSwatch(gui, innerX + innerW - 18, py + 96, WRAP_COLORS[this.wrapColor]);
        gui.centeredText(this.font, "Совет: Shift+ПКМ с предметом в руке тоже пакует!", px + pw / 2, py + 198, -2833228);
        super.extractRenderState(gui);
    }
}
