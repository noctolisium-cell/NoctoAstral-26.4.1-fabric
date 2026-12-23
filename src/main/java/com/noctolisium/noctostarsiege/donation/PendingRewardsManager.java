package com.noctolisium.noctostarsiege.donation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.SafeJsonStorage;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.winter.registry.WinterBlocks;
import com.noctolisium.noctostarsiege.winter.registry.WinterItems;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Потокобезопасная очередь отложенных оффлайн-наград (Модуль 07).
 * Файл: config/noctostarsiege/pending_rewards.json
 */
public final class PendingRewardsManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("noctostarsiege-rewards");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<PendingReward> QUEUE = new ArrayList<>();

    public record PendingReward(
            String target,
            String rewardType, // KEY, UNLOCK, SUB, ITEM_PACK
            String arg1,
            int amount,
            String reason,
            String createdAt
    ) {}

    private PendingRewardsManager() {}

    public static Path getFilePath() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("noctostarsiege")
                .resolve("pending_rewards.json");
    }

    public static synchronized void reload() {
        QUEUE.clear();
        Path path = getFilePath();
        try {
            if (!Files.exists(path)) {
                SafeJsonStorage.writeAtomic(path, "[]\n");
                return;
            }
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            if (raw.isBlank()) return;
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonArray()) {
                LOGGER.warn("pending_rewards.json должен содержать JSON-массив, загрузка пропущена");
                return;
            }
            for (JsonElement el : parsed.getAsJsonArray()) {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                String target = SafeJsonStorage.getString(o, "uuid_or_name", "").trim();
                if (target.isEmpty()) continue;
                QUEUE.add(new PendingReward(
                        target,
                        SafeJsonStorage.getString(o, "reward_type", "KEY"),
                        SafeJsonStorage.getString(o, "arg1", "winter"),
                        Math.max(1, SafeJsonStorage.getInt(o, "amount", 1)),
                        SafeJsonStorage.getString(o, "reason", "Награда NoctoStarSiege"),
                        SafeJsonStorage.getString(o, "created_at", Instant.now().toString())
                ));
            }
        } catch (Exception ex) {
            LOGGER.error("Ошибка чтения {}", path, ex);
        }
    }

    private static synchronized void save() {
        Path path = getFilePath();
        try {
            JsonArray arr = new JsonArray();
            for (PendingReward r : QUEUE) {
                JsonObject o = new JsonObject();
                o.addProperty("uuid_or_name", r.target());
                o.addProperty("reward_type", r.rewardType());
                o.addProperty("arg1", r.arg1());
                o.addProperty("amount", r.amount());
                o.addProperty("reason", r.reason());
                o.addProperty("created_at", r.createdAt());
                arr.add(o);
            }
            SafeJsonStorage.writeAtomic(path, GSON.toJson(arr));
        } catch (Exception ex) {
            LOGGER.error("Ошибка сохранения {}", path, ex);
        }
    }

    public static synchronized void enqueue(String targetNameOrUuid, String rewardType, String arg1, int amount, String reason) {
        if (targetNameOrUuid == null || targetNameOrUuid.isBlank()) return;
        String safeType = (rewardType == null || rewardType.isBlank()) ? "KEY" : rewardType.trim().toUpperCase(Locale.ROOT);
        QUEUE.add(new PendingReward(
                targetNameOrUuid.trim(),
                safeType,
                arg1 == null ? "" : arg1.trim(),
                Math.max(1, amount),
                (reason == null || reason.isBlank()) ? "Награда" : reason,
                Instant.now().toString()
        ));
        save();
    }

    public static synchronized int countFor(String nameOrUuid) {
        if (nameOrUuid == null || nameOrUuid.isBlank()) return 0;
        String norm = nameOrUuid.toLowerCase(Locale.ROOT);
        int count = 0;
        for (PendingReward r : QUEUE) {
            if (r.target().equalsIgnoreCase(norm)) count++;
        }
        return count;
    }

    public static synchronized void deliverOnJoin(ServerPlayer player) {
        if (QUEUE.isEmpty()) return;
        String name = player.getGameProfile().name().toLowerCase(Locale.ROOT);
        String uuid = player.getUUID().toString().toLowerCase(Locale.ROOT);

        List<String> summary = new ArrayList<>();
        Iterator<PendingReward> it = QUEUE.iterator();
        boolean changed = false;

        while (it.hasNext()) {
            PendingReward r = it.next();
            String t = r.target().toLowerCase(Locale.ROOT);
            if (!t.equals(name) && !t.equals(uuid)) continue;

            if (applyRewardToOnline(player, r.rewardType(), r.arg1(), r.amount())) {
                summary.add("• " + formatSummary(r.rewardType(), r.arg1(), r.amount()));
                it.remove();
                changed = true;
            }
        }

        if (changed) {
            save();
            player.sendSystemMessage(Component.literal("§6✦ Вам доставлены ожидающие награды:"));
            for (String line : summary) {
                player.sendSystemMessage(Component.literal("§e" + line));
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
        }
    }

    public static boolean applyRewardToOnline(ServerPlayer player, String rewardType, String arg1, int amount) {
        if (player == null || rewardType == null || rewardType.isBlank()) return false;
        String safeArg = arg1 == null ? "" : arg1.trim();
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        return switch (rewardType.toUpperCase(Locale.ROOT)) {
            case "KEY" -> {
                if (safeArg.isEmpty()) yield false;
                comp.addKeys(safeArg.toLowerCase(Locale.ROOT), Math.max(1, amount));
                yield true;
            }
            case "UNLOCK" -> {
                Identifier id = SafeJsonStorage.tryParseId(safeArg, "noctostarsiege");
                if (id == null) {
                    LOGGER.warn("Некорректный ID косметики '{}' в отложенной награде для {}", safeArg, player.getScoreboardName());
                    yield false;
                }
                comp.unlockCosmetic(id, "reward");
                yield true;
            }
            case "SUB" -> {
                int tier = "tier2".equalsIgnoreCase(safeArg) ? 2 : ("tier1".equalsIgnoreCase(safeArg) ? 1 : 0);
                comp.setSubscription(tier, Math.max(0, amount));
                yield true;
            }
            case "ITEM_PACK" -> {
                giveDecorPack(player, safeArg);
                yield true;
            }
            default -> false;
        };
    }

    public static void giveDecorPack(ServerPlayer player, String packId) {
        boolean grand = "decor_grand".equalsIgnoreCase(packId);
        int mult = grand ? 3 : 1;
        giveOrDrop(player, new ItemStack(WinterBlocks.FESTIVE_GARLAND, 4 * mult));
        giveOrDrop(player, new ItemStack(WinterBlocks.FESTIVE_LANTERN, 2 * mult));
        giveOrDrop(player, new ItemStack(WinterBlocks.HOLIDAY_WREATH, 2 * mult));
        giveOrDrop(player, new ItemStack(WinterBlocks.GIFT_BOX, 2 * mult));
        giveOrDrop(player, new ItemStack(WinterItems.SKY_LANTERN, 3 * mult));
        if (grand) {
            giveOrDrop(player, new ItemStack(WinterBlocks.FESTIVE_SNOWMAN, 1));
            giveOrDrop(player, new ItemStack(WinterBlocks.HOLOGRAM_PROJECTOR, 1));
        }
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }

    public static String formatSummary(String type, String arg1, int amount) {
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "KEY" -> "Ключи [" + arg1 + "] x" + amount;
            case "UNLOCK" -> "Косметика: " + arg1;
            case "SUB" -> "Подписка " + arg1 + " на " + amount + " дн.";
            case "ITEM_PACK" -> "Набор декора: " + arg1;
            default -> type + " (" + arg1 + ")";
        };
    }
}
