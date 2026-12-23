package com.noctolisium.noctostarsiege.cosmetic.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Дата-ориентированное описание одного косметического предмета из JSON.
 */
public record CosmeticDefinition(
        Identifier id,
        String displayNameKey,
        String loreKey,
        CosmeticSlot slot,
        List<CosmeticSlot> conflictsWith,
        CosmeticRarity rarity,
        String collection,
        String seasonLock,
        ObtainMethod obtainMethod,
        String obtainHintKey,
        boolean hideWhenHelmetEquipped,
        ModelSpec model,
        List<CosmeticVariant> variants,
        ParticleSpec particles
) {
    public record ModelSpec(
            Identifier geo,
            Identifier animation,
            boolean emissive,
            boolean translucent,
            String anchorBone,
            float[] offset,
            float[] rotation,
            float scale,
            Map<String, String> animationStates
    ) {
        public float offsetX() { return offset != null && offset.length > 0 ? offset[0] : 0f; }
        public float offsetY() { return offset != null && offset.length > 1 ? offset[1] : 0f; }
        public float offsetZ() { return offset != null && offset.length > 2 ? offset[2] : 0f; }
        public float rotX() { return rotation != null && rotation.length > 0 ? rotation[0] : 0f; }
        public float rotY() { return rotation != null && rotation.length > 1 ? rotation[1] : 0f; }
        public float rotZ() { return rotation != null && rotation.length > 2 ? rotation[2] : 0f; }
    }

    public record CosmeticVariant(
            String id,
            String nameKey,
            Identifier texture,
            int previewRgb,
            boolean unlockedByDefault
    ) {
        public int previewArgb() {
            return 0xFF000000 | previewRgb;
        }
    }

    public record ParticleSpec(
            Identifier type,
            int rateTicks,
            float radius,
            boolean onlyWhenMoving
    ) {}

    public record EquippedCosmetic(
            Identifier id,
            String variantId
    ) {}

    public CosmeticVariant resolveVariant(String variantId) {
        if (variants == null || variants.isEmpty()) {
            return null;
        }
        if (variantId != null && !variantId.isBlank()) {
            for (CosmeticVariant v : variants) {
                if (v.id().equals(variantId)) {
                    return v;
                }
            }
        }
        return variants.getFirst();
    }

    public String defaultVariantId() {
        return (variants != null && !variants.isEmpty()) ? variants.getFirst().id() : "default";
    }

    public boolean isSeasonal() {
        return rarity.isSeasonal() || "winter_2026".equalsIgnoreCase(collection) || (seasonLock != null && !seasonLock.isBlank());
    }

    public boolean isBaseFragment() {
        return "base".equalsIgnoreCase(collection);
    }

    public static CosmeticDefinition fromJson(JsonObject root) {
        String idRaw = getString(root, "id", null);
        if (idRaw == null || idRaw.isBlank()) {
            throw new IllegalArgumentException("Cosmetic JSON missing required field 'id'");
        }
        Identifier id = Identifier.parse(idRaw);

        CosmeticSlot slot = CosmeticSlot.fromString(getString(root, "slot", "HEAD"));
        if (slot == null) {
            throw new IllegalArgumentException("Cosmetic JSON has invalid slot for " + id);
        }

        String displayNameKey = getString(root, "display_name_key", "cosmetic." + id.getNamespace() + "." + id.getPath() + ".name");
        String loreKey = getString(root, "lore_key", "cosmetic." + id.getNamespace() + "." + id.getPath() + ".lore");

        List<CosmeticSlot> conflicts = new ArrayList<>();
        if (root.has("conflicts_with") && root.get("conflicts_with").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("conflicts_with")) {
                if (el.isJsonPrimitive()) {
                    CosmeticSlot c = CosmeticSlot.fromString(el.getAsString());
                    if (c != null && c != slot) {
                        conflicts.add(c);
                    }
                }
            }
        }

        CosmeticRarity rarity = CosmeticRarity.fromString(getString(root, "rarity", "fragment_oskolok"));
        String collection = getString(root, "collection", rarity.getDefaultCollection());
        String seasonLock = getString(root, "season_lock", null);
        ObtainMethod obtainMethod = ObtainMethod.fromString(getString(root, "obtain_method", "manual"));
        String obtainHintKey = getString(root, "obtain_hint_key", obtainMethod.getDefaultHintKey());
        boolean hideHelmet = getBool(root, "hide_when_helmet_equipped", false);

        ModelSpec modelSpec = null;
        if (root.has("model") && root.get("model").isJsonObject()) {
            JsonObject m = root.getAsJsonObject("model");
            String geoStr = getString(m, "geo", null);
            String animStr = getString(m, "animation", null);
            boolean emissive = getBool(m, "emissive", false);
            boolean translucent = getBool(m, "translucent", false);
            String anchor = getString(m, "anchor_bone", defaultAnchorFor(slot));
            float[] offset = parseVec3(m, "offset", new float[]{0f, 0f, 0f});
            float[] rotation = parseVec3(m, "rotation", new float[]{0f, 0f, 0f});
            float scale = getFloat(m, "scale", 1.0f);
            Map<String, String> animStates = new LinkedHashMap<>();
            if (m.has("animation_states") && m.get("animation_states").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : m.getAsJsonObject("animation_states").entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        animStates.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }
            if (geoStr != null && !geoStr.isBlank()) {
                modelSpec = new ModelSpec(
                        Identifier.parse(geoStr),
                        (animStr != null && !animStr.isBlank()) ? Identifier.parse(animStr) : null,
                        emissive,
                        translucent,
                        anchor,
                        offset,
                        rotation,
                        scale,
                        Collections.unmodifiableMap(animStates)
                );
            }
        }

        List<CosmeticVariant> variants = new ArrayList<>();
        if (root.has("variants") && root.get("variants").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("variants")) {
                if (!el.isJsonObject()) continue;
                JsonObject v = el.getAsJsonObject();
                String vId = getString(v, "id", "default");
                String vName = getString(v, "name_key", "cosmetic.noctostarsiege.variant." + vId);
                String vTex = getString(v, "texture", null);
                int previewRgb = parseHexRgb(getString(v, "preview_hex", "#FFFFFF"), 0xFFFFFF);
                boolean defaultUnlocked = getBool(v, "unlocked_by_default", variants.isEmpty());
                Identifier texId = (vTex != null && !vTex.isBlank()) ? Identifier.parse(vTex) : null;
                variants.add(new CosmeticVariant(vId, vName, texId, previewRgb, defaultUnlocked));
            }
        }

        ParticleSpec particleSpec = null;
        if (root.has("particles") && root.get("particles").isJsonObject()) {
            JsonObject p = root.getAsJsonObject("particles");
            String typeStr = getString(p, "type", null);
            if (typeStr != null && !typeStr.isBlank()) {
                int rate = Math.max(1, getInt(p, "rate_ticks", 8));
                float radius = Math.max(0.05f, getFloat(p, "radius", 0.45f));
                boolean movingOnly = getBool(p, "only_when_moving", false);
                particleSpec = new ParticleSpec(Identifier.parse(typeStr), rate, radius, movingOnly);
            }
        }

        return new CosmeticDefinition(
                id,
                displayNameKey,
                loreKey,
                slot,
                Collections.unmodifiableList(conflicts),
                rarity,
                collection,
                seasonLock,
                obtainMethod,
                obtainHintKey,
                hideHelmet,
                modelSpec,
                Collections.unmodifiableList(variants),
                particleSpec
        );
    }

    private static String defaultAnchorFor(CosmeticSlot slot) {
        return switch (slot) {
            case HEAD, EARS, FACE -> "head";
            case TAIL -> "pelvis";
            case SHOULDER -> "shoulder_right";
            default -> "body";
        };
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsString();
    }

    private static boolean getBool(JsonObject obj, String key, boolean fallback) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsBoolean();
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsInt();
    }

    private static float getFloat(JsonObject obj, String key, float fallback) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsFloat();
    }

    private static float[] parseVec3(JsonObject obj, String key, float[] fallback) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) return fallback;
        JsonArray arr = obj.getAsJsonArray(key);
        if (arr.size() < 3) return fallback;
        return new float[]{arr.get(0).getAsFloat(), arr.get(1).getAsFloat(), arr.get(2).getAsFloat()};
    }

    public static int parseHexRgb(String hex, int fallback) {
        if (hex == null || hex.isBlank()) return fallback;
        String s = hex.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
