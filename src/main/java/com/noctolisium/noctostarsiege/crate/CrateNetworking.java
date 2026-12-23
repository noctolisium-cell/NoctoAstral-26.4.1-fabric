package com.noctolisium.noctostarsiege.crate;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Сетевые пакеты сундука-монумента (Модуль 06).
 */
public final class CrateNetworking {
    private CrateNetworking() {}

    public record OpenCrateGuiS2C(BlockPos pos, String crateId) implements CustomPacketPayload {
        public static final Type<OpenCrateGuiS2C> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "open_crate_gui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenCrateGuiS2C> CODEC =
                StreamCodec.of(
                        (buf, p) -> { buf.writeBlockPos(p.pos()); buf.writeUtf(p.crateId(), 64); },
                        buf -> new OpenCrateGuiS2C(buf.readBlockPos(), buf.readUtf(64))
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RequestOpenCrateC2S(BlockPos pos, String crateId) implements CustomPacketPayload {
        public static final Type<RequestOpenCrateC2S> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "request_open_crate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestOpenCrateC2S> CODEC =
                StreamCodec.of(
                        (buf, p) -> { buf.writeBlockPos(p.pos()); buf.writeUtf(p.crateId(), 64); },
                        buf -> new RequestOpenCrateC2S(buf.readBlockPos(), buf.readUtf(64))
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CrateResultAnimationS2C(
            Identifier wonCosmeticId,
            String wonRarityId,
            String bonusSummary,
            List<Identifier> stripIds,
            int pityRare,
            int pityEpic
    ) implements CustomPacketPayload {
        public static final Type<CrateResultAnimationS2C> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "crate_result_anim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CrateResultAnimationS2C> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeIdentifier(p.wonCosmeticId());
                            buf.writeUtf(p.wonRarityId(), 64);
                            buf.writeUtf(p.bonusSummary(), 256);
                            buf.writeVarInt(p.stripIds().size());
                            for (Identifier id : p.stripIds()) buf.writeIdentifier(id);
                            buf.writeVarInt(p.pityRare());
                            buf.writeVarInt(p.pityEpic());
                        },
                        buf -> {
                            Identifier won = buf.readIdentifier();
                            String rarity = buf.readUtf(64);
                            String bonus = buf.readUtf(256);
                            int n = buf.readVarInt();
                            List<Identifier> list = new ArrayList<>(n);
                            for (int i = 0; i < n; i++) list.add(buf.readIdentifier());
                            return new CrateResultAnimationS2C(won, rarity, bonus, list, buf.readVarInt(), buf.readVarInt());
                        }
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CrateWorldEffectS2C(BlockPos pos, Identifier wonCosmeticId, int colorRgb) implements CustomPacketPayload {
        public static final Type<CrateWorldEffectS2C> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "crate_world_effect"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CrateWorldEffectS2C> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeIdentifier(p.wonCosmeticId());
                            buf.writeInt(p.colorRgb());
                        },
                        buf -> new CrateWorldEffectS2C(buf.readBlockPos(), buf.readIdentifier(), buf.readInt())
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(OpenCrateGuiS2C.TYPE, OpenCrateGuiS2C.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RequestOpenCrateC2S.TYPE, RequestOpenCrateC2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CrateResultAnimationS2C.TYPE, CrateResultAnimationS2C.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CrateWorldEffectS2C.TYPE, CrateWorldEffectS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestOpenCrateC2S.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ctx.server().execute(() -> {
                if (player.blockPosition().distSqr(payload.pos()) > 100.0) {
                    player.sendSystemMessage(Component.literal("§cВы слишком далеко от сундука."));
                    return;
                }
                CrateConfig cfg = CrateConfig.get(payload.crateId());
                CrateDropService.RollOutcome res = CrateDropService.rollReward(player, cfg, payload.pos());
                if (!res.success()) {
                    player.sendSystemMessage(Component.literal("§c" + res.errorMessage()));
                    return;
                }
                ServerPlayNetworking.send(player, new CrateResultAnimationS2C(
                        res.wonCosmeticId(),
                        res.wonRarity().getId(),
                        res.bonusSummary(),
                        res.fakePreviewStrip(),
                        res.updatedPityRare(),
                        res.updatedPityEpic()
                ));
            });
        });
    }

    public static void sendOpenGui(ServerPlayer player, BlockPos pos, String crateId) {
        ServerPlayNetworking.send(player, new OpenCrateGuiS2C(pos, crateId));
    }

    public static void broadcastWorldEffect(ServerLevel level, BlockPos pos, Identifier wonId, int colorRgb) {
        CrateWorldEffectS2C pkt = new CrateWorldEffectS2C(pos, wonId, colorRgb);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(pos) <= 48.0 * 48.0) {
                ServerPlayNetworking.send(p, pkt);
            }
        }
    }
}
