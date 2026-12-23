package com.noctolisium.noctostarsiege.tree.client;

import com.noctolisium.noctostarsiege.tree.ChristmasTreeConfig;
import com.noctolisium.noctostarsiege.tree.ChristmasTreeConfig.*;
import com.noctolisium.noctostarsiege.tree.ChristmasTreeNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Random;

/**
 * Экран кастомизации Наряжаемой ёлки (Модуль 08):
 * - Слева: живой интерактивный превью-силуэт ёлки с переключателем «День / Ночь» и анимацией гирлянды
 * - Справа: 5 вкладок (Гирлянда, Мишура, Шарики, Верхушка, Снег и низ)
 * - Снизу: «Случайная ёлка», 3 пресета («Классика», «Ледяная Элая», «Северное Сияние»), «Сохранить»
 */
public class ChristmasTreeScreen extends Screen {
    private static final String[] TABS = { "Гирлянда", "Мишура", "Шарики", "Верхушка", "Снег/Низ" };
    private static final Random RNG = new Random();

    private final BlockPos pos;
    private ChristmasTreeConfig cfg;
    private int activeTab = 0;
    private boolean nightPreview = true;

    private int panelX, panelY, panelW, panelH;

    public ChristmasTreeScreen(BlockPos pos, ChristmasTreeConfig initialConfig) {
        super(Component.literal("Наряжаемая ёлка"));
        this.pos = pos;
        this.cfg = initialConfig != null ? initialConfig : ChristmasTreeConfig.classicPreset();
    }

    @Override
    protected void init() {
        this.panelW = Math.min(490, this.width - 20);
        this.panelH = Math.min(280, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        // Тумблер День / Ночь под превью
        addRenderableWidget(Button.builder(Component.literal(nightPreview ? "☾ Ночь" : "☀ День"), b -> {
            nightPreview = !nightPreview;
            rebuildWidgets();
        }).bounds(panelX + 16, panelY + panelH - 58, 90, 18).build());

        // 5 вкладок справа
        int rightX = panelX + 204;
        int tabW = (panelW - 216) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            addRenderableWidget(Button.builder(Component.literal(TABS[i]), b -> {
                activeTab = idx;
                rebuildWidgets();
            }).bounds(rightX + i * tabW, panelY + 30, tabW - 2, 18).build());
        }

        // Элементы управления активной вкладки
        int cx = rightX;
        int cy = panelY + 58;
        int cw = panelW - 218;

        switch (activeTab) {
            case 0 -> { // Гирлянда
                addCycleButton(cx, cy, cw, "Тип гирлянды: " + cfg.garlandType().name(), () ->
                        cfg = withGarlandType(next(cfg.garlandType(), GarlandType.values())));
                addCycleButton(cx, cy + 26, cw, "Палитра: " + cfg.garlandPalette().name(), () ->
                        cfg = withGarlandPalette(next(cfg.garlandPalette(), GarlandPalette.values())));
                addCycleButton(cx, cy + 52, cw, "Анимация: " + cfg.garlandAnim().name(), () ->
                        cfg = withGarlandAnim(next(cfg.garlandAnim(), GarlandAnim.values())));
            }
            case 1 -> { // Мишура
                addCycleButton(cx, cy, cw, "Тип мишуры: " + cfg.tinselType().name(), () ->
                        cfg = withTinselType(next(cfg.tinselType(), TinselType.values())));
                addCycleButton(cx, cy + 26, cw, "Цвет мишуры: " + cfg.tinselColor().name(), () ->
                        cfg = withTinselColor(next(cfg.tinselColor(), TinselColor.values())));
            }
            case 2 -> { // Шарики
                addCycleButton(cx, cy, cw, "Стиль игрушек: " + cfg.ornamentStyle().name(), () ->
                        cfg = withOrnamentStyle(next(cfg.ornamentStyle(), OrnamentStyle.values())));
                addCycleButton(cx, cy + 26, cw, "Цвета игрушек: " + cfg.ornamentPalette().name(), () ->
                        cfg = withOrnamentPalette(next(cfg.ornamentPalette(), OrnamentPalette.values())));
                addCycleButton(cx, cy + 52, cw, "Плотность: " + cfg.ornamentDensity().name(), () ->
                        cfg = withOrnamentDensity(next(cfg.ornamentDensity(), OrnamentDensity.values())));
            }
            case 3 -> { // Верхушка
                addCycleButton(cx, cy, cw, "Верхушка: " + cfg.topperType().name(), () ->
                        cfg = withTopper(next(cfg.topperType(), TopperType.values())));
            }
            case 4 -> { // Снег и низ
                addCycleButton(cx, cy, cw, "Снег на ветвях: " + cfg.snowLevel().name(), () ->
                        cfg = withSnow(next(cfg.snowLevel(), SnowLevel.values())));
                addCycleButton(cx, cy + 26, cw, "Подставка: " + cfg.baseStyle().name(), () ->
                        cfg = withBase(next(cfg.baseStyle(), BaseStyle.values())));
            }
        }

        // Нижняя панель: Случайная + 3 пресета + Сохранить
        int by = panelY + panelH - 30;
        addRenderableWidget(Button.builder(Component.literal("Случайная"), b -> {
            cfg = ChristmasTreeConfig.random(RNG);
            rebuildWidgets();
        }).bounds(panelX + 12, by, 72, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Классика"), b -> {
            cfg = ChristmasTreeConfig.classicPreset();
            rebuildWidgets();
        }).bounds(panelX + 88, by, 68, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Ледяная"), b -> {
            cfg = ChristmasTreeConfig.iceElayaPreset();
            rebuildWidgets();
        }).bounds(panelX + 160, by, 64, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Сияние"), b -> {
            cfg = ChristmasTreeConfig.auroraPreset();
            rebuildWidgets();
        }).bounds(panelX + 228, by, 60, 20).build());

        addRenderableWidget(Button.builder(Component.literal("✓ Сохранить"), b -> {
            ClientPlayNetworking.send(new ChristmasTreeNetworking.UpdateChristmasTreeC2S(pos, cfg));
            onClose();
        }).bounds(panelX + panelW - 102, by, 90, 20).build());
    }

    private void addCycleButton(int x, int y, int w, String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE60D1628);
        drawBorder(g, panelX, panelY, panelW, panelH, 0xFF4C8CD9);
        g.text(this.font, Component.literal("✦ Кастомизация Наряжаемой ёлки"), panelX + 14, panelY + 10, 0xFFE6F4FF, true);

        // Живой превью-блок слева
        int px = panelX + 14;
        int py = panelY + 30;
        int pw = 180;
        int ph = panelH - 96;
        g.fill(px, py, px + pw, py + ph, nightPreview ? 0xFF070D1A : 0xFF5D8FC2);
        drawBorder(g, px, py, pw, ph, 0xFF2D4B7A);

        int tx = px + pw / 2;
        int ty = py + ph - 20;

        // Подставка
        int baseCol = switch (cfg.baseStyle()) {
            case WOOD_CROSS -> 0xFF6B4226;
            case DECOR_POT -> 0xFFB83A3A;
            case GIFT_SKIRT -> 0xFFD4AF37;
        };
        g.fill(tx - 16, ty - 10, tx + 16, ty + 6, baseCol);

        // 4 яруса хвои
        int leafCol = nightPreview ? 0xFF1A4D2E : 0xFF287544;
        for (int tier = 0; tier < 4; tier++) {
            int halfW = 48 - tier * 10;
            int yTop = ty - 34 - tier * 24;
            int yBot = yTop + 26;
            g.fill(tx - halfW, yTop, tx + halfW, yBot, leafCol);
            if (cfg.snowLevel() != SnowLevel.NONE) {
                int snowH = cfg.snowLevel() == SnowLevel.HEAVY_SNOW ? 5 : 2;
                g.fill(tx - halfW, yTop, tx + halfW, yTop + snowH, 0xFFEBF7FF);
            }
        }

        // Верхушка
        if (cfg.topperType() != TopperType.NONE) {
            int topCol = switch (cfg.topperType()) {
                case GOLD_STAR -> 0xFFFFD76A;
                case BLUE_GIANT -> 0xFF5CE1E6;
                case SPARK_ANGEL -> 0xFFFFF0C2;
                case BIG_BOW -> 0xFFE63946;
                default -> 0xFFFFFFFF;
            };
            g.fill(tx - 6, ty - 122, tx + 6, ty - 108, topCol);
        }

        // Анимированные огоньки гирлянды
        if (cfg.garlandType() != GarlandType.NONE) {
            long ms = System.currentTimeMillis();
            double pulse = cfg.garlandAnim() == GarlandAnim.BREATHING ? (0.5 + 0.5 * Math.sin(ms * 0.005)) : 1.0;
            int gCol = switch (cfg.garlandPalette()) {
                case WARM_GOLD -> 0xFFFFD166;
                case MULTICOLOR -> ((ms / 400) % 2 == 0) ? 0xFFFF595E : 0xFF5CE1E6;
                case ICY_BLUE -> 0xFF7FE8FF;
                case AURORA -> ((ms / 500) % 2 == 0) ? 0xFF38EF7D : 0xFFB36BFF;
                case CANDY_RED_WHITE -> 0xFFFF4D6D;
                case CUSTOM -> 0xFF000000 | (cfg.customGarlandHex() & 0xFFFFFF);
            };
            if (pulse > 0.35) {
                for (int i = 0; i < 8; i++) {
                    int lx = tx - 28 + (i * 19) % 56;
                    int ly = ty - 22 - i * 11;
                    g.fill(lx - 2, ly - 2, lx + 2, ly + 2, gCol);
                }
            }
        }

        super.extractRenderState(g);
    }

    private static <E extends Enum<E>> E next(E cur, E[] all) {
        return all[(cur.ordinal() + 1) % all.length];
    }

    private ChristmasTreeConfig withGarlandType(GarlandType v) { return new ChristmasTreeConfig(v, cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withGarlandPalette(GarlandPalette v) { return new ChristmasTreeConfig(cfg.garlandType(), v, cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withGarlandAnim(GarlandAnim v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), v, cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withTinselType(TinselType v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), v, cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withTinselColor(TinselColor v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), v, cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withOrnamentStyle(OrnamentStyle v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), v, cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withOrnamentPalette(OrnamentPalette v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), v, cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withOrnamentDensity(OrnamentDensity v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), v, cfg.topperType(), cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withTopper(TopperType v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), v, cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withSnow(SnowLevel v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), v, cfg.baseStyle(), cfg.customGarlandHex()); }
    private ChristmasTreeConfig withBase(BaseStyle v) { return new ChristmasTreeConfig(cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(), cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(), cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(), cfg.snowLevel(), v, cfg.customGarlandHex()); }

    private static void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
