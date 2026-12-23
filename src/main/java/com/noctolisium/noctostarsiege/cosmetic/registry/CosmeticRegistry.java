package com.noctolisium.noctostarsiege.cosmetic.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Дата-ориентированный реестр косметики NoctoStarSiege.
 * Загружает data/<ns>/cosmetics/**\/*.json на сервере и синхронизируется с клиентами.
 */
public final class CosmeticRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("NoctoStarSiege-Cosmetics");

    private static volatile Map<Identifier, CosmeticDefinition> definitions = Collections.emptyMap();
    private static volatile List<CosmeticDefinition> allList = List.of();
    private static volatile Map<CosmeticSlot, List<CosmeticDefinition>> bySlotIndex = Collections.emptyMap();
    private static volatile List<String> rawJsonList = List.of();

    private CosmeticRegistry() {}

    public static void reloadFromResources(ResourceManager resourceManager) {
        Map<Identifier, CosmeticDefinition> loaded = new LinkedHashMap<>();
        Map<Identifier, String> rawMap = new LinkedHashMap<>();

        // Сначала загружаем встроенный каталог (88 предметов модулей 02–05), затем поверх JSON-переопределения
        BuiltinCosmeticCatalog.populate(loaded, rawMap);

        Map<Identifier, Resource> resources = resourceManager.listResources(
                "cosmetics",
                id -> id.getPath().endsWith(".json")
        );

        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            Identifier resourceId = entry.getKey();
            try (Reader reader = new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8)) {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[1024];
                int read;
                while ((read = reader.read(buf)) != -1) {
                    sb.append(buf, 0, read);
                }
                String rawJson = sb.toString();
                JsonObject obj = JsonParser.parseString(rawJson).getAsJsonObject();
                CosmeticDefinition def = CosmeticDefinition.fromJson(obj);
                loaded.put(def.id(), def);
                rawMap.put(def.id(), rawJson);
            } catch (Exception e) {
                LOGGER.error("Failed to load cosmetic JSON {}: {}", resourceId, e.getMessage());
            }
        }

        // Сортируем по редкости и ID для стабильного порядка в GUI
        List<CosmeticDefinition> sorted = new ArrayList<>(loaded.values());
        sorted.sort(Comparator
                .comparingInt((CosmeticDefinition d) -> d.rarity().getSortOrder())
                .thenComparing(d -> d.id().toString()));

        Map<Identifier, CosmeticDefinition> orderedDefs = new LinkedHashMap<>(sorted.size());
        List<String> orderedRaw = new ArrayList<>(sorted.size());
        for (CosmeticDefinition d : sorted) {
            orderedDefs.put(d.id(), d);
            orderedRaw.add(rawMap.get(d.id()));
        }

        applyDefinitions(orderedDefs);
        rawJsonList = List.copyOf(orderedRaw);
        LOGGER.info("Loaded {} cosmetic definitions from data/cosmetics", definitions.size());
    }

    /**
     * Применяет синхронизированный сервером реестр на клиенте.
     */
    public static void applySyncedRegistry(List<String> rawJsonEntries) {
        Map<Identifier, CosmeticDefinition> loaded = new LinkedHashMap<>(rawJsonEntries.size());
        for (String raw : rawJsonEntries) {
            try {
                JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
                CosmeticDefinition def = CosmeticDefinition.fromJson(obj);
                loaded.put(def.id(), def);
            } catch (Exception e) {
                LOGGER.error("Failed to parse synced cosmetic JSON: {}", e.getMessage());
            }
        }
        applyDefinitions(loaded);
        LOGGER.info("Synced {} cosmetic definitions from server", definitions.size());
    }

    private static void applyDefinitions(Map<Identifier, CosmeticDefinition> orderedDefs) {
        Map<CosmeticSlot, List<CosmeticDefinition>> grouped = new EnumMap<>(CosmeticSlot.class);
        for (CosmeticDefinition def : orderedDefs.values()) {
            grouped.computeIfAbsent(def.slot(), k -> new ArrayList<>()).add(def);
        }
        Map<CosmeticSlot, List<CosmeticDefinition>> immutableGrouped = new EnumMap<>(CosmeticSlot.class);
        for (Map.Entry<CosmeticSlot, List<CosmeticDefinition>> e : grouped.entrySet()) {
            immutableGrouped.put(e.getKey(), List.copyOf(e.getValue()));
        }
        definitions = Collections.unmodifiableMap(orderedDefs);
        allList = List.copyOf(orderedDefs.values());
        bySlotIndex = Collections.unmodifiableMap(immutableGrouped);
    }

    public static void clearClientCache() {
        definitions = Collections.emptyMap();
        allList = List.of();
        bySlotIndex = Collections.emptyMap();
    }

    public static CosmeticDefinition get(Identifier id) {
        return id == null ? null : definitions.get(id);
    }

    public static Collection<CosmeticDefinition> getAll() {
        return allList;
    }

    public static List<String> getRawJsonList() {
        return rawJsonList;
    }

    public static List<CosmeticDefinition> getBySlot(CosmeticSlot slot) {
        if (slot == null) {
            return allList;
        }
        return bySlotIndex.getOrDefault(slot, List.of());
    }

    public static int size() {
        return definitions.size();
    }
}
