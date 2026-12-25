package com.noctolisium.noctoastral.crate.client;

import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticRarity;
import com.noctolisium.noctoastral.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctoastral.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctoastral.crate.CrateConfig;
import com.noctolisium.noctoastral.crate.CrateNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Тематический экран открытия сундуков-монументов (Модуль 06):
 * - «Новогодний сундук-монумент» (winter_2026): ледяная ночь, северное сияние, снежинки, лазурь и праздничное золото.
 * - «Сундук Фрагментов» (base): обсидианово-аметистовое хранилище реликвий, рунические искры и античное золото.
 */
public class CrateOpeningScreen extends Screen {
    private enum Phase { PREVIEW, SPINNING, RESULT }

    private enum CrateBtnStyle { PRIMARY, TOGGLE, CLOSE }

    private record CrateTheme(
            boolean winter,
            String emblem,
            String subtitle,
            int outerGlow,
            int bgTop,
            int bgBottom,
            int headerBg,
            int borderMain,
            int borderInner,
            int cornerTop,
            int cornerBottom,
            int accentPrimary,
            int accentSecondary,
            int titleColor,
            int subTextColor,
            int leftPanelTop,
            int leftPanelBot,
            int rightPanelTop,
            int rightPanelBot,
            int pityRareColor,
            int pityEpicColor,
            int primaryTop,
            int primaryBot,
            int primaryHoverTop,
            int primaryHoverBot,
            int primaryBorder,
            int primaryHoverBorder,
            int toggleTop,
            int toggleBot,
            int toggleActiveTop,
            int toggleActiveBot,
            int toggleBorder,
            int toggleActiveBorder
    ) {}

    private static final CrateTheme WINTER_THEME = new CrateTheme(
            true,
            "❄",
            "ЛЕДЯНОЕ ХРАНИЛИЩЕ ЗИМЫ 2026",
            0x2C5CE1E6,
            0xF2071326,
            0xF50E2242,
            0xC8102446,
            0xFF5CE1E6,
            0xFF28558A,
            0xFF9BF6FF,
            0xFFFFD76A,
            0xFF6BE7FF,
            0xFFFFD76A,
            0xFFF0FAFF,
            0xFFA6D8FF,
            0xD40A1933,
            0xDC0E2345,
            0xCC09162D,
            0xD60D1E3B,
            0xFF5CE1E6,
            0xFFD4A5FF,
            0xEB155866,
            0xF00D3947,
            0xF21E7580,
            0xF5124B59,
            0xFF5CE1E6,
            0xFFFFE58F,
            0xDC11223E,
            0xE40B172C,
            0xEB1B3B66,
            0xF0112747,
            0xFF396191,
            0xFF7BEBFF
    );

    private static final CrateTheme FRAGMENT_THEME = new CrateTheme(
            false,
            "❖",
            "АСТРАЛЬНОЕ ХРАНИЛИЩЕ ФРАГМЕНТОВ",
            0x2AD4A24C,
            0xF4110C1F,
            0xF61D1433,
            0xCC211638,
            0xFFD4A24C,
            0xFF62478A,
            0xFFFFDF8A,
            0xFFB68AFF,
            0xFFF2C15A,
            0xFFC49BFF,
            0xFFFFF4DC,
            0xFFD4C2E8,
            0xD8161029,
            0xE021173B,
            0xD0130E24,
            0xDA1C1433,
            0xFFF2C15A,
            0xFFC78BFF,
            0xEB6B4B19,
            0xF0452E0E,
            0xF28C6220,
            0xF55C3D12,
            0xFFE3B65B,
            0xFFFFE9A6,
            0xDC1F1736,
            0xE4151026,
            0xEB37255E,
            0xF0251842,
            0xFF5E4785,
            0xFFE5BD6B
    );

    private static CrateOpeningScreen activeInstance = null;

    private final BlockPos pos;
    private final String crateId;
    private final CrateConfig config;
    private final CrateTheme theme;

    private Phase phase = Phase.PREVIEW;
    private boolean fastMode = false;
    private boolean starOrbitMode = false;

    private long spinStartMs = 0L;
    private long resultStartMs = 0L;
    private static final long SPIN_DURATION_MS = 3800L;
    private int lastTickCardIdx = -1;
    private int previewScroll = 0;

    private Identifier wonId = null;
    private CosmeticRarity wonRarity = CosmeticRarity.WINTER_INEY;
    private String bonusSummary = "";
    private List<Identifier> stripIds = List.of();

    private int panelX, panelY, panelW, panelH;

    public CrateOpeningScreen(BlockPos pos, String crateId) {
        super(Component.literal(CrateConfig.get(crateId).displayName()));
        this.pos = pos;
        this.crateId = crateId;
        this.config = CrateConfig.get(crateId);
        this.theme = "base".equalsIgnoreCase(crateId) ? FRAGMENT_THEME : WINTER_THEME;
    }

    public static void handleSpinResult(CrateNetworking.CrateResultAnimationS2C pkt) {
        if (activeInstance == null) return;
        activeInstance.onResultReceived(pkt);
    }

    private void onResultReceived(CrateNetworking.CrateResultAnimationS2C pkt) {
        this.wonId = pkt.wonCosmeticId();
        this.wonRarity = CosmeticRarity.fromString(pkt.wonRarityId());
        this.bonusSummary = pkt.bonusSummary();
        this.stripIds = pkt.stripIds();
        this.lastTickCardIdx = -1;
        if (this.fastMode) {
            this.phase = Phase.RESULT;
            this.resultStartMs = System.currentTimeMillis();
            playWinSound();
        } else {
            this.phase = Phase.SPINNING;
            this.spinStartMs = System.currentTimeMillis();
        }
        this.rebuildWidgets();
    }

    @Override
    public void removed() {
        super.removed();
        if (activeInstance == this) activeInstance = null;
    }

    @Override
    protected void init() {
        activeInstance = this;
        this.panelW = Math.min(504, this.width - 20);
        this.panelH = Math.min(304, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        if (phase == Phase.PREVIEW) {
            int bx = panelX + 16;
            int bw = 152;
            int by = panelY + panelH - 94;

            addRenderableWidget(new CrateButton(
                    bx, by, bw, 24,
                    Component.literal(theme.emblem + " Открыть (1 ключ)"),
                    CrateBtnStyle.PRIMARY, false,
                    b -> ClientPlayNetworking.send(new CrateNetworking.RequestOpenCrateC2S(pos, crateId))
            ));

            addRenderableWidget(new CrateButton(
                    bx, by + 28, bw, 20,
                    Component.literal(fastMode ? "⚡ Быстро: ВКЛ" : "⚡ Быстро: ВЫКЛ"),
                    CrateBtnStyle.TOGGLE, fastMode,
                    b -> {
                        fastMode = !fastMode;
                        rebuildWidgets();
                    }
            ));

            addRenderableWidget(new CrateButton(
                    bx, by + 52, bw, 20,
                    Component.literal(starOrbitMode ? "✦ Стиль: Орбита" : "✦ Стиль: Лента"),
                    CrateBtnStyle.TOGGLE, starOrbitMode,
                    b -> {
                        starOrbitMode = !starOrbitMode;
                        rebuildWidgets();
                    }
            ));

            addRenderableWidget(new CrateButton(
                    panelX + panelW - 78, panelY + 9, 66, 18,
                    Component.literal("Закрыть"),
                    CrateBtnStyle.CLOSE, false,
                    b -> onClose()
            ));
        } else if (phase == Phase.RESULT) {
            int cx = panelX + panelW / 2;
            int by = panelY + panelH - 36;

            addRenderableWidget(new CrateButton(
                    cx - 142, by, 114, 24,
                    Component.literal("✦ Надеть сразу"),
                    CrateBtnStyle.PRIMARY, false,
                    b -> {
                        if (wonId != null) {
                            CosmeticDefinition def = CosmeticRegistry.get(wonId);
                            String slotId = def != null ? def.slot().getId() : "";
                            String varId = def != null ? def.defaultVariantId() : "default";
                            ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(slotId, wonId.toString(), varId));
                        }
                        onClose();
                    }
            ));

            addRenderableWidget(new CrateButton(
                    cx - 20, by, 100, 24,
                    Component.literal("Открыть ещё"),
                    CrateBtnStyle.TOGGLE, true,
                    b -> {
                        phase = Phase.PREVIEW;
                        ClientPlayNetworking.send(new CrateNetworking.RequestOpenCrateC2S(pos, crateId));
                        rebuildWidgets();
                    }
            ));

            addRenderableWidget(new CrateButton(
                    cx + 88, by, 68, 24,
                    Component.literal("Закрыть"),
                    CrateBtnStyle.CLOSE, false,
                    b -> onClose()
            ));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (phase == Phase.PREVIEW) {
            int rx = panelX + 180;
            int ry = panelY + 42;
            int rw = panelW - 194;
            int rh = panelH - 56;
            if (mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rh) {
                previewScroll = Math.max(0, previewScroll - (int) Math.signum(scrollY) * 18);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();

        // Мягкое внешнее свечение и основа панели
        g.fill(panelX - 4, panelY - 4, panelX + panelW + 4, panelY + panelH + 4, theme.outerGlow);
        g.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, theme.borderInner);
        fillVerticalGradient(g, panelX, panelY, panelW, panelH, theme.bgTop, theme.bgBottom, 12);

        // Тематический анимированный фон внутри панели
        g.enableScissor(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1);
        if (theme.winter) {
            drawWinterBackdrop(g, panelX, panelY, panelW, panelH, now);
        } else {
            drawFragmentBackdrop(g, panelX, panelY, panelW, panelH, now);
        }
        g.disableScissor();

        // Шапка окна
        g.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 34, theme.headerBg);
        drawHorizontalAccentLine(g, panelX + 2, panelY + 34, panelW - 4, theme.accentPrimary, theme.accentSecondary);

        // Рамка и угловые орнаменты
        g.outline(panelX, panelY, panelW, panelH, theme.borderMain);
        g.outline(panelX + 2, panelY + 2, panelW - 4, panelH - 4, 0x33FFFFFF);
        drawCornerOrnaments(g, panelX, panelY, panelW, panelH, theme.cornerTop, theme.cornerBottom);

        // Заголовок и подзаголовок
        g.text(this.font, Component.literal(theme.emblem + " " + config.displayName()), panelX + 16, panelY + 8, theme.titleColor, true);
        g.text(this.font, Component.literal(theme.subtitle), panelX + 16, panelY + 21, theme.subTextColor, false);

        if (phase == Phase.PREVIEW) {
            renderPreview(g, now);
        } else if (phase == Phase.SPINNING) {
            renderSpinning(g, now);
        } else if (phase == Phase.RESULT) {
            renderResult(g, now);
        }

        super.extractRenderState(g);
    }

    private void renderPreview(GuiGraphicsExtractor g, long now) {
        Minecraft mc = Minecraft.getInstance();
        int keys = 0, pRare = 0, pEpic = 0;
        PlayerCosmeticComponent comp = null;
        if (mc.player != null) {
            comp = ModComponents.PLAYER_COSMETICS.get(mc.player);
            keys = comp.getKeys(config.keyType());
            pRare = comp.getPityRare(crateId);
            pEpic = comp.getPityEpic(crateId);
        }

        // Левая информационная карточка (ключи, гаранты, кнопки)
        int lx = panelX + 12;
        int ly = panelY + 42;
        int lw = 160;
        int lh = panelH - 54;
        fillVerticalGradient(g, lx, ly, lw, lh, theme.leftPanelTop, theme.leftPanelBot, 8);
        g.outline(lx, ly, lw, lh, theme.borderInner);
        drawCornerOrnaments(g, lx, ly, lw, lh, theme.accentPrimary, theme.accentSecondary);

        // Плашка количества ключей
        int keyBoxX = lx + 6;
        int keyBoxY = ly + 7;
        int keyBoxW = lw - 12;
        g.fill(keyBoxX, keyBoxY, keyBoxX + keyBoxW, keyBoxY + 28, theme.winter ? 0x6616375E : 0x6630204A);
        g.outline(keyBoxX, keyBoxY, keyBoxW, 28, keys > 0 ? theme.accentSecondary : 0xFF6B5A6E);
        String keyLabel = theme.winter ? "Зимние ключи" : "Ключи Фрагментов";
        g.text(this.font, Component.literal(keyLabel), keyBoxX + 6, keyBoxY + 4, theme.subTextColor, false);
        String keyCountStr = keys > 0 ? "✦ " + keys + " шт." : "Нет ключей";
        g.text(this.font, Component.literal(keyCountStr), keyBoxX + 6, keyBoxY + 16, keys > 0 ? 0xFFFFE58F : 0xFFFF8A9B, true);

        // Шкалы гаранта (pity)
        int py = ly + 44;
        String rareLabel = theme.winter ? "Гарант Мерцания" : "Гарант Грани";
        String epicLabel = theme.winter ? "Гарант Бури" : "Гарант Талисмана";

        g.text(this.font, Component.literal(rareLabel), lx + 7, py, theme.pityRareColor, false);
        String rareCnt = pRare + "/" + config.pityRareEvery();
        g.text(this.font, Component.literal(rareCnt), lx + lw - 7 - this.font.width(rareCnt), py, 0xFFFFFFFF, false);
        drawStyledProgressBar(g, lx + 7, py + 11, lw - 14, 7, (float) pRare / config.pityRareEvery(), theme.pityRareColor);

        int py2 = py + 28;
        g.text(this.font, Component.literal(epicLabel), lx + 7, py2, theme.pityEpicColor, false);
        String epicCnt = pEpic + "/" + config.pityEpicEvery();
        g.text(this.font, Component.literal(epicCnt), lx + lw - 7 - this.font.width(epicCnt), py2, 0xFFFFFFFF, false);
        drawStyledProgressBar(g, lx + 7, py2 + 11, lw - 14, 7, (float) pEpic / config.pityEpicEvery(), theme.pityEpicColor);

        // Информационная строка о защите от дублей
        String perk = theme.winter ? "❄ Без повторок · Бонус осколки" : "❖ Без повторок · Чистый дроп";
        g.centeredText(this.font, Component.literal(perk), lx + lw / 2, py2 + 28, theme.subTextColor);

        // Правая часть: сетка возможных наград
        int rx = panelX + 180;
        int ry = panelY + 42;
        int rw = panelW - 192;
        int rh = panelH - 54;
        fillVerticalGradient(g, rx, ry, rw, rh, theme.rightPanelTop, theme.rightPanelBot, 8);
        g.outline(rx, ry, rw, rh, theme.borderInner);

        List<CosmeticDefinition> pool = new ArrayList<>();
        int ownedCount = 0;
        for (CosmeticDefinition d : CosmeticRegistry.getAll()) {
            if (d.slot().isRendered3D() && config.collection().equalsIgnoreCase(d.collection())) {
                pool.add(d);
                if (comp != null && comp.isUnlocked(d.id())) {
                    ownedCount++;
                }
            }
        }

        // Заголовок правой панели + счётчик коллекции
        g.fill(rx + 1, ry + 1, rx + rw - 1, ry + 18, theme.winter ? 0x55132E52 : 0x55291B42);
        g.text(this.font, Component.literal("Содержимое сундука"), rx + 8, ry + 5, theme.titleColor, false);
        String prog = "Собрано: " + ownedCount + " / " + pool.size();
        g.text(this.font, Component.literal(prog), rx + rw - 8 - this.font.width(prog), ry + 5, theme.accentSecondary, false);

        int listTop = ry + 22;
        int listH = rh - 26;
        int cols = 2;
        int gapX = 6;
        int gapY = 5;
        int cardW = (rw - 16 - gapX) / cols;
        int cardH = 22;
        int totalRows = (pool.size() + cols - 1) / cols;
        int contentH = totalRows * (cardH + gapY);
        int maxScroll = Math.max(0, contentH - listH + 4);
        if (previewScroll > maxScroll) previewScroll = maxScroll;

        g.enableScissor(rx + 2, listTop, rx + rw - 2, ry + rh - 2);
        for (int i = 0; i < pool.size(); i++) {
            CosmeticDefinition d = pool.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = rx + 6 + col * (cardW + gapX);
            int cy = listTop + row * (cardH + gapY) - previewScroll;
            if (cy + cardH < listTop || cy > ry + rh) continue;

            boolean owned = comp != null && comp.isUnlocked(d.id());
            int rarityArgb = d.rarity().getColorArgb();
            int rarityRgb = rarityArgb & 0x00FFFFFF;

            int cardTop = owned ? 0x9916332D : (theme.winter ? 0x8810203D : 0x881F1633);
            int cardBot = owned ? 0xAA0E2420 : (theme.winter ? 0x990A152B : 0x99140E24);
            fillVerticalGradient(g, cx, cy, cardW, cardH, cardTop, cardBot, 3);
            // Левая вертикальная полоса редкости
            g.fill(cx + 1, cy + 1, cx + 4, cy + cardH - 1, rarityArgb);
            // Тонкий верхний блик
            g.fill(cx + 4, cy + 1, cx + cardW - 1, cy + 2, 0x26000000 | rarityRgb);
            g.outline(cx, cy, cardW, cardH, owned ? 0xFF54C99E : (0x99000000 | rarityRgb));

            String title = Component.translatable(d.displayNameKey()).getString();
            String clipped = clipText(title, cardW - (owned ? 22 : 12));
            g.text(this.font, Component.literal(clipped), cx + 7, cy + 3, owned ? 0xFFE6FFF6 : 0xFFF2F6FF, false);

            String rarityLabel = Component.translatable(d.rarity().getTranslationKey()).getString();
            g.text(this.font, Component.literal(clipText(rarityLabel, cardW - 22)), cx + 7, cy + 12, rarityArgb, false);

            if (owned) {
                g.text(this.font, Component.literal("✓"), cx + cardW - 11, cy + 6, 0xFF62F5B8, true);
            }
        }
        g.disableScissor();

        // Полоса прокрутки, если карточек больше видимой области
        if (maxScroll > 0) {
            int barX = rx + rw - 5;
            int barH = Math.max(18, (int) ((float) listH * listH / Math.max(1, contentH)));
            int barY = listTop + (int) ((float) previewScroll / maxScroll * (listH - barH));
            g.fill(barX, listTop, barX + 3, listTop + listH, 0x44000000);
            g.fill(barX, barY, barX + 3, barY + barH, theme.accentPrimary);
        }
    }

    private void renderSpinning(GuiGraphicsExtractor g, long now) {
        long elapsed = now - spinStartMs;
        double t = Math.min(1.0, (double) elapsed / SPIN_DURATION_MS);
        double eased = 1.0 - Math.pow(1.0 - t, 4.0); // easeOutQuart

        if (t >= 1.0) {
            phase = Phase.RESULT;
            resultStartMs = now;
            playWinSound();
            rebuildWidgets();
            return;
        }

        int cx = panelX + panelW / 2;
        int cy = panelY + panelH / 2 + 12;

        // Верхняя надпись статуса прокрутки
        String spinTitle = theme.winter ? "❄ Призываем дар ледяных звёзд… ❄" : "❖ Вскрываем астральную печать… ❖";
        g.centeredText(this.font, Component.literal(spinTitle), cx, panelY + 48, theme.accentSecondary);

        if (!starOrbitMode) {
            // Режим A: Горизонтальная лента в стилизованном окне
            int winX = panelX + 22;
            int winW = panelW - 44;
            int winY = cy - 48;
            int winH = 96;

            fillVerticalGradient(g, winX, winY, winW, winH,
                    theme.winter ? 0xCC061021 : 0xCC0D091A,
                    theme.winter ? 0xDD0A1A33 : 0xDD17102B, 6);
            g.outline(winX, winY, winW, winH, theme.borderMain);

            int cardW = 92;
            int cardH = 72;
            int gap = 8;
            double targetOffset = 30.0 * (cardW + gap);
            double curOffset = eased * targetOffset;

            int currentIdx = (int) Math.floor(curOffset / (cardW + gap));
            if (currentIdx != lastTickCardIdx) {
                lastTickCardIdx = currentIdx;
                playTickSound((float) (0.85 + 0.5 * t));
            }

            g.enableScissor(winX + 2, winY + 2, winX + winW - 2, winY + winH - 2);
            for (int i = 0; i < stripIds.size(); i++) {
                int x = (int) (cx - cardW / 2 + i * (cardW + gap) - curOffset);
                if (x + cardW < winX || x > winX + winW) continue;
                CosmeticDefinition def = CosmeticRegistry.get(stripIds.get(i));
                int color = def != null ? def.rarity().getColorArgb() : 0xFFAAAAAA;
                int rgb = color & 0x00FFFFFF;

                fillVerticalGradient(g, x, cy - cardH / 2, cardW, cardH,
                        theme.winter ? 0xE0102342 : 0xE021163B,
                        theme.winter ? 0xEA0B162C : 0xEA140E24, 4);
                g.fill(x + 1, cy - cardH / 2 + 1, x + cardW - 1, cy - cardH / 2 + 4, color);
                g.fill(x + 1, cy + cardH / 2 - 14, x + cardW - 1, cy + cardH / 2 - 1, 0x26000000 | rgb);
                g.outline(x, cy - cardH / 2, cardW, cardH, color);

                g.centeredText(this.font, Component.literal(theme.emblem), x + cardW / 2, cy - 22, color);
                String name = def != null ? Component.translatable(def.displayNameKey()).getString() : stripIds.get(i).getPath();
                g.centeredText(this.font, Component.literal(clipText(name, cardW - 10)), x + cardW / 2, cy - 4, 0xFFFFFFFF);
                if (def != null) {
                    String rName = Component.translatable(def.rarity().getTranslationKey()).getString();
                    g.centeredText(this.font, Component.literal(clipText(rName, cardW - 10)), x + cardW / 2, cy + 16, color);
                }
            }

            // Боковое затемнение краёв ленты
            for (int i = 0; i < 6; i++) {
                int alpha = (6 - i) * 34;
                int fadeCol = (alpha << 24) | (theme.bgTop & 0x00FFFFFF);
                g.fill(winX + 2 + i * 5, winY + 2, winX + 7 + i * 5, winY + winH - 2, fadeCol);
                g.fill(winX + winW - 7 - i * 5, winY + 2, winX + winW - 2 - i * 5, winY + winH - 2, fadeCol);
            }
            g.disableScissor();

            // Центральный указатель (линия + золотые треугольники-маркеры сверху и снизу)
            g.fill(cx - 1, winY - 6, cx + 1, winY + winH + 6, theme.accentSecondary);
            g.fill(cx - 5, winY - 6, cx + 6, winY - 3, theme.accentSecondary);
            g.fill(cx - 3, winY - 3, cx + 4, winY, theme.accentSecondary);
            g.fill(cx - 5, winY + winH + 3, cx + 6, winY + winH + 6, theme.accentSecondary);
            g.fill(cx - 3, winY + winH, cx + 4, winY + winH + 3, theme.accentSecondary);
        } else {
            // Режим B: Звёздная орбита с кольцами и сужающимися карточками
            double radius = (1.0 - eased) * 102.0;
            double spinAngle = eased * Math.PI * 8.0;
            int stepIdx = (int) (spinAngle / 0.8);
            if (stepIdx != lastTickCardIdx) {
                lastTickCardIdx = stepIdx;
                playTickSound((float) (0.9 + 0.6 * t));
            }

            // Декоративные орбитальные точки-кольца
            drawOrbitRing(g, cx, cy, (int) Math.max(24, radius), 28, theme.accentPrimary);
            drawOrbitRing(g, cx, cy, (int) Math.max(12, radius * 0.55), 18, theme.accentSecondary);

            for (int i = 0; i < 8; i++) {
                double a = spinAngle + i * (Math.PI * 0.25);
                int ox = (int) (cx + Math.cos(a) * radius);
                int oy = (int) (cy + Math.sin(a) * radius * 0.62);
                Identifier id = (i == 0 && wonId != null) ? wonId : stripIds.get(Math.min(i * 4, Math.max(0, stripIds.size() - 1)));
                CosmeticDefinition def = CosmeticRegistry.get(id);
                int color = def != null ? def.rarity().getColorArgb() : theme.accentPrimary;

                fillVerticalGradient(g, ox - 28, oy - 15, 56, 30,
                        theme.winter ? 0xDC112647 : 0xDC241840,
                        theme.winter ? 0xE60A172E : 0xE6150E26, 3);
                g.outline(ox - 28, oy - 15, 56, 30, color);
                g.centeredText(this.font, Component.literal(theme.emblem), ox, oy - 10, color);
                String shortName = def != null ? Component.translatable(def.displayNameKey()).getString() : "???";
                g.centeredText(this.font, Component.literal(clipText(shortName, 50)), ox, oy + 2, 0xFFFFFFFF);
            }

            // Центральная вспышка
            int corePulse = (int) (12 + Math.sin(now * 0.015) * 4);
            g.fill(cx - corePulse, cy - corePulse / 2, cx + corePulse, cy + corePulse / 2, 0x33000000 | (theme.accentSecondary & 0x00FFFFFF));
            g.centeredText(this.font, Component.literal("★"), cx, cy - 4, theme.accentSecondary);
        }

        // Прогресс-бар прокрутки внизу
        drawStyledProgressBar(g, panelX + 60, panelY + panelH - 26, panelW - 120, 5, (float) t, theme.accentPrimary);
    }

    private void renderResult(GuiGraphicsExtractor g, long now) {
        int cx = panelX + panelW / 2;
        int cy = panelY + panelH / 2 - 4;
        int col = wonRarity.getColorArgb();
        int rgb = col & 0x00FFFFFF;

        // Пульсирующий ореол позади карточки награды
        double pulse = 0.5 + 0.5 * Math.sin((now - resultStartMs) * 0.005);
        int glowA1 = (int) (26 + pulse * 22);
        int glowA2 = (int) (46 + pulse * 28);
        g.fill(cx - 168, cy - 78, cx + 168, cy + 72, (glowA1 << 24) | rgb);
        g.fill(cx - 156, cy - 68, cx + 156, cy + 62, (glowA2 << 24) | rgb);

        // Главная карточка награды
        int cardX = cx - 150;
        int cardY = cy - 64;
        int cardW = 300;
        int cardH = 124;
        fillVerticalGradient(g, cardX, cardY, cardW, cardH, theme.leftPanelTop, theme.leftPanelBot, 8);
        g.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 4, col);
        g.outline(cardX, cardY, cardW, cardH, col);
        drawCornerOrnaments(g, cardX, cardY, cardW, cardH, theme.accentSecondary, col);

        CosmeticDefinition def = CosmeticRegistry.get(wonId);
        Component itemName = def != null ? Component.translatable(def.displayNameKey()) : Component.literal(String.valueOf(wonId));
        Component rarityName = Component.translatable(wonRarity.getTranslationKey());

        g.centeredText(this.font, Component.literal(theme.emblem + " ВЫ ПОЛУЧИЛИ " + theme.emblem), cx, cardY + 12, theme.accentSecondary);
        drawHorizontalAccentLine(g, cardX + 36, cardY + 25, cardW - 72, col, theme.accentSecondary);

        g.centeredText(this.font, itemName, cx, cardY + 38, 0xFFFFFFFF);

        // Плашка редкости
        int pillW = Math.max(88, this.font.width(rarityName) + 22);
        int pillX = cx - pillW / 2;
        int pillY = cardY + 56;
        g.fill(pillX, pillY, pillX + pillW, pillY + 16, 0x44000000 | rgb);
        g.outline(pillX, pillY, pillW, 16, col);
        g.centeredText(this.font, rarityName, cx, pillY + 4, col);

        int infoY = cardY + 82;
        if (wonRarity == CosmeticRarity.WINTER_EFIR) {
            g.centeredText(this.font, Component.literal("★ Лимитированный трофей Зимы 2026 ★"), cx, infoY, 0xFFFFD76A);
            infoY += 15;
        }
        if (bonusSummary != null && !bonusSummary.isBlank()) {
            g.centeredText(this.font, Component.literal(bonusSummary), cx, infoY, theme.accentPrimary);
        }
    }

    // ───────────────────────── Тематические фоны ─────────────────────────

    private void drawWinterBackdrop(GuiGraphicsExtractor g, int x, int y, int w, int h, long now) {
        double time = now * 0.001;
        // 2 плавные ленты северного сияния в верхней половине
        int segs = 28;
        int segW = Math.max(1, (w + segs - 1) / segs);
        for (int r = 0; r < 2; r++) {
            int baseY = y + 36 + r * 28;
            int rgb = (r == 0) ? 0x44F2C8 : 0x7E8CFF;
            for (int i = 0; i < segs; i++) {
                int sx = x + i * segW;
                int ex = Math.min(x + w, sx + segW);
                double wave = Math.sin(i * 0.34 + time * (0.9 + r * 0.35) + r * 2.1);
                int top = baseY + (int) (wave * 10);
                int bandH = 18 + (int) ((0.5 + 0.5 * Math.cos(i * 0.25 - time * 0.7)) * 14);
                g.fill(sx, top, ex, top + bandH / 3, (0x12 << 24) | rgb);
                g.fill(sx, top + bandH / 3, ex, top + (bandH * 2) / 3, (0x24 << 24) | rgb);
                g.fill(sx, top + (bandH * 2) / 3, ex, top + bandH, (0x10 << 24) | rgb);
            }
        }
        // Мягко падающие снежинки и звёздочки
        for (int i = 0; i < 34; i++) {
            int seed = i * 97 + 13;
            double speed = 10.0 + (i % 5) * 4.5;
            int sx = x + ((seed * 37 + (int) (Math.sin(time + i) * 10)) % Math.max(1, w - 6) + w - 6) % Math.max(1, w - 6) + 3;
            int sy = y + 36 + ((int) (seed * 19 + time * speed) % Math.max(1, h - 42));
            int alpha = 75 + (i % 4) * 35;
            int col = (alpha << 24) | (i % 5 == 0 ? 0xFFE8A0 : 0xD8F6FF);
            g.fill(sx, sy, sx + 2, sy + 2, col);
        }
    }

    private void drawFragmentBackdrop(GuiGraphicsExtractor g, int x, int y, int w, int h, long now) {
        double time = now * 0.001;
        // Мягкие диагональные астрально-золотые лучи
        for (int r = 0; r < 3; r++) {
            int cx = x + (w * (r + 1)) / 4 + (int) (Math.sin(time * 0.4 + r) * 18);
            int rgb = (r == 1) ? 0xD4A24C : 0x8F63D6;
            g.fill(cx - 26, y + 35, cx + 26, y + h - 2, (0x0E << 24) | rgb);
            g.fill(cx - 10, y + 35, cx + 10, y + h - 2, (0x16 << 24) | rgb);
        }
        // Медленно поднимающиеся золотые и аметистовые рунические искры
        for (int i = 0; i < 32; i++) {
            int seed = i * 83 + 29;
            double speed = 7.0 + (i % 4) * 3.5;
            int sx = x + ((seed * 41 + (int) (Math.cos(time * 0.8 + i) * 8)) % Math.max(1, w - 6) + w - 6) % Math.max(1, w - 6) + 3;
            int offset = ((int) (seed * 23 + time * speed)) % Math.max(1, h - 42);
            int sy = y + h - 4 - offset;
            double twinkle = 0.5 + 0.5 * Math.sin(time * 2.5 + i * 1.7);
            int alpha = (int) (60 + twinkle * 130);
            int rgb = (i % 3 == 0) ? 0xF5C86B : 0xC49BFF;
            g.fill(sx, sy, sx + 2, sy + 2, (alpha << 24) | rgb);
            if (twinkle > 0.82) {
                g.fill(sx - 1, sy, sx + 3, sy + 2, ((alpha / 3) << 24) | rgb);
                g.fill(sx, sy - 1, sx + 2, sy + 3, ((alpha / 3) << 24) | rgb);
            }
        }
    }

    // ───────────────────────── Утилиты отрисовки ─────────────────────────

    private void drawOrbitRing(GuiGraphicsExtractor g, int cx, int cy, int radius, int dots, int color) {
        int col = 0x55000000 | (color & 0x00FFFFFF);
        for (int i = 0; i < dots; i++) {
            double a = (Math.PI * 2.0 * i) / dots;
            int px = (int) (cx + Math.cos(a) * radius);
            int py = (int) (cy + Math.sin(a) * radius * 0.62);
            g.fill(px, py, px + 2, py + 2, col);
        }
    }

    private static void drawStyledProgressBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float ratio, int color) {
        g.fill(x, y, x + w, y + h, 0xCC0A1120);
        g.outline(x, y, w, h, 0x55FFFFFF);
        float clamped = Math.max(0f, Math.min(1f, ratio));
        int fillW = (int) ((w - 2) * clamped);
        if (fillW > 0) {
            g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, color);
            g.fill(x + 1, y + 1, x + 1 + fillW, y + 2, 0x66FFFFFF);
        }
    }

    private static void drawHorizontalAccentLine(GuiGraphicsExtractor g, int x, int y, int w, int leftColor, int rightColor) {
        int segs = 16;
        int segW = Math.max(1, (w + segs - 1) / segs);
        for (int i = 0; i < segs; i++) {
            float t = (float) i / Math.max(1, segs - 1);
            int sx = x + i * segW;
            int ex = Math.min(x + w, sx + segW);
            g.fill(sx, y, ex, y + 1, lerpArgb(leftColor, rightColor, t));
        }
    }

    private static void drawCornerOrnaments(GuiGraphicsExtractor g, int x, int y, int w, int h, int topColor, int bottomColor) {
        int len = 8;
        g.fill(x, y, x + len, y + 1, topColor);
        g.fill(x, y, x + 1, y + len, topColor);
        g.fill(x + w - len, y, x + w, y + 1, topColor);
        g.fill(x + w - 1, y, x + w, y + len, topColor);

        g.fill(x, y + h - 1, x + len, y + h, bottomColor);
        g.fill(x, y + h - len, x + 1, y + h, bottomColor);
        g.fill(x + w - len, y + h - 1, x + w, y + h, bottomColor);
        g.fill(x + w - 1, y + h - len, x + w, y + h, bottomColor);
    }

    private static void fillVerticalGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int topArgb, int botArgb, int steps) {
        if (w <= 0 || h <= 0) return;
        int count = Math.max(1, Math.min(steps, h));
        for (int i = 0; i < count; i++) {
            int y0 = y + (i * h) / count;
            int y1 = y + ((i + 1) * h) / count;
            float t = (count == 1) ? 0f : (float) i / (count - 1);
            g.fill(x, y0, x + w, y1, lerpArgb(topArgb, botArgb, t));
        }
    }

    private static int lerpArgb(int c1, int c2, float t) {
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int gr = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    private String clipText(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "…";
        int limit = Math.max(0, maxWidth - this.font.width(ellipsis));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (this.font.width(sb.toString() + c) > limit) break;
            sb.append(c);
        }
        return sb + ellipsis;
    }

    private void playTickSound(float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 0.25f, pitch, false);
        }
    }

    private void playWinSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.7f, 1.2f, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Кастомная кнопка под стилистику выбранного сундука (Новогодний / Фрагменты).
     */
    private final class CrateButton extends Button.Plain {
        private final CrateBtnStyle style;
        private final boolean activeState;

        private CrateButton(int x, int y, int w, int h, Component label, CrateBtnStyle style, boolean activeState, OnPress onPress) {
            super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
            this.style = style;
            this.activeState = activeState;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor gui) {
            int bx = this.getX();
            int by = this.getY();
            int bw = this.getWidth();
            int bh = this.getHeight();
            boolean hovered = this.active && (this.isHovered() || this.isFocused());

            int topBg, botBg, border, accentBar = 0, textColor;
            switch (this.style) {
                case PRIMARY -> {
                    topBg = hovered ? theme.primaryHoverTop : theme.primaryTop;
                    botBg = hovered ? theme.primaryHoverBot : theme.primaryBot;
                    border = hovered ? theme.primaryHoverBorder : theme.primaryBorder;
                    accentBar = theme.accentSecondary;
                    textColor = 0xFFFFFFFF;
                }
                case CLOSE -> {
                    if (hovered) {
                        topBg = 0xF05E223D;
                        botBg = 0xF43D152B;
                        border = 0xFFFF85A8;
                        accentBar = 0xFFFF7FA8;
                        textColor = 0xFFFFF0F5;
                    } else {
                        topBg = 0xE63D192D;
                        botBg = 0xEC27101E;
                        border = 0xFF9C4B6A;
                        textColor = 0xFFF0C7D6;
                    }
                }
                default -> { // TOGGLE
                    if (this.activeState) {
                        topBg = theme.toggleActiveTop;
                        botBg = theme.toggleActiveBot;
                        border = hovered ? theme.accentSecondary : theme.toggleActiveBorder;
                        accentBar = theme.accentPrimary;
                        textColor = 0xFFFFFFFF;
                    } else if (hovered) {
                        topBg = theme.toggleActiveTop;
                        botBg = theme.toggleBot;
                        border = theme.toggleActiveBorder;
                        textColor = 0xFFFFFFFF;
                    } else {
                        topBg = theme.toggleTop;
                        botBg = theme.toggleBot;
                        border = theme.toggleBorder;
                        textColor = theme.subTextColor;
                    }
                }
            }

            fillVerticalGradient(gui, bx, by, bw, bh, topBg, botBg, 4);
            gui.fill(bx + 1, by + 1, bx + bw - 1, by + 2, hovered ? 0x38FFFFFF : 0x1EFFFFFF);
            if (accentBar != 0) {
                gui.fill(bx + 2, by + bh - 2, bx + bw - 2, by + bh - 1, accentBar);
            }
            gui.outline(bx, by, bw, bh, border);
            if (hovered || this.activeState) {
                gui.fill(bx, by, bx + 2, by + 1, 0xFFFFFFFF);
                gui.fill(bx + bw - 2, by, bx + bw, by + 1, 0xFFFFFFFF);
            }

            int textY = by + (bh - 8) / 2;
            String raw = this.getMessage().getString();
            gui.centeredText(CrateOpeningScreen.this.font, Component.literal(clipText(raw, bw - 8)), bx + bw / 2, textY, textColor);
        }
    }
}
