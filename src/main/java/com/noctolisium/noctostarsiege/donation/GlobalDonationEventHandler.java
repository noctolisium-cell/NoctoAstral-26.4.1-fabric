package com.noctolisium.noctostarsiege.donation;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.winter.registry.WinterItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Обработчик общесерверных событий поддержки (Модуль 07):
 * - starfall_x2: 10 минут x2 осколков + BossBar
 * - aurora_boost: Северное сияние + раздача бонусного подарка всем онлайн
 */
public final class GlobalDonationEventHandler {
    private static ServerBossEvent activeBossBar = null;
    private static long eventEndTick = 0L;
    private static long eventTotalTicks = 1L;
    private static String activeEventType = null;

    private GlobalDonationEventHandler() {}

    public static boolean isStarfallX2Active() {
        return "starfall_x2".equals(activeEventType) && activeBossBar != null;
    }

    public static void triggerEvent(MinecraftServer server, String eventType, String initiatorName) {
        stopActiveBar();
        String by = (initiatorName != null && !initiatorName.isBlank()) ? (" от " + initiatorName) : "";

        if ("starfall_x2".equalsIgnoreCase(eventType)) {
            activeEventType = "starfall_x2";
            eventTotalTicks = 12000L; // 10 минут
            eventEndTick = server.getTickCount() + eventTotalTicks;
            activeBossBar = new ServerBossEvent(
                    UUID.randomUUID(),
                    Component.literal("§b✦ Звёздный Дождь x2" + by + " §7(10:00)"),
                    BossEvent.BossBarColor.BLUE,
                    BossEvent.BossBarOverlay.PROGRESS
            );
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                activeBossBar.addPlayer(p);
                p.sendSystemMessage(Component.literal("§b✦ Запущен общесерверный §fЗвёздный Дождь x2§b" + by + " на 10 минут!"));
                p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8f, 1.15f);
            }
        } else if ("aurora_boost".equalsIgnoreCase(eventType)) {
            activeEventType = "aurora_boost";
            eventTotalTicks = 6000L; // 5 минут
            eventEndTick = server.getTickCount() + eventTotalTicks;
            activeBossBar = new ServerBossEvent(
                    UUID.randomUUID(),
                    Component.literal("§a✦ Северное Сияние" + by + " §7— всем игрокам выдан бонус!"),
                    BossEvent.BossBarColor.GREEN,
                    BossEvent.BossBarOverlay.PROGRESS
            );
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                activeBossBar.addPlayer(p);
                ItemStack lantern = new ItemStack(WinterItems.SKY_LANTERN, 2);
                if (!p.getInventory().add(lantern)) {
                    p.drop(lantern, false, Prediction.SERVER_ONLY);
                }
                p.sendSystemMessage(Component.literal("§a✦ Северное Сияние" + by + "! Всем игрокам онлайн подарены Небесные Фонарики (x2)."));
                p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.MASTER, 0.9f, 1.1f);
            }
        }
    }

    public static void onServerTick(MinecraftServer server) {
        // Проверка истечения подписок каждые 60 секунд
        if (server.getTickCount() % 1200 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(p);
                comp.checkSubscriptionExpiry();
            }
        }

        if (activeBossBar == null) return;
        int tick = server.getTickCount();
        long remaining = eventEndTick - tick;
        if (remaining <= 0L) {
            stopActiveBar();
            return;
        }
        // Обновляем прогресс раз в 0.5 сек (10 тиков) и проверяем новых игроков раз в секунду
        if (tick % 10 == 0) {
            activeBossBar.setProgress(Math.max(0f, Math.min(1f, (float) remaining / (float) eventTotalTicks)));
        }
        if (tick % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                activeBossBar.addPlayer(p);
            }
        }
    }

    public static void stopActiveBar() {
        if (activeBossBar != null) {
            activeBossBar.removeAllPlayers();
            activeBossBar = null;
        }
        activeEventType = null;
    }
}
