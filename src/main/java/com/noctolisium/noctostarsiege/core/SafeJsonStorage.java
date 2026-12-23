package com.noctolisium.noctostarsiege.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * Надёжное атомарное сохранение JSON-файлов и безопасный парсинг полей/идентификаторов.
 * Предотвращает повреждение конфигов при краше сервера и защищает от битого ручного ввода.
 */
public final class SafeJsonStorage {
    private static final Logger LOGGER = LoggerFactory.getLogger("noctostarsiege-storage");

    private SafeJsonStorage() {}

    /**
     * Атомарная запись файла: сначала во временный файл .tmp, затем атомарный move поверх целевого.
     */
    public static void writeAtomic(Path target, String content) throws IOException {
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException cleanupEx) {
                LOGGER.debug("Не удалось удалить временный файл {}", tmp, cleanupEx);
            }
            throw ex;
        }
    }

    /**
     * Безопасный парсинг Identifier без исключений. Возвращает null при некорректной строке.
     */
    public static Identifier tryParseId(String raw, String defaultNamespace) {
        if (raw == null) return null;
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) return null;
        if (trimmed.contains(":")) {
            return Identifier.tryParse(trimmed);
        }
        return Identifier.tryParse(defaultNamespace + ":" + trimmed);
    }

    public static String getString(JsonObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key)) return fallback;
        JsonElement el = obj.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive()) return fallback;
        try {
            return el.getAsString();
        } catch (Exception ex) {
            return fallback;
        }
    }

    public static int getInt(JsonObject obj, String key, int fallback) {
        if (obj == null || !obj.has(key)) return fallback;
        JsonElement el = obj.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive()) return fallback;
        try {
            return el.getAsInt();
        } catch (Exception ex) {
            return fallback;
        }
    }
}
