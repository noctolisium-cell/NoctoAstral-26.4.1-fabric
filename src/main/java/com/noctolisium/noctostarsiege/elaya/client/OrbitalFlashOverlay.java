package com.noctolisium.noctostarsiege.elaya.client;

import com.noctolisium.noctostarsiege.elaya.entity.OrbitalStrikeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;

/**
 * Многоступенчатый реалистичный эффект ослепления («флешки») и оглушения/контузии (~9.5 сек):
 * 1) 0..850 мс: полное белое ослепление + тёмный контрастный ожог сетчатки по центру + звон в ушах (tinnitus).
 * 2) 850..3200 мс: медленный спад засветки + центральный остаточный «зайчик» + хроматический сдвиг по краям.
 * 3) 3200..9500 мс: мутная пелена восстановления + пульсирующая тёмная виньетка контузии и глухой стук сердца.
 * Работает через нативный GuiGraphicsExtractor — 100% безопасно для Vulkan и OpenGL.
 */
public final class OrbitalFlashOverlay {
    private static final long HOLD_MS = 850L;
    private static final long FLASH_FADE_MS = 5150L;   // 850..6000 мс — затухание белой засветки
    private static final long TOTAL_STUN_MS = 9500L;   // 9.5 секунд полного восстановления зрения и слуха

    private static volatile long flashStartMs = 0L;
    private static volatile float peakStrength = 0.0f;
    private static volatile long lastHeartbeatMs = 0L;
    private static volatile long lastTinnitusMs = 0L;

    private OrbitalFlashOverlay() {}

    public static void triggerForNearestStrike(double strikeRadius) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) return;

        double minDist = Double.MAX_VALUE;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof OrbitalStrikeEntity strike) {
                double d = Math.hypot(mc.player.getX() - strike.getX(), mc.player.getZ() - strike.getZ());
                if (d < minDist) {
                    minDist = d;
                }
            }
        }
        double fullRange = Math.max(160.0, strikeRadius * 3.2);
        double maxRange = fullRange + 150.0;
        if (minDist > maxRange) return;

        float strength = minDist <= fullRange
                ? 1.0f
                : (float) Math.clamp(1.0 - (minDist - fullRange) / (maxRange - fullRange), 0.0, 1.0);

        if (strength > 0.05f) {
            long now = System.currentTimeMillis();
            peakStrength = Math.max(peakStrength, strength);
            flashStartMs = now;
            lastHeartbeatMs = now;
            lastTinnitusMs = now;

            // Мгновенный высокий звон в ушах (tinnitus) и глухой контузионный удар сердца
            if (mc.getSoundManager() != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.BEACON_AMBIENT), 2.0f, 0.85f * strength));
                mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.72f, 1.0f * strength));
            }
        }
    }

    public static void reset() {
        flashStartMs = 0L;
        peakStrength = 0.0f;
        lastHeartbeatMs = 0L;
        lastTinnitusMs = 0L;
    }

    public static void render(GuiGraphicsExtractor graphics) {
        long start = flashStartMs;
        if (start == 0L) return;

        long now = System.currentTimeMillis();
        long elapsed = now - start;
        if (elapsed >= TOTAL_STUN_MS) {
            reset();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) return;

        // Аудио-контузия: повторный звон в ушах (в первые 4.5с) и пульсирующее сердцебиение (в первые 7.0с)
        if (mc.getSoundManager() != null && peakStrength > 0.25f) {
            if (elapsed < 4500L && now - lastTinnitusMs >= 1650L) {
                lastTinnitusMs = now;
                float vol = (1.0f - (elapsed / 4800.0f)) * 0.55f * peakStrength;
                if (vol > 0.04f) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.BEACON_AMBIENT), 2.0f, vol));
                }
            }
            if (elapsed < 7200L && now - lastHeartbeatMs >= 950L) {
                lastHeartbeatMs = now;
                float vol = (1.0f - (elapsed / 7600.0f)) * 0.85f * peakStrength;
                if (vol > 0.05f) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.72f, vol));
                }
            }
        }

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        // 1. Основная ослепляющая белая засветка (0..6000 мс) + лёгкая молочная пелена до конца
        float flashNorm;
        if (elapsed < HOLD_MS) {
            flashNorm = 1.0f;
        } else if (elapsed < HOLD_MS + FLASH_FADE_MS) {
            float t = (float) (elapsed - HOLD_MS) / (float) FLASH_FADE_MS;
            flashNorm = (float) Math.pow(1.0f - Math.clamp(t, 0.0f, 1.0f), 1.65);
        } else {
            flashNorm = 0.0f;
        }

        float stunProgress = (float) elapsed / (float) TOTAL_STUN_MS;
        float heartbeatWave = 0.5f + 0.5f * (float) Math.sin(elapsed * 0.0072);

        // 2. Тёмная контузионная виньетка (туннельное зрение при оглушении: нарастает после пика и плавно уходит к 9.5с)
        if (elapsed > 500L && peakStrength > 0.2f) {
            float vigCurve = elapsed < 2400L
                    ? (elapsed - 500.0f) / 1900.0f
                    : (float) Math.pow(1.0f - Math.clamp((elapsed - 2400.0f) / (float) (TOTAL_STUN_MS - 2400L), 0.0f, 1.0f), 1.35);
            float vigStrength = Math.clamp(vigCurve * peakStrength * (0.78f + 0.22f * heartbeatWave), 0.0f, 1.0f);
            int maxVigA = (int) (vigStrength * 165.0f);
            if (maxVigA > 2) {
                int bands = 6;
                for (int i = 0; i < bands; i++) {
                    float f = 1.0f - (i / (float) bands);
                    int bandA = (int) (maxVigA * f * f * 0.42f);
                    if (bandA <= 1) continue;
                    int color = (bandA << 24) | 0x05090E;
                    int bw = Math.max(4, (int) (w * 0.032f * (i + 1)));
                    int bh = Math.max(4, (int) (h * 0.042f * (i + 1)));
                    graphics.fill(0, 0, w, bh, color);
                    graphics.fill(0, h - bh, w, h, color);
                    graphics.fill(0, bh, bw, h - bh, color);
                    graphics.fill(w - bw, bh, w, h - bh, color);
                }
            }
        }

        // 3. Белая засветка сетчатки + остаточный «зайчик» в центре экрана
        float finalWhite = Math.clamp(flashNorm * peakStrength, 0.0f, 1.0f);
        int whiteA = (int) (finalWhite * 255.0f);
        if (whiteA > 1) {
            // Лёгкий тёпло-циановый оттенок ослепления
            int whiteColor = (whiteA << 24) | 0xF7FCFF;
            graphics.fill(0, 0, w, h, whiteColor);

            // Контрастная тёмная линия-ожог по центру в первые 420 мс (фирменный кадр Orbital Railgun)
            if (elapsed < 420L && peakStrength > 0.4f) {
                int coreAlpha = (int) ((1.0f - elapsed / 420.0f) * 225.0f);
                int cx = w / 2;
                graphics.fill(cx - 1, 0, cx + 1, h, (coreAlpha << 24) | 0x0B1218);
            }
        }

        // 4. Остаточный «зайчик» (retinal afterimage) в центре экрана на этапе 900..7500 мс
        if (elapsed > 900L && elapsed < 7500L && peakStrength > 0.3f) {
            float afterT = (elapsed - 900.0f) / 6600.0f;
            float afterAlpha = (float) Math.pow(1.0f - Math.clamp(afterT, 0.0f, 1.0f), 1.7) * peakStrength;
            int spotA = (int) (afterAlpha * 95.0f * (0.85f + 0.15f * heartbeatWave));
            if (spotA > 2) {
                int cx = w / 2;
                int cy = h / 2;
                int rx1 = (int) (w * 0.14f);
                int ry1 = (int) (h * 0.16f);
                int rx2 = (int) (w * 0.07f);
                int ry2 = (int) (h * 0.08f);
                graphics.fill(cx - rx1, cy - ry1, cx + rx1, cy + ry1, ((spotA / 2) << 24) | 0xE6FFFA);
                graphics.fill(cx - rx2, cy - ry2, cx + rx2, cy + ry2, (spotA << 24) | 0xFFFFFF);
            }
        }

        // 5. Хроматическая аберрация по краям (с лёгким дрожанием при оглушении)
        if (elapsed > HOLD_MS && stunProgress < 0.72f) {
            float chromNorm = (1.0f - (stunProgress / 0.72f)) * peakStrength;
            int chromA = (int) (chromNorm * 95.0f);
            if (chromA > 2) {
                int jitter = (int) (Math.sin(elapsed * 0.045) * 2.0 * chromNorm);
                int edgeW = Math.max(3, (int) (w * 0.020f * chromNorm) + Math.abs(jitter));
                int barH = Math.max(2, (int) (h * 0.016f * chromNorm));
                graphics.fill(0, 0, edgeW, h, (chromA << 24) | 0x00E5FF);
                graphics.fill(w - edgeW, 0, w, h, (chromA << 24) | 0xFF2A4B);
                graphics.fill(0, 0, w, barH, (chromA << 24) | 0x00E5FF);
                graphics.fill(0, h - barH, w, h, (chromA << 24) | 0xFF2A4B);
            }
        }
    }
}
