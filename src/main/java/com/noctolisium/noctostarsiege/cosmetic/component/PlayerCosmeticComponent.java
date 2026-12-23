package com.noctolisium.noctostarsiege.cosmetic.component;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.CosmeticVariant;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Персистентное хранилище косметики, ключей, гаранта (pity), подписки и статистики игрока (CCA 8.2.0, COPY_ON_DEATH).
 */
public class PlayerCosmeticComponent implements AutoSyncedComponent {
    private static final String KEY_DATA_JSON = "cosmetics_json";

    private final Player player;

    private final Set<Identifier> unlockedCosmetics = new HashSet<>();
    private final Set<Identifier> unlockedCosmeticsView = Collections.unmodifiableSet(unlockedCosmetics);
    private final Map<Identifier, String> metadataTags = new HashMap<>();
    private final Map<CosmeticSlot, EquippedCosmetic> equipped = new EnumMap<>(CosmeticSlot.class);
    private final Map<CosmeticSlot, EquippedCosmetic> equippedView = Collections.unmodifiableMap(equipped);
    private final Map<Identifier, Set<String>> unlockedVariants = new HashMap<>();
    private final Map<String, Integer> keys = new HashMap<>();
    private final Map<String, Integer> pityRare = new HashMap<>();
    private final Map<String, Integer> pityEpic = new HashMap<>();
    private final Map<String, Integer> stats = new HashMap<>();

    private boolean hideArmorHelmetVisual = false;
    private int supporterTierLevel = 0; // 0 = NONE, 1 = TIER_1, 2 = TIER_2
    private long subExpiresAt = 0L;
    private boolean hideSupporterBadge = false;
    private long lastMonthlyClaimAt = 0L;
    private int[] customGradientRgb = new int[0];

    public PlayerCosmeticComponent(Player player) {
        this.player = player;
    }

    // ---- Запросы состояния ----

    public boolean isUnlocked(Identifier id) {
        return id != null && unlockedCosmetics.contains(id);
    }

    public Set<Identifier> getUnlockedCosmetics() {
        return unlockedCosmeticsView;
    }

    public String getMetadataTag(Identifier id) {
        return metadataTags.get(id);
    }

    public Map<CosmeticSlot, EquippedCosmetic> getEquipped() {
        return equippedView;
    }

    public EquippedCosmetic getEquipped(CosmeticSlot slot) {
        return equipped.get(slot);
    }

    public boolean isVariantUnlocked(CosmeticDefinition def, String variantId) {
        if (def == null) return false;
        CosmeticVariant variant = def.resolveVariant(variantId);
        if (variant == null) return true;
        if (variant.unlockedByDefault()) return true;
        if (isSupporterActive() && def.isBaseFragment()) return true;
        Set<String> set = unlockedVariants.get(def.id());
        return set != null && set.contains(variant.id());
    }

    public boolean isHideArmorHelmetVisual() {
        return hideArmorHelmetVisual;
    }

    public boolean isSupporterActive() {
        return supporterTierLevel > 0 && System.currentTimeMillis() < subExpiresAt;
    }

    public int getSupporterTierLevel() {
        return isSupporterActive() ? supporterTierLevel : 0;
    }

    public long getSubExpiresAt() {
        return subExpiresAt;
    }

    public boolean isHideSupporterBadge() {
        return hideSupporterBadge;
    }

    public long getLastMonthlyClaimAt() {
        return lastMonthlyClaimAt;
    }

    public int[] getCustomGradientRgb() {
        return customGradientRgb;
    }

    public int getKeys(String crateKeyType) {
        return keys.getOrDefault(crateKeyType, 0);
    }

    public Map<String, Integer> getAllKeys() {
        return Collections.unmodifiableMap(keys);
    }

    public int getPityRare(String crateId) {
        return pityRare.getOrDefault(crateId, 0);
    }

    public int getPityEpic(String crateId) {
        return pityEpic.getOrDefault(crateId, 0);
    }

    public int getStat(String statKey) {
        return stats.getOrDefault(statKey, 0);
    }

    public boolean shouldHideVanillaHelmet() {
        if (!hideArmorHelmetVisual) return false;
        EquippedCosmetic head = equipped.get(CosmeticSlot.HEAD);
        if (head == null) return false;
        CosmeticDefinition def = CosmeticRegistry.get(head.id());
        return def == null || !def.hideWhenHelmetEquipped();
    }

    // ---- Серверные мутации ----

    public boolean unlockCosmetic(Identifier id, String metadataTag) {
        if (id == null) return false;
        boolean added = unlockedCosmetics.add(id);
        if (metadataTag != null && !metadataTag.isBlank()) {
            metadataTags.put(id, metadataTag);
        }
        if (added || (metadataTag != null && !metadataTag.isBlank())) {
            sync();
        }
        return added;
    }

    public void unlockVariant(Identifier cosmeticId, String variantId) {
        if (cosmeticId == null || variantId == null || variantId.isBlank()) return;
        if (unlockedVariants.computeIfAbsent(cosmeticId, k -> new HashSet<>()).add(variantId)) {
            sync();
        }
    }

    public boolean equip(Identifier cosmeticId, String requestedVariantId) {
        CosmeticDefinition def = CosmeticRegistry.get(cosmeticId);
        if (def == null) return false;
        if (!isUnlocked(cosmeticId)) return false;

        CosmeticVariant chosen = def.resolveVariant(requestedVariantId);
        String finalVariant = chosen != null ? chosen.id() : def.defaultVariantId();
        if (chosen != null && !isVariantUnlocked(def, finalVariant)) {
            finalVariant = def.defaultVariantId();
        }

        for (CosmeticSlot conflict : def.conflictsWith()) {
            equipped.remove(conflict);
        }
        equipped.entrySet().removeIf(entry -> {
            if (entry.getKey() == def.slot()) return false;
            CosmeticDefinition other = CosmeticRegistry.get(entry.getValue().id());
            return other != null && other.conflictsWith().contains(def.slot());
        });

        equipped.put(def.slot(), new EquippedCosmetic(def.id(), finalVariant));
        sync();
        return true;
    }

    public void unequip(CosmeticSlot slot) {
        if (slot == null) return;
        if (equipped.remove(slot) != null) {
            sync();
        }
    }

    public void unequipAll() {
        if (!equipped.isEmpty()) {
            equipped.clear();
            sync();
        }
    }

    public void clearAll() {
        unlockedCosmetics.clear();
        metadataTags.clear();
        unlockedVariants.clear();
        equipped.clear();
        sync();
    }

    public void setHideArmorHelmetVisual(boolean hide) {
        if (this.hideArmorHelmetVisual != hide) {
            this.hideArmorHelmetVisual = hide;
            sync();
        }
    }

    public void setSupporterActive(boolean active) {
        if (active) {
            setSubscription(1, 30);
        } else {
            this.supporterTierLevel = 0;
            this.subExpiresAt = 0L;
            sync();
        }
    }

    public void setSubscription(int tierLevel, int days) {
        if (tierLevel <= 0 || days <= 0) {
            this.supporterTierLevel = 0;
            this.subExpiresAt = 0L;
            sync();
            return;
        }
        long now = System.currentTimeMillis();
        long addMillis = days * 86_400_000L;
        if (this.supporterTierLevel == tierLevel && this.subExpiresAt > now) {
            this.subExpiresAt += addMillis;
        } else {
            this.supporterTierLevel = Math.min(2, tierLevel);
            this.subExpiresAt = now + addMillis;
        }
        sync();
    }

    public void checkSubscriptionExpiry() {
        if (supporterTierLevel > 0 && System.currentTimeMillis() >= subExpiresAt) {
            supporterTierLevel = 0;
            subExpiresAt = 0L;
            // Вечные предметы не трогаем; сбрасываем только временный кастомный градиент Tier 2
            customGradientRgb = new int[0];
            sync();
        }
    }

    public boolean toggleHideSupporterBadge() {
        this.hideSupporterBadge = !this.hideSupporterBadge;
        sync();
        return this.hideSupporterBadge;
    }

    public void setLastMonthlyClaimAt(long timestamp) {
        this.lastMonthlyClaimAt = timestamp;
        sync();
    }

    public void setCustomGradientRgb(int[] rgb) {
        if (rgb == null || rgb.length < 2) {
            this.customGradientRgb = new int[0];
        } else {
            int len = Math.min(3, rgb.length);
            this.customGradientRgb = new int[len];
            System.arraycopy(rgb, 0, this.customGradientRgb, 0, len);
        }
        sync();
    }

    public void addKeys(String keyType, int delta) {
        if (keyType == null || keyType.isBlank() || delta == 0) return;
        int next = Math.max(0, keys.getOrDefault(keyType, 0) + delta);
        keys.put(keyType, next);
        sync();
    }

    public boolean consumeKey(String keyType) {
        int cur = keys.getOrDefault(keyType, 0);
        if (cur <= 0) return false;
        keys.put(keyType, cur - 1);
        sync();
        return true;
    }

    public void setPity(String crateId, int rare, int epic) {
        pityRare.put(crateId, Math.max(0, rare));
        pityEpic.put(crateId, Math.max(0, epic));
        sync();
    }

    public int incrementStat(String statKey, int delta) {
        int next = stats.getOrDefault(statKey, 0) + delta;
        stats.put(statKey, next);
        return next;
    }

    public void sync() {
        ModComponents.PLAYER_COSMETICS.sync(this.player);
    }

    // ---- Сериализация NBT (MC 26.4.1 ValueInput / ValueOutput) ----

    @Override
    public void readData(ValueInput input) {
        unlockedCosmetics.clear();
        metadataTags.clear();
        equipped.clear();
        unlockedVariants.clear();
        keys.clear();
        pityRare.clear();
        pityEpic.clear();
        stats.clear();
        hideArmorHelmetVisual = false;
        supporterTierLevel = 0;
        subExpiresAt = 0L;
        hideSupporterBadge = false;
        lastMonthlyClaimAt = 0L;
        customGradientRgb = new int[0];

        String raw = input.getStringOr(KEY_DATA_JSON, "");
        if (raw.isEmpty()) return;

        try {
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            if (root.has("unlocked") && root.get("unlocked").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("unlocked")) {
                    unlockedCosmetics.add(Identifier.parse(el.getAsString()));
                }
            }
            if (root.has("tags") && root.get("tags").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("tags").entrySet()) {
                    metadataTags.put(Identifier.parse(e.getKey()), e.getValue().getAsString());
                }
            }
            if (root.has("equipped") && root.get("equipped").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("equipped").entrySet()) {
                    CosmeticSlot slot = CosmeticSlot.fromString(e.getKey());
                    if (slot != null && e.getValue().isJsonObject()) {
                        JsonObject eq = e.getValue().getAsJsonObject();
                        Identifier id = Identifier.parse(eq.get("id").getAsString());
                        String var = eq.has("variant") ? eq.get("variant").getAsString() : "default";
                        equipped.put(slot, new EquippedCosmetic(id, var));
                    }
                }
            }
            if (root.has("variants") && root.get("variants").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("variants").entrySet()) {
                    if (e.getValue().isJsonArray()) {
                        Set<String> set = new HashSet<>();
                        for (JsonElement v : e.getValue().getAsJsonArray()) {
                            set.add(v.getAsString());
                        }
                        unlockedVariants.put(Identifier.parse(e.getKey()), set);
                    }
                }
            }
            readIntMap(root, "keys", keys);
            readIntMap(root, "pity_rare", pityRare);
            readIntMap(root, "pity_epic", pityEpic);
            readIntMap(root, "stats", stats);

            if (root.has("hide_helmet")) hideArmorHelmetVisual = root.get("hide_helmet").getAsBoolean();
            if (root.has("supporter_tier")) supporterTierLevel = root.get("supporter_tier").getAsInt();
            if (root.has("sub_expires_at")) subExpiresAt = root.get("sub_expires_at").getAsLong();
            if (root.has("hide_badge")) hideSupporterBadge = root.get("hide_badge").getAsBoolean();
            if (root.has("last_claim")) lastMonthlyClaimAt = root.get("last_claim").getAsLong();
            if (root.has("custom_gradient") && root.get("custom_gradient").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("custom_gradient");
                customGradientRgb = new int[arr.size()];
                for (int i = 0; i < arr.size(); i++) {
                    customGradientRgb[i] = arr.get(i).getAsInt();
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void readIntMap(JsonObject root, String key, Map<String, Integer> dest) {
        if (root.has(key) && root.get(key).isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject(key).entrySet()) {
                dest.put(e.getKey(), e.getValue().getAsInt());
            }
        }
    }

    private static JsonObject writeIntMap(Map<String, Integer> src) {
        JsonObject obj = new JsonObject();
        for (Map.Entry<String, Integer> e : src.entrySet()) {
            obj.addProperty(e.getKey(), e.getValue());
        }
        return obj;
    }

    @Override
    public void writeData(ValueOutput output) {
        JsonObject root = new JsonObject();

        JsonArray unlockedArr = new JsonArray();
        for (Identifier id : unlockedCosmetics) unlockedArr.add(id.toString());
        root.add("unlocked", unlockedArr);

        JsonObject tagsObj = new JsonObject();
        for (Map.Entry<Identifier, String> e : metadataTags.entrySet()) {
            tagsObj.addProperty(e.getKey().toString(), e.getValue());
        }
        root.add("tags", tagsObj);

        JsonObject eqObj = new JsonObject();
        for (Map.Entry<CosmeticSlot, EquippedCosmetic> e : equipped.entrySet()) {
            JsonObject item = new JsonObject();
            item.addProperty("id", e.getValue().id().toString());
            item.addProperty("variant", e.getValue().variantId());
            eqObj.add(e.getKey().getId(), item);
        }
        root.add("equipped", eqObj);

        JsonObject varObj = new JsonObject();
        for (Map.Entry<Identifier, Set<String>> e : unlockedVariants.entrySet()) {
            JsonArray arr = new JsonArray();
            for (String v : e.getValue()) arr.add(v);
            varObj.add(e.getKey().toString(), arr);
        }
        root.add("variants", varObj);

        root.add("keys", writeIntMap(keys));
        root.add("pity_rare", writeIntMap(pityRare));
        root.add("pity_epic", writeIntMap(pityEpic));
        root.add("stats", writeIntMap(stats));

        root.addProperty("hide_helmet", hideArmorHelmetVisual);
        root.addProperty("supporter_tier", supporterTierLevel);
        root.addProperty("sub_expires_at", subExpiresAt);
        root.addProperty("hide_badge", hideSupporterBadge);
        root.addProperty("last_claim", lastMonthlyClaimAt);

        JsonArray gradArr = new JsonArray();
        for (int c : customGradientRgb) gradArr.add(c);
        root.add("custom_gradient", gradArr);

        output.putString(KEY_DATA_JSON, root.toString());
    }

    // ---- Автосинхронизация CCA ----

    @Override
    public void writeSyncPacket(RegistryFriendlyByteBuf buf, ServerPlayer recipient) {
        boolean isOwner = recipient == this.player;
        buf.writeBoolean(isOwner);
        buf.writeBoolean(this.hideArmorHelmetVisual);
        buf.writeVarInt(this.supporterTierLevel);
        buf.writeLong(this.subExpiresAt);
        buf.writeBoolean(this.hideSupporterBadge);

        buf.writeVarInt(this.customGradientRgb.length);
        for (int c : this.customGradientRgb) {
            buf.writeInt(c);
        }

        buf.writeVarInt(this.equipped.size());
        for (Map.Entry<CosmeticSlot, EquippedCosmetic> e : this.equipped.entrySet()) {
            buf.writeVarInt(e.getKey().ordinal());
            buf.writeIdentifier(e.getValue().id());
            buf.writeUtf(e.getValue().variantId(), 64);
        }

        if (isOwner) {
            buf.writeVarInt(this.unlockedCosmetics.size());
            for (Identifier id : this.unlockedCosmetics) {
                buf.writeIdentifier(id);
            }

            buf.writeVarInt(this.metadataTags.size());
            for (Map.Entry<Identifier, String> e : this.metadataTags.entrySet()) {
                buf.writeIdentifier(e.getKey());
                buf.writeUtf(e.getValue(), 128);
            }

            buf.writeVarInt(this.unlockedVariants.size());
            for (Map.Entry<Identifier, Set<String>> e : this.unlockedVariants.entrySet()) {
                buf.writeIdentifier(e.getKey());
                buf.writeVarInt(e.getValue().size());
                for (String v : e.getValue()) {
                    buf.writeUtf(v, 64);
                }
            }

            writeBufIntMap(buf, this.keys);
            writeBufIntMap(buf, this.pityRare);
            writeBufIntMap(buf, this.pityEpic);
        }
    }

    @Override
    public void applySyncPacket(RegistryFriendlyByteBuf buf) {
        boolean isOwner = buf.readBoolean();
        this.hideArmorHelmetVisual = buf.readBoolean();
        this.supporterTierLevel = buf.readVarInt();
        this.subExpiresAt = buf.readLong();
        this.hideSupporterBadge = buf.readBoolean();

        int gLen = buf.readVarInt();
        this.customGradientRgb = new int[gLen];
        for (int i = 0; i < gLen; i++) {
            this.customGradientRgb[i] = buf.readInt();
        }

        this.equipped.clear();
        CosmeticSlot[] slots = CosmeticSlot.values();
        int eqCount = buf.readVarInt();
        for (int i = 0; i < eqCount; i++) {
            int ord = buf.readVarInt();
            Identifier id = buf.readIdentifier();
            String variant = buf.readUtf(64);
            if (ord >= 0 && ord < slots.length) {
                this.equipped.put(slots[ord], new EquippedCosmetic(id, variant));
            }
        }

        if (isOwner) {
            this.unlockedCosmetics.clear();
            int uCount = buf.readVarInt();
            for (int i = 0; i < uCount; i++) {
                this.unlockedCosmetics.add(buf.readIdentifier());
            }

            this.metadataTags.clear();
            int tCount = buf.readVarInt();
            for (int i = 0; i < tCount; i++) {
                this.metadataTags.put(buf.readIdentifier(), buf.readUtf(128));
            }

            this.unlockedVariants.clear();
            int vMapCount = buf.readVarInt();
            for (int i = 0; i < vMapCount; i++) {
                Identifier id = buf.readIdentifier();
                int vCount = buf.readVarInt();
                Set<String> set = new HashSet<>();
                for (int j = 0; j < vCount; j++) {
                    set.add(buf.readUtf(64));
                }
                this.unlockedVariants.put(id, set);
            }

            readBufIntMap(buf, this.keys);
            readBufIntMap(buf, this.pityRare);
            readBufIntMap(buf, this.pityEpic);
        }
    }

    private static void writeBufIntMap(RegistryFriendlyByteBuf buf, Map<String, Integer> map) {
        buf.writeVarInt(map.size());
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            buf.writeUtf(e.getKey(), 64);
            buf.writeVarInt(e.getValue());
        }
    }

    private static void readBufIntMap(RegistryFriendlyByteBuf buf, Map<String, Integer> map) {
        map.clear();
        int n = buf.readVarInt();
        for (int i = 0; i < n; i++) {
            map.put(buf.readUtf(64), buf.readVarInt());
        }
    }
}
