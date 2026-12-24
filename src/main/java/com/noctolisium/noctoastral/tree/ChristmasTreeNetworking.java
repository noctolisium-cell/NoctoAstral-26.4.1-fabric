package com.noctolisium.noctoastral.tree;

import com.noctolisium.noctoastral.core.NoctoAstralMod;
import com.noctolisium.noctoastral.cosmetic.vfx.WinterAchievementTracker;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Сетевые пакеты GUI Наряжаемой ёлки (Модуль 08).
 */
public final class ChristmasTreeNetworking {
    private ChristmasTreeNetworking() {}

    public record OpenTreeGuiS2C(BlockPos pos, ChristmasTreeConfig config) implements CustomPacketPayload {
        public static final Type<OpenTreeGuiS2C> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "open_christmas_tree_gui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenTreeGuiS2C> CODEC =
                StreamCodec.of(
                        (buf, p) -> { buf.writeBlockPos(p.pos()); p.config().writeToBuf(buf); },
                        buf -> new OpenTreeGuiS2C(buf.readBlockPos(), ChristmasTreeConfig.readFromBuf(buf))
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record UpdateChristmasTreeC2S(BlockPos pos, ChristmasTreeConfig config) implements CustomPacketPayload {
        public static final Type<UpdateChristmasTreeC2S> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "update_christmas_tree"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UpdateChristmasTreeC2S> CODEC =
                StreamCodec.of(
                        (buf, p) -> { buf.writeBlockPos(p.pos()); p.config().writeToBuf(buf); },
                        buf -> new UpdateChristmasTreeC2S(buf.readBlockPos(), ChristmasTreeConfig.readFromBuf(buf))
                );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(OpenTreeGuiS2C.TYPE, OpenTreeGuiS2C.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UpdateChristmasTreeC2S.TYPE, UpdateChristmasTreeC2S.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UpdateChristmasTreeC2S.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ctx.server().execute(() -> {
                if (player.blockPosition().distSqr(payload.pos()) > 64.0) return; // дистанция <= 8 блоков
                if (player.level().getBlockEntity(payload.pos()) instanceof ChristmasTreeBlockEntity be) {
                    be.setConfig(payload.config());
                    be.triggerAnim("main", "celebrate");
                    WinterAchievementTracker.onCustomizedDecor(player);
                }
            });
        });
    }

    public static void sendOpenGui(ServerPlayer player, BlockPos pos, ChristmasTreeConfig config) {
        ServerPlayNetworking.send(player, new OpenTreeGuiS2C(pos, config));
    }
}
