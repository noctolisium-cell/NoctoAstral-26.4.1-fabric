package com.noctolisium.noctoastral.cosmetic.client;

import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.CosmeticVariant;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctoastral.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctoastral.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctoastral.cosmetic.vfx.GradientTextHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Экран гардероба NoctoAstral (открывается клавишей K или командой /wardrobe).
 * - Слева: 3D-превью игрока со свободным вращением во всех плоскостях (ЛКМ: yaw/pitch, ПКМ: roll, колёсико: зум, 2× клик: сброс),
 *   ровным положением головы, тумблером «Шлем: Скрыт/Виден» и кнопкой «Сбросить всё».
 * - Сверху: стилизованные вкладки по CosmeticSlot + фильтры коллекций.
 * - Справа: сетка карточек на едином астрально-звёздном фоне с авророй, расцветками и стилизованными кнопками.
 */
public class WardrobeScreen extends Screen {
    private enum CollectionFilter {
        ALL("Все"),
        BASE("Фрагменты"),
        WINTER("Зима 2026"),
        VETERAN("Исток"),
        UNLOCKED("Открытые");

        final String label;

        CollectionFilter(String label) {
            this.label = label;
        }
    }

    private enum AstralButtonStyle {
        TAB,
        FILTER,
        ACTION,
        PRIMARY,
        DANGER
    }

    private CosmeticSlot selectedSlot = CosmeticSlot.HEAD;
    private CollectionFilter filter = CollectionFilter.ALL;
    private Identifier selectedCosmeticId = null;
    private String selectedVariantId = null;

    private float previewYaw = 25.0f;
    private float previewPitch = 0.0f;
    private float previewRoll = 0.0f;
    private float previewScale = 52.0f;
    private int draggingPreviewButton = -1;
    private int scrollOffset = 0;

    private int panelX, panelY, panelW, panelH;
    private int leftX, leftY, leftW, leftH;
    private int gridX, gridY, gridW, gridH;
    private AstralButton equipBtn;

    private final List<CardBounds> renderedCards = new ArrayList<>();
    private final List<VariantSwatch> renderedSwatches = new ArrayList<>();

    private record CardBounds(int x, int y, int w, int h, CosmeticDefinition def) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record VariantSwatch(int x, int y, int size, CosmeticVariant variant, boolean unlocked) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + size && my >= y && my < y + size;
        }
    }

    private static WardrobeScreen activeInstance = null;

    public static void refreshIfOpen() {
        if (activeInstance != null) {
            activeInstance.refreshFromState();
        }
    }

    public WardrobeScreen() {
        super(Component.translatable("gui.noctostarsiege.wardrobe.title"));
    }

    public void refreshFromState() {
        this.rebuildWidgets();
    }

    @Override
    public void removed() {
        super.removed();
        if (activeInstance == this) {
            activeInstance = null;
        }
    }

    @Override
    protected void init() {
        activeInstance = this;
        this.panelW = Math.min(540, this.width - 16);
        this.panelH = Math.min(320, this.height - 16);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        this.leftX = this.panelX + 10;
        this.leftY = this.panelY + 56;
        this.leftW = 148;
        this.leftH = this.panelH - 66;

        this.gridX = this.leftX + this.leftW + 10;
        this.gridY = this.panelY + 56;
        this.gridW = this.panelX + this.panelW - 10 - this.gridX;
        this.gridH = this.panelH - 110;

        // Верхняя строка: стилизованные вкладки слотов (11 слотов)
        CosmeticSlot[] slots = CosmeticSlot.values();
        int slotRowY = this.panelY + 18;
        int slotGap = 2;
        int totalSlotW = this.panelW - 20;
        int slotW = (totalSlotW - slotGap * (slots.length - 1)) / slots.length;
        int sx = this.panelX + 10;
        for (CosmeticSlot slot : slots) {
            boolean active = slot == this.selectedSlot;
            this.addRenderableWidget(new AstralButton(
                    sx, slotRowY, slotW, 16,
                    Component.literal(slot.getShortLabel()),
                    AstralButtonStyle.TAB,
                    active,
                    btn -> {
                        this.selectedSlot = slot;
                        this.selectedCosmeticId = null;
                        this.selectedVariantId = null;
                        this.scrollOffset = 0;
                        this.rebuildWidgets();
                    }
            ));
            sx += slotW + slotGap;
        }

        // Вторая строка: фильтры коллекций
        CollectionFilter[] filters = CollectionFilter.values();
        int filterY = this.panelY + 37;
        int filterGap = 4;
        int filterW = (this.gridW - filterGap * (filters.length - 1)) / filters.length;
        int fx = this.gridX;
        for (CollectionFilter f : filters) {
            boolean active = f == this.filter;
            this.addRenderableWidget(new AstralButton(
                    fx, filterY, filterW, 15,
                    Component.literal(f.label),
                    AstralButtonStyle.FILTER,
                    active,
                    btn -> {
                        this.filter = f;
                        this.scrollOffset = 0;
                        this.rebuildWidgets();
                    }
            ));
            fx += filterW + filterGap;
        }

        // Левая панель: кнопки под 3D-превью
        PlayerCosmeticComponent comp = getLocalComponent();
        boolean hideHelmet = comp != null && comp.isHideArmorHelmetVisual();
        this.addRenderableWidget(new AstralButton(
                this.leftX + 4, this.leftY + this.leftH - 42, this.leftW - 8, 18,
                Component.literal("Шлем: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(hideHelmet ? "Скрыт" : "Виден")
                                .withStyle(hideHelmet ? ChatFormatting.AQUA : ChatFormatting.GREEN)),
                AstralButtonStyle.ACTION,
                hideHelmet,
                btn -> {
                    ClientPlayNetworking.send(new CosmeticNetworking.WardrobeActionPayload("toggle_hide_helmet"));
                    PlayerCosmeticComponent liveComp = getLocalComponent();
                    if (liveComp != null) {
                        liveComp.setHideArmorHelmetVisual(!liveComp.isHideArmorHelmetVisual());
                    }
                    this.rebuildWidgets();
                }
        ));

        this.addRenderableWidget(new AstralButton(
                this.leftX + 4, this.leftY + this.leftH - 21, this.leftW - 8, 18,
                Component.literal("Сбросить всё"),
                AstralButtonStyle.DANGER,
                false,
                btn -> {
                    ClientPlayNetworking.send(new CosmeticNetworking.WardrobeActionPayload("unequip_all"));
                    PlayerCosmeticComponent liveComp = getLocalComponent();
                    if (liveComp != null) {
                        liveComp.unequipAll();
                    }
                    this.rebuildWidgets();
                }
        ));

        // Нижняя правая панель: кнопка «Надеть / Снять» и «Закрыть»
        int bottomY = this.panelY + this.panelH - 28;
        this.equipBtn = new AstralButton(
                this.gridX + this.gridW - 156, bottomY, 92, 20,
                Component.literal("Выберите предмет"),
                AstralButtonStyle.PRIMARY,
                false,
                btn -> {
                    CosmeticDefinition currentDef = CosmeticRegistry.get(this.selectedCosmeticId);
                    PlayerCosmeticComponent liveComp = getLocalComponent();
                    if (currentDef == null || liveComp == null || !liveComp.isUnlocked(currentDef.id())) return;
                    boolean currentlyEquipped = liveComp.getEquipped(currentDef.slot()) != null
                            && liveComp.getEquipped(currentDef.slot()).id().equals(currentDef.id());
                    if (currentlyEquipped) {
                        ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(currentDef.slot().getId(), "", ""));
                        liveComp.unequip(currentDef.slot());
                    } else {
                        String varId = this.selectedVariantId != null ? this.selectedVariantId : currentDef.defaultVariantId();
                        ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(currentDef.slot().getId(), currentDef.id().toString(), varId));
                        liveComp.equip(currentDef.id(), varId);
                    }
                    syncEquipButtonState();
                }
        );
        syncEquipButtonState();
        this.addRenderableWidget(this.equipBtn);

        this.addRenderableWidget(new AstralButton(
                this.gridX + this.gridW - 60, bottomY, 60, 20,
                Component.literal("Закрыть"),
                AstralButtonStyle.ACTION,
                false,
                btn -> this.onClose()
        ));
    }

    private void syncEquipButtonState() {
        if (this.equipBtn == null) return;
        CosmeticDefinition selDef = CosmeticRegistry.get(this.selectedCosmeticId);
        PlayerCosmeticComponent comp = getLocalComponent();
        boolean canEquip = selDef != null && comp != null && comp.isUnlocked(selDef.id());
        boolean isEquipped = selDef != null && comp != null
                && comp.getEquipped(selDef.slot()) != null
                && comp.getEquipped(selDef.slot()).id().equals(selDef.id());
        String actionLabel = selDef == null
                ? "Выберите предмет"
                : (!canEquip ? "Закрыто" : (isEquipped ? "Снять" : "Надеть"));
        this.equipBtn.setMessage(Component.literal(actionLabel));
        this.equipBtn.active = canEquip;
        this.equipBtn.setButtonStyle(isEquipped ? AstralButtonStyle.DANGER : AstralButtonStyle.PRIMARY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        syncEquipButtonState();
        long now = System.currentTimeMillis();
        float phase = ((now / 45L) % 120L) / 120.0f;

        // Полноэкранный глубокий космический градиент за окном
        fillVerticalGradient(gui, 0, 0, this.width, this.height, 0xB8050918, 0xC40E132B, 14);
        drawOuterSkyStars(gui, now);

        // Внешний ореол и основная астральная панель
        gui.fill(this.panelX - 3, this.panelY - 3, this.panelX + this.panelW + 3, this.panelY + this.panelH + 3, 0x336BE7FF);
        gui.fill(this.panelX - 1, this.panelY - 1, this.panelX + this.panelW + 1, this.panelY + this.panelH + 1, 0x66466DA8);
        fillVerticalGradient(gui, this.panelX, this.panelY, this.panelW, this.panelH, 0xF2121D38, 0xF50A0F22, 16);
        drawAuroraRibbons(gui, this.panelX + 1, this.panelY + 1, this.panelW - 2, 54, now, 0x26);
        gui.fill(this.panelX + 1, this.panelY + 1, this.panelX + this.panelW - 1, this.panelY + 17, 0xAA162445);
        drawRainbowAccentBar(gui, this.panelX + 1, this.panelY + 1, this.panelW - 2, 2, phase);
        drawRainbowAccentBar(gui, this.panelX + 1, this.panelY + this.panelH - 3, this.panelW - 2, 2, (phase + 0.5f) % 1.0f);
        gui.outline(this.panelX, this.panelY, this.panelW, this.panelH, 0xFF4F7DB8);
        drawCornerAccents(gui, this.panelX, this.panelY, this.panelW, this.panelH, 0xFF8BE9FD, 0xFFD4A5FF);

        // Красочный градиентный заголовок
        Component styledTitle = GradientTextHelper.applyGradient(
                "✦ " + this.title.getString() + " ✦",
                new int[]{0x8BE9FD, 0xC6A8FF, 0xFF9EC7, 0xFFE680},
                phase, true, true
        );
        gui.centeredText(this.font, styledTitle, this.panelX + this.panelW / 2, this.panelY + 5, 0xFFFFFFFF);

        // Левая панель (3D превью игрока со звёздным небом, авророй и светящимся подиумом)
        fillVerticalGradient(gui, this.leftX, this.leftY, this.leftW, this.leftH, 0xE80D1B38, 0xEE090E20, 14);
        drawAuroraRibbons(gui, this.leftX + 1, this.leftY + 1, this.leftW - 2, 74, now + 900L, 0x3E);
        drawPreviewBackdropDecor(gui, now);
        gui.outline(this.leftX, this.leftY, this.leftW, this.leftH, 0xFF497AB3);
        drawCornerAccents(gui, this.leftX, this.leftY, this.leftW, this.leftH, 0xFF6BE7FF, 0xFFFFD97D);
        renderPlayerPreview(gui);
        gui.centeredText(this.font, Component.literal("✦ ЛКМ/ПКМ: 360° · 2× сброс ✦"), this.leftX + this.leftW / 2, this.leftY + this.leftH - 54, 0xFFA6D2FF);

        // Правая область сетки карточек — такой же насыщенный астральный фон со звёздами и сиянием
        fillVerticalGradient(gui, this.gridX, this.gridY, this.gridW, this.gridH, 0xE60D1A35, 0xEC080D1E, 14);
        drawAuroraRibbons(gui, this.gridX + 1, this.gridY + 1, this.gridW - 2, 68, now + 2100L, 0x32);
        drawGridBackdropStars(gui, now);
        gui.outline(this.gridX, this.gridY, this.gridW, this.gridH, 0xFF4772A8);
        drawCornerAccents(gui, this.gridX, this.gridY, this.gridW, this.gridH, 0xFF7CE8FF, 0xFFC57BFF);

        renderCosmeticGrid(gui);
        renderBottomVariantBar(gui, now);

        super.extractRenderState(gui);

        // Тултипы поверх виджетов
        renderHoveredTooltip(gui);
    }

    private void fillVerticalGradient(GuiGraphicsExtractor gui, int x, int y, int w, int h, int topArgb, int bottomArgb, int bands) {
        if (w <= 0 || h <= 0) return;
        int steps = Math.max(1, Math.min(bands, h));
        int ta = (topArgb >>> 24) & 0xFF;
        int tr = (topArgb >>> 16) & 0xFF;
        int tg = (topArgb >>> 8) & 0xFF;
        int tb = topArgb & 0xFF;
        int ba = (bottomArgb >>> 24) & 0xFF;
        int br = (bottomArgb >>> 16) & 0xFF;
        int bg = (bottomArgb >>> 8) & 0xFF;
        int bb = bottomArgb & 0xFF;
        for (int i = 0; i < steps; i++) {
            int y0 = y + (i * h) / steps;
            int y1 = y + ((i + 1) * h) / steps;
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            int a = (int) (ta + (ba - ta) * t);
            int r = (int) (tr + (br - tr) * t);
            int g = (int) (tg + (bg - tg) * t);
            int b = (int) (tb + (bb - tb) * t);
            gui.fill(x, y0, x + w, y1, (a << 24) | (r << 16) | (g << 8) | b);
        }
    }

    private void drawOuterSkyStars(GuiGraphicsExtractor gui, long now) {
        int[] starColors = {0x9BE8FF, 0xFFE7A8, 0xD2A8FF, 0xFFA8D6};
        for (int i = 0; i < 28; i++) {
            int sx = ((i * 97 + 31) * 37) % Math.max(1, this.width);
            int sy = ((i * 53 + 17) * 29) % Math.max(1, this.height);
            if (sx >= this.panelX - 6 && sx <= this.panelX + this.panelW + 6
                    && sy >= this.panelY - 6 && sy <= this.panelY + this.panelH + 6) {
                continue;
            }
            double pulse = 0.25 + 0.75 * (0.5 + 0.5 * Math.sin(now * 0.0022 + i * 1.1));
            int alpha = (int) (pulse * 170);
            int col = (alpha << 24) | starColors[i % starColors.length];
            gui.fill(sx, sy, sx + 2, sy + 2, col);
        }
    }

    private void drawAuroraRibbons(GuiGraphicsExtractor gui, int x, int y, int width, int height, long now, int peakAlpha) {
        if (width <= 8 || height <= 8) return;
        int[] stops = {0x38EF7D, 0x4CE4FF, 0xA882FF, 0xFF7EC8, 0x38EF7D};
        int cols = Math.max(14, width / 10);
        double time = now * 0.0012;
        for (int i = 0; i < cols; i++) {
            int sx = x + (i * width) / cols;
            int ex = x + ((i + 1) * width) / cols;
            float u = (float) i / cols;
            double wave1 = Math.sin(u * 4.5 + time) * 0.5 + 0.5;
            double wave2 = Math.cos(u * 7.2 - time * 0.7) * 0.5 + 0.5;
            int ribbonTop = y + (int) (wave1 * (height * 0.26));
            int ribbonH = (int) (height * (0.28 + 0.34 * wave2));
            int rgb = GradientTextHelper.sampleCyclicRgb(stops, (u + (float) (time * 0.08)) % 1.0f);

            int aMid = Math.min(255, (int) (peakAlpha * (0.55 + 0.45 * wave2)));
            int aEdge = aMid / 3;
            int rEnd = Math.min(y + height, ribbonTop + ribbonH);
            int midTop = Math.min(rEnd, ribbonTop + ribbonH / 4);
            int midBot = Math.min(rEnd, ribbonTop + (ribbonH * 3) / 4);

            if (midTop > ribbonTop) gui.fill(sx, ribbonTop, ex, midTop, (aEdge << 24) | rgb);
            if (midBot > midTop) gui.fill(sx, midTop, ex, midBot, (aMid << 24) | rgb);
            if (rEnd > midBot) gui.fill(sx, midBot, ex, rEnd, (aEdge << 24) | rgb);
        }
    }

    private void drawGridBackdropStars(GuiGraphicsExtractor gui, long now) {
        int[] starColors = {0x9BE8FF, 0xFFE7A8, 0xD2A8FF, 0xFFA8D6, 0x8AF5C8};
        for (int i = 0; i < 24; i++) {
            int rx = ((i * 71 + 19) * 43) % Math.max(1, this.gridW - 12);
            int ry = ((i * 47 + 13) * 31) % Math.max(1, this.gridH - 12);
            int sx = this.gridX + 6 + rx;
            int sy = this.gridY + 6 + ry;
            double pulse = 0.25 + 0.75 * (0.5 + 0.5 * Math.sin(now * 0.0026 + i * 1.4));
            int alpha = (int) (pulse * 185);
            int rgb = starColors[i % starColors.length];
            gui.fill(sx, sy, sx + 2, sy + 2, (alpha << 24) | rgb);
            if (i % 4 == 0) {
                int glowAlpha = alpha / 3;
                gui.fill(sx - 1, sy, sx + 3, sy + 2, (glowAlpha << 24) | rgb);
                gui.fill(sx, sy - 1, sx + 2, sy + 3, (glowAlpha << 24) | rgb);
            }
        }
        // Мягкое нижнее фиолетово-бирюзовое свечение внизу сетки
        int glowY = this.gridY + this.gridH - 28;
        fillVerticalGradient(gui, this.gridX + 1, glowY, this.gridW - 2, 27, 0x001E2852, 0x3A3D2B6E, 6);
    }

    private void drawRainbowAccentBar(GuiGraphicsExtractor gui, int x, int y, int width, int height, float phase) {
        int[] stops = new int[]{0x6BE7FF, 0xB388FF, 0xFF7FA8, 0xFFE07D, 0x62E6B5};
        int segments = Math.max(12, width / 12);
        for (int i = 0; i < segments; i++) {
            int sx = x + (i * width) / segments;
            int ex = x + ((i + 1) * width) / segments;
            float t = ((float) i / segments + phase) % 1.0f;
            int rgb = GradientTextHelper.sampleCyclicRgb(stops, t);
            gui.fill(sx, y, ex, y + height, 0xFF000000 | rgb);
        }
    }

    private void drawCornerAccents(GuiGraphicsExtractor gui, int x, int y, int w, int h, int topColor, int bottomColor) {
        int len = 7;
        gui.fill(x, y, x + len, y + 1, topColor);
        gui.fill(x, y, x + 1, y + len, topColor);
        gui.fill(x + w - len, y, x + w, y + 1, topColor);
        gui.fill(x + w - 1, y, x + w, y + len, topColor);
        gui.fill(x, y + h - 1, x + len, y + h, bottomColor);
        gui.fill(x, y + h - len, x + 1, y + h, bottomColor);
        gui.fill(x + w - len, y + h - 1, x + w, y + h, bottomColor);
        gui.fill(x + w - 1, y + h - len, x + w, y + h, bottomColor);
    }

    private void drawPreviewBackdropDecor(GuiGraphicsExtractor gui, long now) {
        int[][] stars = {
                {16, 18}, {38, 12}, {122, 16}, {134, 34}, {22, 54},
                {128, 66}, {18, 92}, {130, 108}, {44, 32}, {106, 26},
                {28, 124}, {118, 132}, {74, 14}, {62, 46}, {94, 88}
        };
        int[] starColors = {0x9BE8FF, 0xFFE7A8, 0xD2A8FF, 0xFFA8D6};
        int maxStarY = this.leftY + this.leftH - 64;
        for (int i = 0; i < stars.length; i++) {
            int sx = this.leftX + stars[i][0];
            int sy = this.leftY + stars[i][1];
            if (sy >= maxStarY) continue;
            double pulse = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(now * 0.003 + i * 1.3));
            int alpha = (int) (pulse * 225);
            int rgb = starColors[i % starColors.length];
            gui.fill(sx, sy, sx + 2, sy + 2, (alpha << 24) | rgb);
            if (i % 3 == 0) {
                int halo = alpha / 3;
                gui.fill(sx - 1, sy, sx + 3, sy + 2, (halo << 24) | rgb);
                gui.fill(sx, sy - 1, sx + 2, sy + 3, (halo << 24) | rgb);
            }
        }
        // Светящийся астральный подиум и мягкий луч под ногами
        int podCx = this.leftX + this.leftW / 2;
        int podY = this.leftY + this.leftH - 64;
        fillVerticalGradient(gui, podCx - 30, podY - 46, 60, 46, 0x006BE7FF, 0x268BE9FD, 8);
        gui.fill(podCx - 50, podY + 2, podCx + 50, podY + 6, 0x336BE7FF);
        gui.fill(podCx - 36, podY + 1, podCx + 36, podY + 5, 0x5AB388FF);
        gui.fill(podCx - 22, podY + 2, podCx + 22, podY + 3, 0xAAFFE680);
    }

    private void renderPlayerPreview(GuiGraphicsExtractor gui) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int previewTop = this.leftY + 6;
        int previewBottom = this.leftY + this.leftH - 58;
        int previewLeft = this.leftX + 6;
        int previewRight = this.leftX + this.leftW - 6;

        EntityRenderState renderState = mc.getEntityRenderDispatcher().extractEntity(mc.player, 1.0F);
        renderState.lightCoords = 15728880;
        renderState.shadowPieces.clear();

        // Фиксируем тело и голову ровно вперёд, чтобы игрок никогда не смотрел в пол
        if (renderState instanceof LivingEntityRenderState livingState) {
            livingState.bodyRot = 180.0F;
            livingState.yRot = 0.0F;
            livingState.xRot = 0.0F;
        }

        PlayerCosmeticComponent comp = getLocalComponent();
        if (comp != null && comp.isHideArmorHelmetVisual() && renderState instanceof HumanoidRenderState humanoidState) {
            humanoidState.headEquipment = ItemStack.EMPTY;
        }

        Quaternionf rotation = new Quaternionf()
                .rotateZ((float) Math.PI)
                .rotateX((float) Math.toRadians(this.previewPitch))
                .rotateY((float) Math.toRadians(this.previewYaw))
                .rotateZ((float) Math.toRadians(this.previewRoll));
        // Вращаем вокруг центра тела игрока (примерно по поясу/груди), а не вокруг ног
        float centerY = mc.player.getBbHeight() * 0.5F;
        Vector3f rotatedCenter = rotation.transform(new Vector3f(0.0F, centerY, 0.0F));
        Vector3f translation = new Vector3f(-rotatedCenter.x, 0.08F - rotatedCenter.y, -rotatedCenter.z);

        gui.entity(renderState, this.previewScale, translation, rotation, null, previewLeft, previewTop, previewRight, previewBottom);
    }

    private void renderCosmeticGrid(GuiGraphicsExtractor gui) {
        this.renderedCards.clear();
        PlayerCosmeticComponent comp = getLocalComponent();
        List<CosmeticDefinition> items = getFilteredDefinitions(comp);

        if (items.isEmpty()) {
            gui.centeredText(this.font, Component.literal("В этом слоте пока нет предметов"),
                    this.gridX + this.gridW / 2, this.gridY + this.gridH / 2 - 4, 0xFF8CA6C8);
            return;
        }

        int cols = Math.max(2, (this.gridW - 12) / 86);
        int gap = 6;
        int cardW = (this.gridW - 12 - gap * (cols - 1)) / cols;
        int cardH = 44;

        int rows = (items.size() + cols - 1) / cols;
        int contentH = rows * (cardH + gap) + 8;
        int maxScroll = Math.max(0, contentH - this.gridH);
        this.scrollOffset = Math.max(0, Math.min(this.scrollOffset, maxScroll));

        gui.enableScissor(this.gridX + 1, this.gridY + 1, this.gridX + this.gridW - 1, this.gridY + this.gridH - 1);

        int mouseX = gui.mouseX();
        int mouseY = gui.mouseY();
        long now = System.currentTimeMillis();

        for (int i = 0; i < items.size(); i++) {
            CosmeticDefinition def = items.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = this.gridX + 6 + col * (cardW + gap);
            int cy = this.gridY + 6 + row * (cardH + gap) - this.scrollOffset;

            if (cy + cardH < this.gridY || cy > this.gridY + this.gridH) {
                continue;
            }

            CardBounds bounds = new CardBounds(cx, cy, cardW, cardH, def);
            this.renderedCards.add(bounds);

            boolean unlocked = comp != null && comp.isUnlocked(def.id());
            boolean selected = def.id().equals(this.selectedCosmeticId);
            boolean equipped = comp != null && comp.getEquipped(def.slot()) != null
                    && comp.getEquipped(def.slot()).id().equals(def.id());
            boolean hovered = isInGridViewport(mouseX, mouseY) && bounds.contains(mouseX, mouseY);

            int bgTop = selected ? 0xE6283E6B : (hovered ? 0xE01E3054 : (unlocked ? 0xD614223D : 0xCC0D1322));
            int bgBot = selected ? 0xEC1A2A4D : (hovered ? 0xE613203B : (unlocked ? 0xDC0E172B : 0xD4080C17));
            fillVerticalGradient(gui, cx, cy, cardW, cardH, bgTop, bgBot, 4);

            // Рамка и верхняя цветная полоса редкости (у Эфира — мягкий перелив)
            int borderColor = def.rarity().getColorArgb();
            if (def.rarity().hasAnimatedBorder()) {
                double pulse = (Math.sin(now * 0.005 + i) + 1.0) * 0.5;
                int r = (int) (185 + 65 * pulse);
                int g = (int) (135 + 85 * (1.0 - pulse));
                int b = 255;
                borderColor = 0xFF000000 | (r << 16) | (g << 8) | b;
            } else if (!unlocked) {
                borderColor = darkenArgb(borderColor, 0.45f);
            }
            int tintRgb = borderColor & 0xFFFFFF;
            gui.fill(cx + 1, cy + 1, cx + cardW - 1, cy + 3, (unlocked ? 0xCC000000 : 0x55000000) | tintRgb);
            if (equipped) {
                gui.fill(cx + 1, cy + cardH - 13, cx + cardW - 1, cy + cardH - 1, 0x2E72E0B5);
            }
            gui.outline(cx, cy, cardW, cardH, borderColor);
            if (selected) {
                gui.outline(cx + 1, cy + 1, cardW - 2, cardH - 2, 0xFFFFF2B2);
            }

            // Название предмета (с аккуратной обрезкой и многоточием, не налезая на ❄)
            String name = Component.translatable(def.displayNameKey()).getString();
            int maxTitleWidth = def.isSeasonal() ? (cardW - 22) : (cardW - 10);
            String clipped = clipWithEllipsis(name, maxTitleWidth);
            int textColor = unlocked ? 0xFFF2F7FF : 0xFF7D8796;
            gui.text(this.font, clipped, cx + 5, cy + 6, textColor);

            // Редкость
            String rarityText = Component.translatable(def.rarity().getTranslationKey()).getString();
            gui.text(this.font, clipWithEllipsis(rarityText, cardW - 10), cx + 5, cy + 19, def.rarity().getColorArgb());

            // Статус снизу
            if (equipped) {
                gui.text(this.font, "✓ Надето", cx + 5, cy + 31, 0xFF72E0B5);
            } else if (!unlocked) {
                gui.text(this.font, "🔒 Закрыто", cx + 5, cy + 31, 0xFF8C96A6);
            } else {
                gui.text(this.font, "Открыто", cx + 5, cy + 31, 0xFF9EB5D1);
            }

            // Значок снежинки ❄ в правом верхнем углу для сезонных предметов
            if (def.isSeasonal()) {
                gui.text(this.font, "❄", cx + cardW - 11, cy + 5, 0xFF9BE7FF);
            }
        }

        gui.disableScissor();
    }

    private void renderBottomVariantBar(GuiGraphicsExtractor gui, long now) {
        this.renderedSwatches.clear();
        CosmeticDefinition selDef = CosmeticRegistry.get(this.selectedCosmeticId);
        int barY = this.gridY + this.gridH + 6;
        int barH = this.panelY + this.panelH - 6 - barY;
        fillVerticalGradient(gui, this.gridX, barY, this.gridW, barH, 0xDD111C36, 0xE60A1021, 5);
        gui.outline(this.gridX, barY, this.gridW, barH, 0xFF3E6394);
        drawCornerAccents(gui, this.gridX, barY, this.gridW, barH, 0xFF6BE7FF, 0xFFB388FF);

        if (selDef == null) {
            gui.text(this.font, clipWithEllipsis("Выберите предмет справа для просмотра и расцветок", this.gridW - 170), this.gridX + 8, barY + 14, 0xFF96B0D1);
            return;
        }

        PlayerCosmeticComponent comp = getLocalComponent();
        String selTitle = clipWithEllipsis(Component.translatable(selDef.displayNameKey()).getString(), this.gridW - 170);
        gui.text(this.font, selTitle, this.gridX + 8, barY + 5, selDef.rarity().getColorArgb());

        List<CosmeticVariant> variants = selDef.variants();
        if (!variants.isEmpty()) {
            int sx = this.gridX + 8;
            int sy = barY + 19;
            int size = 14;
            for (CosmeticVariant v : variants) {
                if (sx + size > this.gridX + this.gridW - 165) break;
                boolean vUnlocked = comp != null && comp.isVariantUnlocked(selDef, v.id());
                boolean vSelected = v.id().equals(this.selectedVariantId)
                        || (this.selectedVariantId == null && v.id().equals(selDef.defaultVariantId()));

                gui.fill(sx, sy, sx + size, sy + size, v.previewArgb());
                gui.outline(sx, sy, size, size, vSelected ? 0xFFFFF2B2 : (vUnlocked ? 0xFF5A79A6 : 0xFF2A2E38));
                if (!vUnlocked) {
                    gui.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, 0x88000000);
                }
                this.renderedSwatches.add(new VariantSwatch(sx, sy, size, v, vUnlocked));
                sx += size + 5;
            }
        }
    }

    private void renderHoveredTooltip(GuiGraphicsExtractor gui) {
        int mx = gui.mouseX();
        int my = gui.mouseY();
        PlayerCosmeticComponent comp = getLocalComponent();

        if (isInGridViewport(mx, my)) {
            for (CardBounds card : this.renderedCards) {
                if (card.contains(mx, my)) {
                    CosmeticDefinition def = card.def();
                    boolean unlocked = comp != null && comp.isUnlocked(def.id());
                    List<Component> lines = new ArrayList<>();
                    lines.add(Component.translatable(def.displayNameKey()).withColor(def.rarity().getColorRgb()));
                    lines.add(Component.translatable(def.rarity().getTranslationKey()).withColor(def.rarity().getColorRgb()));
                    String loreText = translateOrNull(def.loreKey());
                    if (loreText != null) {
                        for (String wrapped : wrapText(loreText, 190)) {
                            lines.add(Component.literal(wrapped).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                        }
                    }
                    if (!unlocked) {
                        lines.add(Component.empty());
                        String hintTranslated = translateOrNull(def.obtainHintKey());
                        String hintText = hintTranslated != null ? hintTranslated : def.obtainHintKey();
                        List<String> hintLines = wrapText("Где получить: " + hintText, 190);
                        for (int h = 0; h < hintLines.size(); h++) {
                            if (h == 0 && hintLines.get(0).startsWith("Где получить: ")) {
                                lines.add(Component.literal("Где получить: ").withStyle(ChatFormatting.YELLOW)
                                        .append(Component.literal(hintLines.get(0).substring("Где получить: ".length())).withStyle(ChatFormatting.WHITE)));
                            } else {
                                lines.add(Component.literal(hintLines.get(h)).withStyle(ChatFormatting.WHITE));
                            }
                        }
                    } else if (def.seasonLock() != null && !def.seasonLock().isBlank()) {
                        lines.add(Component.literal("Сезон: " + formatSeasonLock(def.seasonLock())).withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                    gui.setComponentTooltipForNextFrame(this.font, lines, mx, my);
                    return;
                }
            }
        }

        for (VariantSwatch swatch : this.renderedSwatches) {
            if (swatch.contains(mx, my)) {
                List<Component> lines = new ArrayList<>();
                String varTranslated = translateOrNull(swatch.variant().nameKey());
                String varLabel = varTranslated != null ? varTranslated : formatVariantFallback(swatch.variant().id());
                lines.add(Component.literal(varLabel).withStyle(ChatFormatting.WHITE));
                if (!swatch.unlocked()) {
                    lines.add(Component.literal("Расцветка закрыта").withStyle(ChatFormatting.RED));
                }
                gui.setComponentTooltipForNextFrame(this.font, lines, mx, my);
                return;
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();

        // Вращение 3D-превью игрока во всех плоскостях + двойной клик для сброса угла
        if (isInPreviewViewport(mx, my)) {
            if (doubleClick) {
                this.previewYaw = 25.0f;
                this.previewPitch = 0.0f;
                this.previewRoll = 0.0f;
                this.previewScale = 52.0f;
                this.draggingPreviewButton = -1;
                return true;
            }
            this.draggingPreviewButton = event.button();
            return true;
        }

        // Клик по карточке косметики (только внутри видимой области сетки)
        if (isInGridViewport(mx, my)) {
            for (CardBounds card : this.renderedCards) {
                if (card.contains(mx, my)) {
                    this.selectedCosmeticId = card.def().id();
                    PlayerCosmeticComponent comp = getLocalComponent();
                    EquippedCosmetic eq = comp != null ? comp.getEquipped(card.def().slot()) : null;
                    if (eq != null && eq.id().equals(card.def().id())) {
                        this.selectedVariantId = eq.variantId();
                    } else {
                        this.selectedVariantId = card.def().defaultVariantId();
                    }
                    this.rebuildWidgets();
                    return true;
                }
            }
        }

        // Клик по кружку расцветки
        for (VariantSwatch swatch : this.renderedSwatches) {
            if (swatch.contains(mx, my) && swatch.unlocked()) {
                this.selectedVariantId = swatch.variant().id();
                // Если предмет уже надет — сразу обновляем расцветку на сервере
                PlayerCosmeticComponent comp = getLocalComponent();
                CosmeticDefinition selDef = CosmeticRegistry.get(this.selectedCosmeticId);
                if (selDef != null && comp != null && comp.getEquipped(selDef.slot()) != null
                        && comp.getEquipped(selDef.slot()).id().equals(selDef.id())) {
                    ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(
                            selDef.slot().getId(), selDef.id().toString(), this.selectedVariantId));
                }
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingPreviewButton >= 0) {
            if (this.draggingPreviewButton == 1) {
                // ПКМ — вращение в третьей плоскости (roll) + наклон
                this.previewRoll += (float) dragX * 1.3f;
                this.previewPitch += (float) dragY * 1.1f;
            } else {
                // ЛКМ — свободное 360° вращение по горизонтали (yaw) и вертикали (pitch)
                this.previewYaw += (float) dragX * 1.4f;
                this.previewPitch += (float) dragY * 1.2f;
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.draggingPreviewButton = -1;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isInPreviewViewport(mouseX, mouseY)) {
            this.previewScale = Math.max(36.0F, Math.min(76.0F, this.previewScale + (float) verticalAmount * 4.0F));
            return true;
        }
        if (mouseX >= this.gridX && mouseX < this.gridX + this.gridW && mouseY >= this.gridY && mouseY < this.gridY + this.gridH) {
            this.scrollOffset = Math.max(0, this.scrollOffset - (int) (verticalAmount * 22));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean isInPreviewViewport(double mx, double my) {
        return mx >= this.leftX && mx < this.leftX + this.leftW
                && my >= this.leftY && my < this.leftY + this.leftH - 50;
    }

    private List<CosmeticDefinition> getFilteredDefinitions(PlayerCosmeticComponent comp) {
        List<CosmeticDefinition> out = new ArrayList<>();
        for (CosmeticDefinition def : CosmeticRegistry.getBySlot(this.selectedSlot)) {
            boolean matches = switch (this.filter) {
                case ALL -> true;
                case BASE -> "base".equalsIgnoreCase(def.collection());
                case WINTER -> "winter_2026".equalsIgnoreCase(def.collection());
                case VETERAN -> "veteran".equalsIgnoreCase(def.collection());
                case UNLOCKED -> comp != null && comp.isUnlocked(def.id());
            };
            if (matches) {
                out.add(def);
            }
        }
        return out;
    }

    private static PlayerCosmeticComponent getLocalComponent() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return ModComponents.PLAYER_COSMETICS.get(mc.player);
    }

    private boolean isInGridViewport(double mx, double my) {
        return mx >= this.gridX + 1 && mx < this.gridX + this.gridW - 1
                && my >= this.gridY + 1 && my < this.gridY + this.gridH - 1;
    }

    private String clipWithEllipsis(String text, int maxWidth) {
        if (text == null || maxWidth <= 0) return "";
        if (this.font.width(text) <= maxWidth) return text;
        int ellipsisW = this.font.width("…");
        if (maxWidth <= ellipsisW) return "";
        return this.font.plainSubstrByWidth(text, maxWidth - ellipsisW).stripTrailing() + "…";
    }

    private List<String> wrapText(String text, int maxWidth) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) return out;
        String[] words = text.trim().split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            if (cur.isEmpty()) {
                cur.append(w);
            } else if (this.font.width(cur + " " + w) <= maxWidth) {
                cur.append(' ').append(w);
            } else {
                out.add(cur.toString());
                cur.setLength(0);
                cur.append(w);
            }
        }
        if (!cur.isEmpty()) {
            out.add(cur.toString());
        }
        return out;
    }

    private static String formatSeasonLock(String lock) {
        return switch (lock) {
            case "winter_2026" -> "Зима 2026";
            case "winter_2026_exclusive" -> "Эксклюзив зимы 2026";
            default -> lock.replace('_', ' ');
        };
    }

    private static String translateOrNull(String key) {
        if (key == null || key.isBlank()) return null;
        String value = Component.translatable(key).getString();
        return value.equals(key) ? null : value;
    }

    private static String formatVariantFallback(String variantId) {
        if (variantId == null || variantId.isBlank()) return "Стандартный";
        String cleaned = variantId.replace('_', ' ');
        return Character.toUpperCase(cleaned.charAt(0)) + cleaned.substring(1);
    }

    private static int darkenArgb(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >>> 16) & 0xFF) * factor);
        int g = (int) (((argb >>> 8) & 0xFF) * factor);
        int b = (int) ((argb & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Стилизованная астральная кнопка в едином дизайне гардероба NoctoAstral.
     */
    private final class AstralButton extends Button.Plain {
        private AstralButtonStyle style;
        private boolean selected;

        AstralButton(int x, int y, int width, int height, Component message,
                     AstralButtonStyle style, boolean selected, OnPress onPress) {
            super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
            this.style = style;
            this.selected = selected;
        }

        void setButtonStyle(AstralButtonStyle style) {
            this.style = style;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor gui) {
            int bx = this.getX();
            int by = this.getY();
            int bw = this.getWidth();
            int bh = this.getHeight();
            boolean hovered = this.active && (this.isHovered() || this.isFocused());

            int topBg;
            int botBg;
            int border;
            int sheen;
            int accentBar = 0;
            int textColor;

            if (!this.active) {
                topBg = 0xCC121724;
                botBg = 0xD40C101B;
                border = 0xFF283247;
                sheen = 0x18FFFFFF;
                textColor = 0xFF6B778F;
            } else {
                switch (this.style) {
                    case TAB -> {
                        if (this.selected) {
                            topBg = 0xEE264778;
                            botBg = 0xF2182B52;
                            border = 0xFF7BE8FF;
                            sheen = 0x44A8F0FF;
                            accentBar = 0xFF8BE9FD;
                            textColor = 0xFFFFF6D1;
                        } else if (hovered) {
                            topBg = 0xE61E345C;
                            botBg = 0xEC13213D;
                            border = 0xFF68A7E0;
                            sheen = 0x309BE8FF;
                            textColor = 0xFFEAF6FF;
                        } else {
                            topBg = 0xD814213B;
                            botBg = 0xE00D1629;
                            border = 0xFF334C73;
                            sheen = 0x1AFFFFFF;
                            textColor = 0xFFAEC5E6;
                        }
                    }
                    case FILTER -> {
                        if (this.selected) {
                            topBg = 0xEC322963;
                            botBg = 0xF01F1A45;
                            border = 0xFFC59BFF;
                            sheen = 0x3CE0C4FF;
                            accentBar = 0xFFD4A5FF;
                            textColor = 0xFFF7ECFF;
                        } else if (hovered) {
                            topBg = 0xE4212B52;
                            botBg = 0xEA141D38;
                            border = 0xFF7298D4;
                            sheen = 0x28FFFFFF;
                            textColor = 0xFFE6F0FF;
                        } else {
                            topBg = 0xD4121B33;
                            botBg = 0xDC0C1324;
                            border = 0xFF2E4366;
                            sheen = 0x16FFFFFF;
                            textColor = 0xFF9AB4D6;
                        }
                    }
                    case PRIMARY -> {
                        if (hovered) {
                            topBg = 0xF21D6B68;
                            botBg = 0xF511424A;
                            border = 0xFF7CFFD4;
                            sheen = 0x489CFFE0;
                            accentBar = 0xFF62F5C8;
                            textColor = 0xFFFFFFFF;
                        } else {
                            topBg = 0xEB155459;
                            botBg = 0xF00E3642;
                            border = 0xFF4CC9B0;
                            sheen = 0x307CFFD4;
                            accentBar = 0xFF4CC9B0;
                            textColor = 0xFFE6FFF8;
                        }
                    }
                    case DANGER -> {
                        if (hovered) {
                            topBg = 0xF05E223D;
                            botBg = 0xF43D152B;
                            border = 0xFFFF85A8;
                            sheen = 0x3EFFA8C4;
                            accentBar = 0xFFFF7FA8;
                            textColor = 0xFFFFF0F5;
                        } else {
                            topBg = 0xE6421A30;
                            botBg = 0xEC2B1121;
                            border = 0xFFA64B6D;
                            sheen = 0x24FF9EC2;
                            textColor = 0xFFF2C9D8;
                        }
                    }
                    default -> { // ACTION
                        if (this.selected) {
                            topBg = 0xEB1D3C63;
                            botBg = 0xF0122745;
                            border = 0xFF6BE7FF;
                            sheen = 0x369BE8FF;
                            accentBar = 0xFF6BE7FF;
                            textColor = 0xFFF0FAFF;
                        } else if (hovered) {
                            topBg = 0xEA203459;
                            botBg = 0xEF14223D;
                            border = 0xFF7CC2F5;
                            sheen = 0x32B8E4FF;
                            textColor = 0xFFFFFFFF;
                        } else {
                            topBg = 0xDC15233D;
                            botBg = 0xE40E182B;
                            border = 0xFF3E5C8A;
                            sheen = 0x1EFFFFFF;
                            textColor = 0xFFD2E4FA;
                        }
                    }
                }
            }

            fillVerticalGradient(gui, bx, by, bw, bh, topBg, botBg, 4);
            gui.fill(bx + 1, by + 1, bx + bw - 1, by + 2, sheen);
            if (accentBar != 0) {
                gui.fill(bx + 2, by + bh - 2, bx + bw - 2, by + bh - 1, accentBar);
            }
            gui.outline(bx, by, bw, bh, border);
            if (hovered || this.selected) {
                // Угловые светящиеся точки
                gui.fill(bx, by, bx + 2, by + 1, 0xFFFFFFFF);
                gui.fill(bx + bw - 2, by, bx + bw, by + 1, 0xFFFFFFFF);
            }

            int textY = by + (bh - 8) / 2;
            String raw = this.getMessage().getString();
            if (WardrobeScreen.this.font.width(raw) > bw - 6) {
                String clipped = clipWithEllipsis(raw, bw - 6);
                gui.centeredText(WardrobeScreen.this.font, Component.literal(clipped), bx + bw / 2, textY, textColor);
            } else {
                gui.centeredText(WardrobeScreen.this.font, this.getMessage(), bx + bw / 2, textY, textColor);
            }
        }
    }
}
