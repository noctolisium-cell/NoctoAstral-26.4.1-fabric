package com.noctolisium.noctostarsiege.donation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.noctolisium.noctostarsiege.core.SafeJsonStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Серверная система промокодов (/redeem <code> и /nss promo create) с перезагрузкой без рестарта.
 * Файл: config/noctostarsiege/promocodes.json
 */
public final class PromoCodeManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("noctostarsiege-promo");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final SecureRandom SECURE_RNG = new SecureRandom();
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Map<String, PromoEntry> CODES = new HashMap<>();

    public record RewardSpec(String type, String arg1, int amount) {}

    public static final class PromoEntry {
        public final String code;
        public final int maxUses;
        public final String expiresAt;
        public final Set<String> usedBy = new HashSet<>();
        public final List<RewardSpec> rewards = new ArrayList<>();

        public PromoEntry(String code, int maxUses, String expiresAt) {
            this.code = code;
            this.maxUses = maxUses;
            this.expiresAt = expiresAt;
        }
    }

    private PromoCodeManager() {}

    public static Path getFilePath() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("noctostarsiege")
                .resolve("promocodes.json");
    }

    public static synchronized void reload() {
        CODES.clear();
        Path path = getFilePath();
        try {
            if (!Files.exists(path)) {
                PromoEntry sample = new PromoEntry("ELAYA-WINTER-2026", -1, null);
                sample.rewards.add(new RewardSpec("KEY", "winter", 1));
                CODES.put(sample.code.toLowerCase(Locale.ROOT), sample);
                save();
                return;
            }
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            if (raw.isBlank()) return;
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonArray()) {
                LOGGER.warn("promocodes.json должен содержать JSON-массив, загрузка пропущена");
                return;
            }
            for (JsonElement el : parsed.getAsJsonArray()) {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                String code = SafeJsonStorage.getString(o, "code", "").trim();
                if (code.isBlank()) continue;
                int maxUses = SafeJsonStorage.getInt(o, "max_uses", 1);
                String exp = SafeJsonStorage.getString(o, "expires_at", null);
                PromoEntry entry = new PromoEntry(code, maxUses, exp);
                if (o.has("used_by") && o.get("used_by").isJsonArray()) {
                    for (JsonElement u : o.getAsJsonArray("used_by")) {
                        if (u != null && u.isJsonPrimitive()) {
                            entry.usedBy.add(u.getAsString());
                        }
                    }
                }
                if (o.has("rewards") && o.get("rewards").isJsonArray()) {
                    for (JsonElement rEl : o.getAsJsonArray("rewards")) {
                        if (!rEl.isJsonObject()) continue;
                        JsonObject r = rEl.getAsJsonObject();
                        entry.rewards.add(new RewardSpec(
                                SafeJsonStorage.getString(r, "type", "KEY"),
                                SafeJsonStorage.getString(r, "arg1", "winter"),
                                Math.max(1, SafeJsonStorage.getInt(r, "amount", 1))
                        ));
                    }
                }
                CODES.put(code.toLowerCase(Locale.ROOT), entry);
            }
        } catch (Exception ex) {
            LOGGER.error("Ошибка чтения {}", path, ex);
        }
    }

    private static synchronized void save() {
        Path path = getFilePath();
        try {
            JsonArray arr = new JsonArray();
            for (PromoEntry e : CODES.values()) {
                JsonObject o = new JsonObject();
                o.addProperty("code", e.code);
                o.addProperty("max_uses", e.maxUses);
                if (e.expiresAt != null) o.addProperty("expires_at", e.expiresAt);
                JsonArray used = new JsonArray();
                for (String u : e.usedBy) used.add(u);
                o.add("used_by", used);
                JsonArray rews = new JsonArray();
                for (RewardSpec r : e.rewards) {
                    JsonObject ro = new JsonObject();
                    ro.addProperty("type", r.type());
                    ro.addProperty("arg1", r.arg1());
                    ro.addProperty("amount", r.amount());
                    rews.add(ro);
                }
                o.add("rewards", rews);
                arr.add(o);
            }
            SafeJsonStorage.writeAtomic(path, GSON.toJson(arr));
        } catch (Exception ex) {
            LOGGER.error("Ошибка сохранения {}", path, ex);
        }
    }

    public static synchronized String createCode(String requestedCode, int maxUses, String rewardType, String arg1, int amount) {
        String code = (requestedCode == null || "random".equalsIgnoreCase(requestedCode) || requestedCode.isBlank())
                ? generateRandomCode()
                : requestedCode.trim().toUpperCase(Locale.ROOT);
        PromoEntry entry = new PromoEntry(code, maxUses, null);
        String safeType = (rewardType == null || rewardType.isBlank()) ? "KEY" : rewardType.trim().toUpperCase(Locale.ROOT);
        entry.rewards.add(new RewardSpec(safeType, arg1 == null ? "" : arg1.trim(), Math.max(1, amount)));
        CODES.put(code.toLowerCase(Locale.ROOT), entry);
        save();
        return code;
    }

    private static String generateRandomCode() {
        StringBuilder sb = new StringBuilder("NSS-");
        for (int i = 0; i < 8; i++) {
            if (i == 4) sb.append('-');
            sb.append(CODE_ALPHABET.charAt(SECURE_RNG.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    public static synchronized boolean redeem(ServerPlayer player, String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            player.sendSystemMessage(Component.literal("§cПромокод не указан."));
            return false;
        }
        PromoEntry entry = CODES.get(rawCode.trim().toLowerCase(Locale.ROOT));
        if (entry == null) {
            player.sendSystemMessage(Component.literal("§cПромокод не найден."));
            return false;
        }
        if (entry.expiresAt != null && !entry.expiresAt.isBlank()) {
            try {
                if (Instant.now().isAfter(Instant.parse(entry.expiresAt))) {
                    player.sendSystemMessage(Component.literal("§cСрок действия этого промокода истёк."));
                    return false;
                }
            } catch (Exception ex) {
                LOGGER.warn("Некорректная дата expires_at='{}' у промокода {}", entry.expiresAt, entry.code);
            }
        }
        String uuid = player.getUUID().toString();
        if (entry.usedBy.contains(uuid)) {
            player.sendSystemMessage(Component.literal("§cВы уже активировали этот промокод."));
            return false;
        }
        if (entry.maxUses > 0 && entry.usedBy.size() >= entry.maxUses) {
            player.sendSystemMessage(Component.literal("§cЛимит активаций этого промокода исчерпан."));
            return false;
        }

        entry.usedBy.add(uuid);
        save();

        player.sendSystemMessage(Component.literal("§a✦ Промокод §f" + entry.code + " §aуспешно активирован!"));
        for (RewardSpec r : entry.rewards) {
            PendingRewardsManager.applyRewardToOnline(player, r.type(), r.arg1(), r.amount());
            player.sendSystemMessage(Component.literal("§e  • " + PendingRewardsManager.formatSummary(r.type(), r.arg1(), r.amount())));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.25f);
        return true;
    }
}
