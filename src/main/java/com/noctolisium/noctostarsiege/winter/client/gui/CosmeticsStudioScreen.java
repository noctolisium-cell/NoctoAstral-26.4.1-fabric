package com.noctolisium.noctostarsiege.winter.client.gui;

import com.noctolisium.noctostarsiege.winter.client.WinterModuleClient;
import com.noctolisium.noctostarsiege.winter.client.config.WinterClientConfig;
import com.noctolisium.noctostarsiege.winter.client.config.WinterYaclScreen;
import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;

public class CosmeticsStudioScreen extends Screen {
    private static final int STUDIO_TEX_W = 400;
    private static final int STUDIO_TEX_H = 256;
    private static final int STUDIO_SLICE_BORDER = 16;
    private static final int PAD_X = 18;
    private static final int SECTION_GAP = 8;
    private static final long OPEN_ANIM_MS = 160L;
    public static CosmeticsStudioScreen activeInstance = null;
    private CosmeticsStudioScreen.Tab currentTab = CosmeticsStudioScreen.Tab.AURAS;
    private EditBox wishInput;
    private String draftWish = "Счастливого Нового Года!";
    private boolean openSoundPlayed = false;
    private long openedAtMs = 0L;

    public CosmeticsStudioScreen() {
        super(Component.literal("Зимняя Мастерская ElayaPlus"));
    }

    public void refreshFromState() {
        this.init();
    }

    private int panelW() {
        return Math.min(420, this.width - 12);
    }

    private int panelH() {
        return Math.min(264, this.height - 12);
    }

    private int panelLeft() {
        return (this.width - this.panelW()) / 2;
    }

    private int panelTop() {
        return (this.height - this.panelH()) / 2;
    }

    private int innerWidth(int pw) {
        return pw - 36;
    }

    private int leftSectionWidth(int pw) {
        return (int)((this.innerWidth(pw) - 8) * 0.67F);
    }

    private int rightSectionWidth(int pw) {
        return this.innerWidth(pw) - 8 - this.leftSectionWidth(pw);
    }

    private static boolean hasGmPermission() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.player != null && mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    private float openProgress() {
        if (this.openedAtMs <= 0L) {
            return 1.0F;
        } else {
            long elapsed = System.currentTimeMillis() - this.openedAtMs;
            float t = Math.min(1.0F, Math.max(0.0F, (float)elapsed / 160.0F));
            float inv = 1.0F - t;
            return 1.0F - inv * inv * inv;
        }
    }

    protected void init() {
        activeInstance = this;
        if (this.wishInput != null) {
            this.draftWish = this.wishInput.getValue();
            this.wishInput = null;
        }

        if (!this.openSoundPlayed) {
            this.openSoundPlayed = true;
            this.openedAtMs = System.currentTimeMillis();
            AbstractWinterDialogScreen.playUiSound(WinterSounds.COSMETIC_GUI_OPEN, 0.7F, 1.0F);
        }

        this.clearWidgets();
        int pw = this.panelW();
        int ph = this.panelH();
        int px = this.panelLeft();
        int py = this.panelTop();
        int innerW = this.innerWidth(pw);
        int tabY = py + 44;
        int tabGap = 3;
        int tabW = (innerW - tabGap * 5) / 6;
        int tx = px + 18;
        this.addTabBtn(tx, tabY, tabW, "Ауры", WinterGuiIcons.AURA, CosmeticsStudioScreen.Tab.AURAS);
        tx += tabW + tabGap;
        this.addTabBtn(tx, tabY, tabW, "Гологр.", WinterGuiIcons.HOLOGRAM, CosmeticsStudioScreen.Tab.HOLOGRAMS);
        tx += tabW + tabGap;
        this.addTabBtn(tx, tabY, tabW, "Зима", WinterGuiIcons.WINTER, CosmeticsStudioScreen.Tab.WINTER_FX);
        tx += tabW + tabGap;
        this.addTabBtn(tx, tabY, tabW, "Осколки", WinterGuiIcons.SHARDS, CosmeticsStudioScreen.Tab.SHARDS);
        tx += tabW + tabGap;
        this.addTabBtn(tx, tabY, tabW, "Желание", WinterGuiIcons.WISH, CosmeticsStudioScreen.Tab.WISH);
        tx += tabW + tabGap;
        int lastTabW = px + 18 + innerW - tx;
        this.addTabBtn(tx, tabY, lastTabW, "ГМ", WinterGuiIcons.GM, CosmeticsStudioScreen.Tab.GM);
        int bodyY = py + 72;
        int leftBoxX = px + 18;
        int leftBoxW = this.leftSectionWidth(pw);
        int contentPad = 7;
        int contentX = leftBoxX + contentPad;
        int contentY = bodyY + contentPad;
        int contentW = leftBoxW - contentPad * 2;
        int colGap = 6;
        int halfW = (contentW - colGap) / 2;
        int col2X = contentX + halfW + colGap;
        String aura = WinterModuleClient.clientAura != null ? WinterModuleClient.clientAura : "none";
        String trail = WinterModuleClient.clientTrail != null ? WinterModuleClient.clientTrail : "none";
        if (this.currentTab == CosmeticsStudioScreen.Tab.AURAS) {
            this.addActionBtn(
                contentX,
                contentY,
                halfW,
                22,
                "Звёздный Свет",
                WinterGuiIcons.AURA,
                "set_aura",
                "starlight",
                "starlight".equals(aura),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                col2X, contentY, halfW, 22, "Зимнее Эхо", WinterGuiIcons.WINTER, "set_aura", "winter", "winter".equals(aura), FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX, contentY + 26, halfW, 22, "Пламя Арило", WinterGuiIcons.FLAME, "set_aura", "flame", "flame".equals(aura), FestiveButton.Style.WOOD
            );
            this.addActionBtn(col2X, contentY + 26, halfW, 22, "Прилив", WinterGuiIcons.TIDE, "set_aura", "tide", "tide".equals(aura), FestiveButton.Style.WOOD);
            this.addActionBtn(
                contentX, contentY + 52, halfW, 22, "Гроза", WinterGuiIcons.STORM, "set_aura", "storm", "storm".equals(aura), FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                col2X,
                contentY + 52,
                halfW,
                22,
                "Созвездие",
                WinterGuiIcons.SHARDS,
                "set_aura",
                "constellation",
                "constellation".equals(aura),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 80,
                halfW,
                20,
                "След: Снег",
                WinterGuiIcons.WINTER,
                "set_trail",
                "snow_stars",
                "snow_stars".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                col2X,
                contentY + 80,
                halfW,
                20,
                "След: Иней",
                WinterGuiIcons.HOLOGRAM,
                "set_trail",
                "frost_ice",
                "frost_ice".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 104,
                halfW,
                20,
                "След: Пламя",
                WinterGuiIcons.FLAME,
                "set_trail",
                "flame_sparks",
                "flame_sparks".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(col2X, contentY + 104, halfW, 20, "Снять ауру", WinterGuiIcons.CLOSE, "set_aura", "none", false, FestiveButton.Style.ACCENT);
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.WINTER_FX) {
            boolean breath = WinterModuleClient.clientFrostBreath;
            boolean vignette = WinterModuleClient.clientFrostVignette;
            this.addActionBtn(
                contentX,
                contentY + 4,
                contentW,
                24,
                "Морозное дыхание: " + (breath ? "ВКЛ" : "ВЫКЛ"),
                WinterGuiIcons.WINTER,
                "toggle_breath",
                "",
                breath,
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 34,
                contentW,
                24,
                "Морозный иней по краям: " + (vignette ? "ВКЛ" : "ВЫКЛ"),
                WinterGuiIcons.HOLOGRAM,
                "toggle_vignette",
                "",
                vignette,
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 66,
                halfW,
                22,
                "След: Прилив",
                WinterGuiIcons.TIDE,
                "set_trail",
                "tide_drops",
                "tide_drops".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                col2X,
                contentY + 66,
                halfW,
                22,
                "След: Руны",
                WinterGuiIcons.WISH,
                "set_trail",
                "amber_runes",
                "amber_runes".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 94,
                halfW,
                22,
                "След: Салют",
                WinterGuiIcons.AURA,
                "set_trail",
                "holiday_sparks",
                "holiday_sparks".equals(trail),
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(col2X, contentY + 94, halfW, 22, "Убрать след", WinterGuiIcons.CLOSE, "set_trail", "none", false, FestiveButton.Style.ACCENT);
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.WISH) {
            this.wishInput = new EditBox(this.font, contentX, contentY + 28, contentW, 22, Component.literal("Твоё желание..."));
            this.wishInput.setMaxLength(120);
            this.wishInput.setValue(this.draftWish);
            this.addRenderableWidget(this.wishInput);
            this.addRenderableWidget(
                new FestiveButton(
                        contentX,
                        contentY + 60,
                        contentW,
                        26,
                        Component.literal("Загадать желание под звёздами!"),
                        this.font,
                        FestiveButton.Style.ACCENT,
                        WinterGuiIcons.WISH,
                        false,
                        btn -> {
                            String text = this.wishInput != null ? this.wishInput.getValue().trim() : "";
                            if (!text.isEmpty()) {
                                ClientPlayNetworking.send(new WinterNetworking.CosmeticActionPayload("wish", text));
                                this.onClose();
                            }
                        }
                    )
                    .withClickSound(WinterSounds.WINTER_WISH_CAST, 0.7F, 1.05F)
            );
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.GM && hasGmPermission()) {
            this.addActionBtn(
                contentX,
                contentY + 4,
                contentW,
                24,
                "Снег во всех биомах: " + (WinterSeasonState.snowEverywhere ? "ВКЛ" : "ВЫКЛ"),
                WinterGuiIcons.WINTER,
                "gm_snow",
                "",
                WinterSeasonState.snowEverywhere,
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 34,
                contentW,
                24,
                "Северное Сияние: " + (WinterSeasonState.auroraEnabled ? "ВКЛ" : "ВЫКЛ"),
                WinterGuiIcons.HOLOGRAM,
                "gm_aurora",
                "",
                WinterSeasonState.auroraEnabled,
                FestiveButton.Style.WOOD
            );
            this.addActionBtn(
                contentX,
                contentY + 64,
                contentW,
                24,
                "Весенняя Оттепель: " + (WinterSeasonState.thawActive ? "ВКЛ" : "ВЫКЛ"),
                WinterGuiIcons.TIDE,
                "gm_thaw",
                "",
                WinterSeasonState.thawActive,
                FestiveButton.Style.WOOD
            );
            String starfallLabel = WinterSeasonState.starfallActive ? "Остановить Звёздный Дождь" : "Запустить 45-сек Звёздный Дождь";
            this.addActionBtn(contentX, contentY + 94, contentW, 24, starfallLabel, WinterGuiIcons.AURA, "gm_starfall", "", false, FestiveButton.Style.ACCENT);
        }

        int footerY = py + ph - 32;
        this.addRenderableWidget(
            new FestiveButton(
                px + 18,
                footerY,
                142,
                22,
                Component.literal("Настройки (YACL)"),
                this.font,
                FestiveButton.Style.WOOD,
                WinterGuiIcons.SETTINGS,
                false,
                btn -> Minecraft.getInstance().setScreenAndShow(WinterYaclScreen.create(this))
            )
        );
        this.addRenderableWidget(
            new FestiveButton(
                px + pw - 18 - 96,
                footerY,
                96,
                22,
                Component.literal("Закрыть"),
                this.font,
                FestiveButton.Style.ACCENT,
                WinterGuiIcons.CLOSE,
                false,
                btn -> this.onClose()
            )
        );
    }

    public void removed() {
        if (activeInstance == this) {
            activeInstance = null;
        }

        super.removed();
    }

    private void addTabBtn(int x, int y, int w, String label, Identifier icon, CosmeticsStudioScreen.Tab tab) {
        this.addRenderableWidget(
            new FestiveButton(
                x, y, w, 22, Component.literal(label), this.font, FestiveButton.Style.TAB, icon, this.currentTab == tab, btn -> this.switchTab(tab)
            )
        );
    }

    private void addActionBtn(
        int x, int y, int w, int h, String label, Identifier icon, String action, String value, boolean selected, FestiveButton.Style style
    ) {
        SoundEvent sound = null;
        float volume = 0.45F;
        float pitch = 1.12F;
        if (!"set_aura".equals(action) && !"set_trail".equals(action)) {
            if ("gm_starfall".equals(action)) {
                sound = WinterSounds.STARFALL_PRELUDE;
                volume = 0.6F;
                pitch = 1.0F;
            }
        } else if ("none".equals(value)) {
            sound = WinterSounds.COSMETIC_AURA_CLEAR;
            volume = 0.65F;
            pitch = 1.0F;
        } else {
            sound = WinterSounds.COSMETIC_AURA_EQUIP;
            volume = 0.65F;
            pitch = 1.08F;
        }

        FestiveButton button = new FestiveButton(x, y, w, h, Component.literal(label), this.font, style, icon, selected, btn -> {
            switch (action) {
                case "set_aura":
                    WinterModuleClient.clientAura = value;
                    break;
                case "set_trail":
                    WinterModuleClient.clientTrail = value;
                    break;
                case "toggle_breath":
                    WinterModuleClient.clientFrostBreath = !WinterModuleClient.clientFrostBreath;
                    WinterClientConfig.frostBreath = WinterModuleClient.clientFrostBreath;
                    WinterClientConfig.save();
                    break;
                case "toggle_vignette":
                    WinterModuleClient.clientFrostVignette = !WinterModuleClient.clientFrostVignette;
                    WinterClientConfig.frostVignette = WinterModuleClient.clientFrostVignette;
                    WinterClientConfig.save();
            }

            ClientPlayNetworking.send(new WinterNetworking.CosmeticActionPayload(action, value));
            this.init();
        });
        if (sound != null) {
            button.withClickSound(sound, volume, pitch);
        }

        this.addRenderableWidget(button);
    }

    private void switchTab(CosmeticsStudioScreen.Tab tab) {
        this.currentTab = tab;
        this.init();
    }

    private static Identifier auraIcon(String aura) {
        return switch (aura) {
            case "winter" -> WinterGuiIcons.WINTER;
            case "flame" -> WinterGuiIcons.FLAME;
            case "tide" -> WinterGuiIcons.TIDE;
            case "storm" -> WinterGuiIcons.STORM;
            case "constellation" -> WinterGuiIcons.SHARDS;
            default -> WinterGuiIcons.AURA;
        };
    }

    private static String prettyAura(String aura) {
        return switch (aura) {
            case "starlight" -> "Звёздный Свет";
            case "winter" -> "Зимнее Эхо";
            case "flame" -> "Пламя Арило";
            case "tide" -> "Прилив";
            case "storm" -> "Гроза";
            case "constellation" -> "Созвездие";
            default -> "Нет";
        };
    }

    private static String prettyTrail(String trail) {
        return switch (trail) {
            case "snow_stars" -> "Снежинки";
            case "frost_ice" -> "Иней";
            case "flame_sparks" -> "Пламя";
            case "tide_drops" -> "Прилив";
            case "amber_runes" -> "Руны";
            case "holiday_sparks" -> "Салют";
            default -> "Нет";
        };
    }

    public void extractRenderState(GuiGraphicsExtractor gui) {
        float progress = this.openProgress();
        int backdropAlpha = (int)(152.0F * progress);
        gui.fill(0, 0, this.width, this.height, backdropAlpha << 24 | 659738);
        int pw = this.panelW();
        int ph = this.panelH();
        int px = this.panelLeft();
        int slideY = (int)((1.0F - progress) * 6.0F);
        int py = this.panelTop() + slideY;
        AbstractWinterDialogScreen.blitNineSlice(gui, WinterGuiIcons.STUDIO_PANEL, px, py, pw, ph, 16, 400, 256);
        int centerX = px + pw / 2;
        int titleY = py + 20;
        int titleW = this.font.width(this.title);
        int halfTitleW = titleW / 2;
        gui.fill(centerX - halfTitleW - 26, titleY - 4, centerX + halfTitleW + 26, titleY + 12, -1474945239);
        gui.centeredText(this.font, this.title, centerX, titleY, -2876);
        gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.WINTER, centerX - halfTitleW - 20, titleY - 3, 0.0F, 0.0F, 14, 14, 14, 14);
        gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.WINTER, centerX + halfTitleW + 6, titleY - 3, 0.0F, 0.0F, 14, 14, 14, 14);
        int bodyY = py + 72;
        int bodyH = ph - 112;
        int leftBoxX = px + 18;
        int leftBoxW = this.leftSectionWidth(pw);
        int contentX = leftBoxX + 7;
        int contentY = bodyY + 7;
        AbstractWinterDialogScreen.renderSectionBox(gui, leftBoxX, bodyY, leftBoxW, bodyH);
        if (this.currentTab == CosmeticsStudioScreen.Tab.HOLOGRAMS) {
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.HOLOGRAM, contentX + 2, contentY + 4, 0.0F, 0.0F, 22, 22, 22, 22);
            gui.text(this.font, "Звёздный Проектор Голограмм", contentX + 30, contentY + 5, -5474);
            gui.text(this.font, "Латунная астролябия для твоей базы", contentX + 30, contentY + 17, -4660486);
            gui.text(this.font, "1. Поставь блок проектора в мире.", contentX + 4, contentY + 40, -331036);
            gui.text(this.font, "2. Нажми ПКМ для настройки текста,", contentX + 4, contentY + 54, -331036);
            gui.text(this.font, "   цвета кристалла и импульса.", contentX + 4, contentY + 66, -331036);
            gui.text(this.font, "Также попробуй ПКМ по Снеговику", contentX + 4, contentY + 90, -2822913);
            gui.text(this.font, "и Подарочной Коробке!", contentX + 4, contentY + 102, -2822913);
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.SHARDS) {
            gui.text(this.font, "Осколки Года (ПКМ в руке):", contentX + 4, contentY + 3, -5474);
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.FLAME, contentX + 4, contentY + 20, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.text(this.font, "Пламя — тёплое сияние Арило", contentX + 24, contentY + 23, -12128);
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.TIDE, contentX + 4, contentY + 39, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.text(this.font, "Прилив — дыхание зимних вод", contentX + 24, contentY + 42, -5313537);
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.STORM, contentX + 4, contentY + 58, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.text(this.font, "Гроза — искры северных молний", contentX + 24, contentY + 61, -3936);
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.WINTER, contentX + 4, contentY + 77, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.text(this.font, "Эхо — шёпот древнего льда", contentX + 24, contentY + 80, -3608577);
            gui.blit(GuiPipeline.TEXTURED, WinterGuiIcons.SHARDS, contentX + 4, contentY + 99, 0.0F, 0.0F, 14, 14, 14, 14);
            gui.text(this.font, "Собери все 4 в Звёздное Сердце!", contentX + 24, contentY + 102, -1781505);
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.WISH) {
            gui.text(this.font, "Книга Желаний Новогодней Площади:", contentX + 4, contentY + 6, -5474);
            gui.text(this.font, "Твоё пожелание зажжётся звездой в небе.", contentX + 4, contentY + 98, -3611912);
        } else if (this.currentTab == CosmeticsStudioScreen.Tab.GM && !hasGmPermission()) {
            gui.text(this.font, "Доступно только Гейммастерам", contentX + 6, contentY + 28, -16716);
            gui.text(this.font, "для управления погодой и ивентами.", contentX + 6, contentY + 42, -1648440);
        }

        int sideX = leftBoxX + leftBoxW + 8;
        int sideW = this.rightSectionWidth(pw);
        int sideCenterX = sideX + sideW / 2;
        AbstractWinterDialogScreen.renderSectionBox(gui, sideX, bodyY, sideW, bodyH);
        gui.centeredText(this.font, "Твой образ", sideCenterX, bodyY + 7, -6514);
        String aura = WinterModuleClient.clientAura != null ? WinterModuleClient.clientAura : "none";
        String trail = WinterModuleClient.clientTrail != null ? WinterModuleClient.clientTrail : "none";
        gui.blit(GuiPipeline.TEXTURED, auraIcon(aura), sideCenterX - 13, bodyY + 21, 0.0F, 0.0F, 26, 26, 26, 26);
        gui.text(this.font, "Аура:", sideX + 8, bodyY + 53, -5190682);
        gui.text(this.font, prettyAura(aura), sideX + 8, bodyY + 64, -2344);
        gui.text(this.font, "След:", sideX + 8, bodyY + 80, -5190682);
        gui.text(this.font, prettyTrail(trail), sideX + 8, bodyY + 91, -3608577);
        Identifier breathIcon = WinterModuleClient.clientFrostBreath ? WinterGuiIcons.CHECK : WinterGuiIcons.CLOSE;
        gui.blit(GuiPipeline.TEXTURED, breathIcon, sideX + 8, bodyY + 109, 0.0F, 0.0F, 10, 10, 10, 10);
        gui.text(this.font, "Дыхание", sideX + 22, bodyY + 110, -1772306);
        Identifier vignetteIcon = WinterModuleClient.clientFrostVignette ? WinterGuiIcons.CHECK : WinterGuiIcons.CLOSE;
        gui.blit(GuiPipeline.TEXTURED, vignetteIcon, sideX + 8, bodyY + 123, 0.0F, 0.0F, 10, 10, 10, 10);
        gui.text(this.font, "Иней", sideX + 22, bodyY + 124, -1772306);
        super.extractRenderState(gui);
    }

    public boolean isPauseScreen() {
        return false;
    }

    public static enum Tab {
        AURAS,
        HOLOGRAMS,
        WINTER_FX,
        SHARDS,
        WISH,
        GM;
    }
}
