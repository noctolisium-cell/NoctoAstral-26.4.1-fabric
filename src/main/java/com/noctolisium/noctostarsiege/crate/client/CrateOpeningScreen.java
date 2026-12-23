package com.noctolisium.noctostarsiege.crate.client;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticRarity;
import com.noctolisium.noctostarsiege.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctostarsiege.crate.CrateConfig;
import com.noctolisium.noctostarsiege.crate.CrateNetworking;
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
 * Экран открытия сундука-монумента (Модуль 06):
 * - Состояние 1: Предпросмотр (ключи, шкалы гаранта, сетка наград, выбор режима Лента/Орбита и «Быстро»)
 * - Состояние 2: Анимация прокрутки (Режим A — Горизонтальная лента easeOutQuart; Режим B — Звёздная орбита)
 * - Состояние 3: Экран получения награды («Надеть сразу», «Открыть ещё»)
 */
public class CrateOpeningScreen extends Screen {
    private enum Phase { PREVIEW, SPINNING, RESULT }

    private static CrateOpeningScreen activeInstance = null;

    private final BlockPos pos;
    private final String crateId;
    private final CrateConfig config;

    private Phase phase = Phase.PREVIEW;
    private boolean fastMode = false;
    private boolean starOrbitMode = false;

    private long spinStartMs = 0L;
    private static final long SPIN_DURATION_MS = 3800L;
    private int lastTickCardIdx = -1;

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
        this.panelW = Math.min(480, this.width - 20);
        this.panelH = Math.min(290, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        if (phase == Phase.PREVIEW) {
            int bx = panelX + 14;
            int by = panelY + panelH - 94;
            addRenderableWidget(Button.builder(Component.literal("✦ Открыть (1 ключ)"), b -> {
                ClientPlayNetworking.send(new CrateNetworking.RequestOpenCrateC2S(pos, crateId));
            }).bounds(bx, by, 146, 22).build());

            addRenderableWidget(Button.builder(Component.literal(fastMode ? "Быстро: ВКЛ" : "Быстро: ВЫКЛ"), b -> {
                fastMode = !fastMode;
                rebuildWidgets();
            }).bounds(bx, by + 26, 146, 20).build());

            addRenderableWidget(Button.builder(Component.literal(starOrbitMode ? "Стиль: Звёздная орбита" : "Стиль: Лента"), b -> {
                starOrbitMode = !starOrbitMode;
                rebuildWidgets();
            }).bounds(bx, by + 50, 146, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                    .bounds(panelX + panelW - 84, panelY + 8, 74, 18).build());
        } else if (phase == Phase.RESULT) {
            int cx = panelX + panelW / 2;
            int by = panelY + panelH - 36;
            addRenderableWidget(Button.builder(Component.literal("Надеть сразу"), b -> {
                if (wonId != null) {
                    CosmeticDefinition def = CosmeticRegistry.get(wonId);
                    String slotId = def != null ? def.slot().getId() : "";
                    String varId = def != null ? def.defaultVariantId() : "default";
                    ClientPlayNetworking.send(new CosmeticNetworking.EquipCosmeticPayload(slotId, wonId.toString(), varId));
                }
                onClose();
            }).bounds(cx - 135, by, 110, 22).build());

            addRenderableWidget(Button.builder(Component.literal("Открыть ещё"), b -> {
                phase = Phase.PREVIEW;
                ClientPlayNetworking.send(new CrateNetworking.RequestOpenCrateC2S(pos, crateId));
                rebuildWidgets();
            }).bounds(cx - 15, by, 95, 22).build());

            addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                    .bounds(cx + 88, by, 70, 22).build());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        // Тёмно-синий звёздный фон
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE60B1324);
        drawBorder(g, panelX, panelY, panelW, panelH, 0xFF3E6BB8);

        g.text(this.font, Component.literal("✦ " + config.displayName()), panelX + 14, panelY + 12, 0xFFE6F4FF, true);

        if (phase == Phase.PREVIEW) {
            renderPreview(g);
        } else if (phase == Phase.SPINNING) {
            renderSpinning(g);
        } else if (phase == Phase.RESULT) {
            renderResult(g);
        }

        super.extractRenderState(g);
    }

    private void renderPreview(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int keys = 0, pRare = 0, pEpic = 0;
        PlayerCosmeticComponent comp = null;
        if (mc.player != null) {
            comp = ModComponents.PLAYER_COSMETICS.get(mc.player);
            keys = comp.getKeys(config.keyType());
            pRare = comp.getPityRare(crateId);
            pEpic = comp.getPityEpic(crateId);
        }

        int lx = panelX + 14;
        int ly = panelY + 38;
        g.fill(lx - 4, ly - 4, lx + 150, panelY + panelH - 12, 0x88101C36);

        g.text(this.font, Component.literal("Ключей (" + config.keyType() + "): §e" + keys), lx, ly, 0xFFFFFFFF, false);
        g.text(this.font, Component.literal("Гарант редкого: " + pRare + " / " + config.pityRareEvery()), lx, ly + 18, 0xFF5CE1E6, false);
        drawProgressBar(g, lx, ly + 30, 142, 6, (float) pRare / config.pityRareEvery(), 0xFF5CE1E6);

        g.text(this.font, Component.literal("Гарант высшего: " + pEpic + " / " + config.pityEpicEvery()), lx, ly + 44, 0xFFD4A5FF, false);
        drawProgressBar(g, lx, ly + 56, 142, 6, (float) pEpic / config.pityEpicEvery(), 0xFFD4A5FF);

        // Правая часть: сетка возможных наград
        int rx = panelX + 174;
        int ry = panelY + 38;
        g.text(this.font, Component.literal("Возможные награды (без повторок):"), rx, ry - 2, 0xFFB8D4F8, false);

        List<CosmeticDefinition> pool = new ArrayList<>();
        for (CosmeticDefinition d : CosmeticRegistry.getAll()) {
            if (d.slot().isRendered3D() && config.collection().equalsIgnoreCase(d.collection())) {
                pool.add(d);
            }
        }

        int colW = 142;
        int rowH = 16;
        int maxRows = (panelH - 64) / rowH;
        for (int i = 0; i < Math.min(pool.size(), maxRows * 2); i++) {
            CosmeticDefinition d = pool.get(i);
            int col = i / maxRows;
            int row = i % maxRows;
            int cx = rx + col * (colW + 6);
            int cy = ry + 12 + row * rowH;
            boolean owned = comp != null && comp.isUnlocked(d.id());
            g.fill(cx, cy, cx + colW, cy + rowH - 2, owned ? 0x661E3A2F : 0x5514223E);
            drawBorder(g, cx, cy, colW, rowH - 2, d.rarity().getColorArgb());
            String prefix = owned ? "§a✓ " : "";
            String title = Component.translatable(d.displayNameKey()).getString();
            if (title.length() > 17) title = title.substring(0, 16) + "…";
            g.text(this.font, Component.literal(prefix + title), cx + 4, cy + 3, d.rarity().getColorArgb(), false);
        }
    }

    private void renderSpinning(GuiGraphicsExtractor g) {
        long elapsed = System.currentTimeMillis() - spinStartMs;
        double t = Math.min(1.0, (double) elapsed / SPIN_DURATION_MS);
        double eased = 1.0 - Math.pow(1.0 - t, 4.0); // easeOutQuart

        if (t >= 1.0) {
            phase = Phase.RESULT;
            playWinSound();
            rebuildWidgets();
            return;
        }

        int cx = panelX + panelW / 2;
        int cy = panelY + panelH / 2;

        if (!starOrbitMode) {
            // Режим A: Горизонтальная лента
            int cardW = 86;
            int cardH = 68;
            int gap = 8;
            double targetOffset = 30.0 * (cardW + gap);
            double curOffset = eased * targetOffset;

            int currentIdx = (int) Math.floor(curOffset / (cardW + gap));
            if (currentIdx != lastTickCardIdx) {
                lastTickCardIdx = currentIdx;
                playTickSound((float) (0.85 + 0.5 * t));
            }

            for (int i = 0; i < stripIds.size(); i++) {
                int x = (int) (cx - cardW / 2 + i * (cardW + gap) - curOffset);
                if (x + cardW < panelX + 12 || x > panelX + panelW - 12) continue;
                CosmeticDefinition def = CosmeticRegistry.get(stripIds.get(i));
                int color = def != null ? def.rarity().getColorArgb() : 0xFFAAAAAA;
                g.fill(x, cy - cardH / 2, x + cardW, cy + cardH / 2, 0xCC121E38);
                drawBorder(g, x, cy - cardH / 2, cardW, cardH, color);
                String name = def != null ? Component.translatable(def.displayNameKey()).getString() : stripIds.get(i).getPath();
                if (name.length() > 12) name = name.substring(0, 11) + "…";
                g.text(this.font, Component.literal(name), x + 5, cy - 4, color, false);
            }
            // Центральный золотой указатель
            g.fill(cx - 1, cy - cardH / 2 - 10, cx + 1, cy + cardH / 2 + 10, 0xFFFFD76A);
        } else {
            // Режим B: Звёздная орбита (8 карточек сужаются к центру)
            double radius = (1.0 - eased) * 95.0;
            double spinAngle = eased * Math.PI * 8.0;
            int stepIdx = (int) (spinAngle / 0.8);
            if (stepIdx != lastTickCardIdx) {
                lastTickCardIdx = stepIdx;
                playTickSound((float) (0.9 + 0.6 * t));
            }
            for (int i = 0; i < 8; i++) {
                double a = spinAngle + i * (Math.PI * 0.25);
                int ox = (int) (cx + Math.cos(a) * radius);
                int oy = (int) (cy + Math.sin(a) * radius * 0.65);
                Identifier id = (i == 0 && wonId != null) ? wonId : stripIds.get(Math.min(i * 4, Math.max(0, stripIds.size() - 1)));
                CosmeticDefinition def = CosmeticRegistry.get(id);
                int color = def != null ? def.rarity().getColorArgb() : 0xFF5CE1E6;
                g.fill(ox - 24, oy - 14, ox + 24, oy + 14, 0xCC142240);
                drawBorder(g, ox - 24, oy - 14, 48, 28, color);
                g.text(this.font, Component.literal("✦"), ox - 3, oy - 4, color, true);
            }
            g.text(this.font, Component.literal("★"), cx - 4, cy - 4, 0xFFFFD76A, true);
        }
    }

    private void renderResult(GuiGraphicsExtractor g) {
        int cx = panelX + panelW / 2;
        int cy = panelY + panelH / 2 - 16;
        int col = wonRarity.getColorArgb();

        g.fill(cx - 140, cy - 58, cx + 140, cy + 54, 0xCC101D38);
        drawBorder(g, cx - 140, cy - 58, 280, 112, col);

        CosmeticDefinition def = CosmeticRegistry.get(wonId);
        Component itemName = def != null ? Component.translatable(def.displayNameKey()) : Component.literal(String.valueOf(wonId));
        Component rarityName = Component.translatable(wonRarity.getTranslationKey());

        g.text(this.font, Component.literal("✦ ВЫ ПОЛУЧИЛИ ✦"), cx - 46, cy - 44, 0xFFFFD76A, true);
        g.text(this.font, itemName, cx - this.font.width(itemName) / 2, cy - 18, col, true);
        g.text(this.font, rarityName, cx - this.font.width(rarityName) / 2, cy - 2, col, false);

        if (wonRarity == CosmeticRarity.WINTER_EFIR) {
            Component excl = Component.literal("★ Лимитированный трофей Зимы 2026");
            g.text(this.font, excl, cx - this.font.width(excl) / 2, cy + 16, 0xFFFFD76A, false);
        }
        if (bonusSummary != null && !bonusSummary.isBlank()) {
            Component bonusComp = Component.literal(bonusSummary);
            g.text(this.font, bonusComp, cx - this.font.width(bonusComp) / 2, cy + 32, 0xFF9BE7FF, false);
        }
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

    private static void drawProgressBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float ratio, int color) {
        g.fill(x, y, x + w, y + h, 0xFF1A2844);
        int fillW = (int) (w * Math.max(0f, Math.min(1f, ratio)));
        if (fillW > 0) g.fill(x, y, x + fillW, y + h, color);
    }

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
