package com.noctolisium.noctostarsiege.cosmetic.registry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.SafeJsonStorage;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Серверный загрузчик config/noctostarsiege/veterans_whitelist.json.
 * Автоматически выдаёт предметы ветеранского класса «Исток» при входе игрока на сервер.
 */
public final class VeteranWhitelistManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("noctostarsiege-veterans");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, List<Identifier>> ENTRIES = new HashMap<>();

    private VeteranWhitelistManager() {}

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("noctostarsiege")
                .resolve("veterans_whitelist.json");
    }

    public static synchronized void reload() {
        ENTRIES.clear();
        Path path = getConfigPath();
        try {
            if (!Files.exists(path)) {
                JsonObject template = new JsonObject();
                template.addProperty("_comment", "Укажите UUID или ник игрока (регистронезависимо) -> список ID косметики класса Исток");
                JsonObject players = new JsonObject();
                JsonArray example = new JsonArray();
                example.add("noctostarsiege:pioneer_medallion");
                example.add("noctostarsiege:oldtimer_hat");
                example.add("noctostarsiege:chronicler_circlet");
                example.add("noctostarsiege:first_spark_wisp");
                players.add("example_veteran_name", example);
                template.add("players", players);
                SafeJsonStorage.writeAtomic(path, GSON.toJson(template));
                return;
            }
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            if (raw.isBlank()) return;
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonObject()) {
                LOGGER.warn("veterans_whitelist.json должен содержать JSON-объект, загрузка пропущена");
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonObject players = root.has("players") && root.get("players").isJsonObject()
                    ? root.getAsJsonObject("players") : root;
            for (Map.Entry<String, JsonElement> e : players.entrySet()) {
                if (e.getKey().startsWith("_") || !e.getValue().isJsonArray()) continue;
                List<Identifier> ids = new ArrayList<>();
                for (JsonElement el : e.getValue().getAsJsonArray()) {
                    if (el != null && el.isJsonPrimitive()) {
                        String s = el.getAsString().trim();
                        Identifier id = SafeJsonStorage.tryParseId(s, "noctostarsiege");
                        if (id != null) {
                            ids.add(id);
                        } else if (!s.isEmpty()) {
                            LOGGER.warn("Пропущен некорректный ID косметики '{}' в veterans_whitelist.json для {}", s, e.getKey());
                        }
                    }
                }
                if (!ids.isEmpty()) {
                    ENTRIES.put(e.getKey().toLowerCase(Locale.ROOT), ids);
                }
            }
        } catch (Exception ex) {
            LOGGER.error("Ошибка чтения {}", path, ex);
        }
    }

    public static synchronized void applyOnJoin(ServerPlayer player) {
        if (ENTRIES.isEmpty()) return;
        String uuidKey = player.getUUID().toString().toLowerCase(Locale.ROOT);
        String nameKey = player.getGameProfile().name().toLowerCase(Locale.ROOT);

        List<Identifier> grants = new ArrayList<>();
        if (ENTRIES.containsKey(uuidKey)) grants.addAll(ENTRIES.get(uuidKey));
        if (ENTRIES.containsKey(nameKey)) grants.addAll(ENTRIES.get(nameKey));
        if (grants.isEmpty()) return;

        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        int newlyUnlocked = 0;
        for (Identifier id : grants) {
            if (comp.unlockCosmetic(id, "veteran_istok")) {
                newlyUnlocked++;
            }
        }
        if (newlyUnlocked > 0) {
            player.sendSystemMessage(Component.literal("§6✦ Вам выданы награды ветерана «Исток» (" + newlyUnlocked + " шт.)! Откройте гардероб (K)."));
        }
    }
}
