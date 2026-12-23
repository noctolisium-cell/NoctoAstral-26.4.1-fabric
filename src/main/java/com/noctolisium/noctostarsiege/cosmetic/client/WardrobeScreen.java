package com.noctolisium.noctostarsiege.cosmetic.client;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.CosmeticVariant;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Экран гардероба NoctoStarSiege (открывается клавишей K или командой /wardrobe).
 * - Слева: 3D-превью игрока с drag-to-rotate, кнопка «Сбросить всё», тумблер «Скрыть броню головы».
 * - Сверху: вкладки по CosmeticSlot + фильтры коллекций.
 * - Справа: сетка карточек с HEX-рамками редкости, значком ❄ у сезонных, переливом Эфира,
 *   кружками расцветок и кнопкой «Надеть / Снять».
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

    private CosmeticSlot selectedSlot = CosmeticSlot.HEAD;
    private CollectionFilter filter = CollectionFilter.ALL;
    private Identifier selectedCosmeticId = null;
    private String selectedVariantId = null;

    private float previewYaw = 25.0f;
    private boolean draggingPreview = false;
    private int scrollOffset = 0;

    private int panelX, panelY, panelW, panelH;
    private int leftX, leftY, leftW, leftH;
    private int gridX, gridY, gridW, gridH;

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

        // Верхняя строка: вкладки слотов (11 слотов)
        CosmeticSlot[] slots = CosmeticSlot.values();
        int slotRowY = this.panelY + 18;
        int slotGap = 2;
        int totalSlotW = this.panelW - 20;
        int slotW = (totalSlotW - slotGap * (slots.length - 1)) / slots.length;
        int sx = this.panelX + 10;
        for (CosmeticSlot slot : slots) {
            boolean active = slot == this.selectedSlot;
            String label = active ? ("[" + slot.getShortLabel() + "]") : slot.getShortLabel();
            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                this.selectedSlot = slot;
                this.selectedCosmeticId = null;
                this.selectedVariantId = null;
                this.scrollOffset = 0;
                this.rebuildWidgets();
            }).bounds(sx, slotRowY, slotW, 16).build());
            sx += slotW + slotGap;
        }

        // Вторая строка: фильтры коллекций
        CollectionFilter[] filters = CollectionFilter.values();
        int filterY = this.panelY + 37;
        int filterGap = 4;
        int filterW = (this.gridW - filterGap * (filters.length - 1)) / filters.length;
        int fx = this.gridX;
        for (CollectionFilter f : filters) {
            String label = (f == this.filter) ? ("• " + f.label) : f.label;
            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                this.filter = f;
                this.scrollOffset = 0;
                this.rebuildWidgets();
            }).bounds(fx, filterY, filterW, 15).build());
            fx += filterW + filterGap;
        }

        // Левая панель: кнопки под 3D-превью
        PlayerCosmeticComponent comp = getLocalComponent();
        boolean hideHelmet = comp != null && comp.isHideArmorHelmetVisual();
        this.addRenderableWidget(Button.builder(
                Component.literal("Шлем: " + (hideHelmet ? "Скрыт" : "Виден")),
                btn -> {
                    ClientPlayNetworking.send(new CosmeticNetworking.WardrobeActionPayload("toggle_hide_helmet"));
                    if (comp != null) {
                        comp.setHideArmorHelmetVisual(!hideHelmet);
                    }
                    this.rebuildWidgets();
                }
        ).bounds(this.leftX + 4, this.leftY + this.leftH - 42, this.leftW - 8, 18).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Сбросить всё"),
                btn -> {
                    ClientPlayNetworking.send(new CosmeticNetworking.WardrobeActionPayload("unequip_all"));
                    this.rebuildWidgets();
                }
        ).bounds(this.leftX + 4, this.leftY + this.leftH - 21, this.leftW - 8, 18).build());

        // Нижняя правая панель: кнопка «Надеть / Снять» и «Закрыть»
        CosmeticDefinition selDef = CosmeticRegistry.get(this.selectedCosmeticId);
        int bottomY = this.panelY + this.panelH - 28;
        boolean canEquip = selDef != null && comp != null && comp.isUnlocked(selDef.id());
        boolean isEquipped = selDef != null && comp != null
                && comp.getEquipped(selDef.slot()) != null
                && comp.getEquipped(selDef.slot()).id().equals(selDef.id());

        String actionLabel = selDef == null
                ? "Выберите предмет"
                : (!canEquip ? "Закрыто" : (isEquipped ? "Снять" : "Надеть"));

        Button equipBtn = Button.builder(Component.literal(actionLabel), btn -> {
            if (selDef == null || !canEquip) return;
            if (isEquipped) {
                ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(selDef.slot().getId(), "", ""));
            } else {
                String varId = this.selectedVariantId != null ? this.selectedVariantId : selDef.defaultVariantId();
                ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(selDef.slot().getId(), selDef.id().toString(), varId));
            }
        }).bounds(this.gridX + this.gridW - 156, bottomY, 92, 20).build();
        equipBtn.active = canEquip;
        this.addRenderableWidget(equipBtn);

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), btn -> this.onClose())
                .bounds(this.gridX + this.gridW - 60, bottomY, 60, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        // Затемнение фона
        gui.fill(0, 0, this.width, this.height, 0xA8070B14);

        // Основная панель
        gui.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, 0xEE101726);
        gui.outline(this.panelX, this.panelY, this.panelW, this.panelH, 0xFF3E5A82);

        // Заголовок
        gui.centeredText(this.font, this.title, this.panelX + this.panelW / 2, this.panelY + 5, 0xFFE6F4FF);

        // Левая панель (3D превью игрока)
        gui.fill(this.leftX, this.leftY, this.leftX + this.leftW, this.leftY + this.leftH, 0xCC0A101C);
        gui.outline(this.leftX, this.leftY, this.leftW, this.leftH, 0xFF2E4361);
        renderPlayerPreview(gui);
        gui.centeredText(this.font, Component.literal("Тяни мышкой ↔"), this.leftX + this.leftW / 2, this.leftY + this.leftH - 54, 0xFF7D93B0);

        // Правая область сетки карточек
        gui.fill(this.gridX, this.gridY, this.gridX + this.gridW, this.gridY + this.gridH, 0xCC0A101C);
        gui.outline(this.gridX, this.gridY, this.gridW, this.gridH, 0xFF2E4361);

        renderCosmeticGrid(gui);
        renderBottomVariantBar(gui);

        super.extractRenderState(gui);

        // Тултипы поверх виджетов
        renderHoveredTooltip(gui);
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

        Quaternionf rotation = new Quaternionf()
                .rotateZ((float) Math.PI)
                .rotateY((float) Math.toRadians(this.previewYaw));
        Vector3f translation = new Vector3f(0.0F, mc.player.getBbHeight() / 2.0F + 0.08F, 0.0F);

        gui.entity(renderState, 52.0F, translation, rotation, null, previewLeft, previewTop, previewRight, previewBottom);
    }

    private void renderCosmeticGrid(GuiGraphicsExtractor gui) {
        this.renderedCards.clear();
        PlayerCosmeticComponent comp = getLocalComponent();
        List<CosmeticDefinition> items = getFilteredDefinitions(comp);

        if (items.isEmpty()) {
            gui.centeredText(this.font, Component.literal("В этом слоте пока нет предметов"),
                    this.gridX + this.gridW / 2, this.gridY + this.gridH / 2 - 4, 0xFF7C8FA6);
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
            boolean hovered = bounds.contains(mouseX, mouseY);

            int bg = selected ? 0xFF1F2D47 : (hovered ? 0xFF172236 : (unlocked ? 0xFF111A2B : 0xFF0C1018));
            gui.fill(cx, cy, cx + cardW, cy + cardH, bg);

            // Рамка в HEX-цвете редкости (у Эфира — мягкий анимированный перелив)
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
            gui.outline(cx, cy, cardW, cardH, borderColor);
            if (selected) {
                gui.outline(cx + 1, cy + 1, cardW - 2, cardH - 2, 0xFFFFFFFF);
            }

            // Название предмета (с обрезкой по ширине карточки)
            String name = Component.translatable(def.displayNameKey()).getString();
            String clipped = this.font.plainSubstrByWidth(name, cardW - 18);
            int textColor = unlocked ? 0xFFF2F7FF : 0xFF7D8796;
            gui.text(this.font, clipped, cx + 5, cy + 6, textColor);

            // Редкость
            String rarityText = Component.translatable(def.rarity().getTranslationKey()).getString();
            gui.text(this.font, this.font.plainSubstrByWidth(rarityText, cardW - 10), cx + 5, cy + 19, def.rarity().getColorArgb());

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
                gui.text(this.font, "❄", cx + cardW - 11, cy + 4, 0xFF9BE7FF);
            }
        }

        gui.disableScissor();
    }

    private void renderBottomVariantBar(GuiGraphicsExtractor gui) {
        this.renderedSwatches.clear();
        CosmeticDefinition selDef = CosmeticRegistry.get(this.selectedCosmeticId);
        int barY = this.gridY + this.gridH + 6;
        gui.fill(this.gridX, barY, this.gridX + this.gridW, this.panelY + this.panelH - 6, 0xCC0A101C);
        gui.outline(this.gridX, barY, this.gridW, this.panelY + this.panelH - 6 - barY, 0xFF2E4361);

        if (selDef == null) {
            gui.text(this.font, "Выберите предмет справа для просмотра и расцветок", this.gridX + 8, barY + 12, 0xFF8CA0BA);
            return;
        }

        PlayerCosmeticComponent comp = getLocalComponent();
        gui.text(this.font, Component.translatable(selDef.displayNameKey()), this.gridX + 8, barY + 5, selDef.rarity().getColorArgb());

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
                gui.outline(sx, sy, size, size, vSelected ? 0xFFFFFFFF : (vUnlocked ? 0xFF455A75 : 0xFF2A2E38));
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

        for (CardBounds card : this.renderedCards) {
            if (card.contains(mx, my)) {
                CosmeticDefinition def = card.def();
                boolean unlocked = comp != null && comp.isUnlocked(def.id());
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable(def.displayNameKey()).withColor(def.rarity().getColorRgb()));
                lines.add(Component.translatable(def.rarity().getTranslationKey()).withColor(def.rarity().getColorRgb()));
                lines.add(Component.translatable(def.loreKey()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                if (!unlocked) {
                    lines.add(Component.empty());
                    lines.add(Component.literal("Где получить: ").withStyle(ChatFormatting.YELLOW)
                            .append(Component.translatable(def.obtainHintKey()).withStyle(ChatFormatting.WHITE)));
                } else if (def.seasonLock() != null && !def.seasonLock().isBlank()) {
                    lines.add(Component.literal("Лимит сезона: " + def.seasonLock()).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                gui.setComponentTooltipForNextFrame(this.font, lines, mx, my);
                return;
            }
        }

        for (VariantSwatch swatch : this.renderedSwatches) {
            if (swatch.contains(mx, my)) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable(swatch.variant().nameKey()).withStyle(ChatFormatting.WHITE));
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

        // Перетаскивание 3D-превью игрока
        if (mx >= this.leftX && mx < this.leftX + this.leftW && my >= this.leftY && my < this.leftY + this.leftH - 50) {
            this.draggingPreview = true;
            return true;
        }

        // Клик по карточке косметики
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
        if (this.draggingPreview) {
            this.previewYaw += (float) dragX * 1.4f;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.draggingPreview = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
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

    private static int darkenArgb(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >>> 16) & 0xFF) * factor);
        int g = (int) (((argb >>> 8) & 0xFF) * factor);
        int b = (int) ((argb & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
