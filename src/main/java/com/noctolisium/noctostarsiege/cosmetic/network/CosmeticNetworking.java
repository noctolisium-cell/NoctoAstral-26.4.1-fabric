package com.noctolisium.noctostarsiege.cosmetic.network;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Сетевые пакеты системы 3D-косметики (Fabric 26.4.1).
 */
public final class CosmeticNetworking {
    private CosmeticNetworking() {}

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(SyncCosmeticRegistryPayload.TYPE, SyncCosmeticRegistryPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenWardrobePayload.TYPE, OpenWardrobePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EquipCosmeticPayload.TYPE, EquipCosmeticPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WardrobeActionPayload.TYPE, WardrobeActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(EquipCosmeticPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleEquip(player, payload));
        });

        ServerPlayNetworking.registerGlobalReceiver(WardrobeActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleAction(player, payload));
        });
    }

    private static void handleEquip(ServerPlayer player, EquipCosmeticPayload payload) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        CosmeticSlot slot = CosmeticSlot.fromString(payload.slotId());
        if (payload.cosmeticId().isBlank()) {
            if (slot != null) {
                comp.unequip(slot);
            }
            return;
        }
        Identifier id = Identifier.tryParse(payload.cosmeticId());
        if (id != null) {
            comp.equip(id, payload.variantId());
        }
    }

    private static void handleAction(ServerPlayer player, WardrobeActionPayload payload) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        switch (payload.action()) {
            case "unequip_all" -> comp.unequipAll();
            case "toggle_hide_helmet" -> comp.setHideArmorHelmetVisual(!comp.isHideArmorHelmetVisual());
            default -> {}
        }
    }

    public static void syncRegistryToPlayer(ServerPlayer player) {
        ServerPlayNetworking.send(player, new SyncCosmeticRegistryPayload(CosmeticRegistry.getRawJsonList()));
    }

    public static void syncRegistryToAll(MinecraftServer server) {
        if (server == null) return;
        SyncCosmeticRegistryPayload payload = new SyncCosmeticRegistryPayload(CosmeticRegistry.getRawJsonList());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void sendOpenWardrobe(ServerPlayer player) {
        ServerPlayNetworking.send(player, new OpenWardrobePayload());
    }

    // ---- Payloads ----

    public record SyncCosmeticRegistryPayload(List<String> rawJsonEntries) implements CustomPacketPayload {
        public static final Type<SyncCosmeticRegistryPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "sync_cosmetic_registry"));

        public static final StreamCodec<FriendlyByteBuf, SyncCosmeticRegistryPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.rawJsonEntries.size());
                    for (String json : p.rawJsonEntries) {
                        buf.writeUtf(json, 65536);
                    }
                },
                buf -> {
                    int count = buf.readVarInt();
                    List<String> list = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        list.add(buf.readUtf(65536));
                    }
                    return new SyncCosmeticRegistryPayload(list);
                }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenWardrobePayload() implements CustomPacketPayload {
        public static final Type<OpenWardrobePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "open_wardrobe"));

        public static final StreamCodec<FriendlyByteBuf, OpenWardrobePayload> CODEC = StreamCodec.of(
                (buf, p) -> {},
                buf -> new OpenWardrobePayload()
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record EquipCosmeticPayload(String slotId, String cosmeticId, String variantId) implements CustomPacketPayload {
        public static final Type<EquipCosmeticPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "equip_cosmetic"));

        public static final StreamCodec<FriendlyByteBuf, EquipCosmeticPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.slotId, 32);
                    buf.writeUtf(p.cosmeticId, 128);
                    buf.writeUtf(p.variantId, 64);
                },
                buf -> new EquipCosmeticPayload(buf.readUtf(32), buf.readUtf(128), buf.readUtf(64))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WardrobeActionPayload(String action) implements CustomPacketPayload {
        public static final Type<WardrobeActionPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "wardrobe_action"));

        public static final StreamCodec<FriendlyByteBuf, WardrobeActionPayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeUtf(p.action, 32),
                buf -> new WardrobeActionPayload(buf.readUtf(32))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
