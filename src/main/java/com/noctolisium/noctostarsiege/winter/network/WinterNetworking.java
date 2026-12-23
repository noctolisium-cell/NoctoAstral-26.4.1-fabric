package com.noctolisium.noctostarsiege.winter.network;

import java.util.Set;
import java.util.UUID;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.block.entity.FestiveSnowmanBlockEntity;
import com.noctolisium.noctostarsiege.winter.block.entity.GiftBoxBlockEntity;
import com.noctolisium.noctostarsiege.winter.block.entity.HologramProjectorBlockEntity;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import com.noctolisium.noctostarsiege.winter.thaw.WinterThawController;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class WinterNetworking {
    private static final Set<String> VALID_AURAS = Set.of("none", "starlight", "winter", "flame", "tide", "storm", "constellation");
    private static final Set<String> VALID_TRAILS = Set.of("none", "snow_stars", "frost_ice", "flame_sparks", "tide_drops", "amber_runes", "holiday_sparks");

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(WinterNetworking.WinterSyncPayload.TYPE, WinterNetworking.WinterSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(WinterNetworking.RemoteCosmeticsPayload.TYPE, WinterNetworking.RemoteCosmeticsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(WinterNetworking.OpenBlockGuiPayload.TYPE, WinterNetworking.OpenBlockGuiPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WinterNetworking.CosmeticActionPayload.TYPE, WinterNetworking.CosmeticActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WinterNetworking.UpdateBlockGuiPayload.TYPE, WinterNetworking.UpdateBlockGuiPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WinterNetworking.CosmeticActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleAction(player, payload.action(), payload.value()));
        });
        ServerPlayNetworking.registerGlobalReceiver(WinterNetworking.UpdateBlockGuiPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleBlockGuiUpdate(player, payload));
        });
    }

    private static void handleBlockGuiUpdate(ServerPlayer player, WinterNetworking.UpdateBlockGuiPayload p) {
        if (!(player.distanceToSqr(p.pos().getX() + 0.5, p.pos().getY() + 0.5, p.pos().getZ() + 0.5) > 100.0)) {
            ServerLevel level = player.level();
            BlockEntity be = level.getBlockEntity(p.pos());
            String var4 = p.guiType();
            switch (var4) {
                case "snowman":
                    if (be instanceof FestiveSnowmanBlockEntity sm) {
                        sm.setScarfStyle(p.intA());
                        sm.setHatStyle(p.intB());
                        if (p.triggerAction()) {
                            sm.playWaveAnimation();
                        }

                        level.playSound(null, p.pos(), WinterSounds.WINTER_FROST_CHIME, SoundSource.BLOCKS, 0.8F, 1.15F);
                        level.sendParticles(
                            WinterParticles.WINTER_SNOWFLAKE, p.pos().getX() + 0.5, p.pos().getY() + 1.1, p.pos().getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.04
                        );
                    }
                    break;
                case "hologram":
                    if (be instanceof HologramProjectorBlockEntity hp) {
                        hp.setHologramText(p.textA());
                        hp.setColorIndex(p.intA());
                        hp.updateHologramDisplay(level);
                        hp.playPulseAnimation();
                        level.playSound(null, p.pos(), WinterSounds.COSMETIC_HOLO_PLACE, SoundSource.BLOCKS, 0.85F, 1.05F);
                        level.sendParticles(
                            WinterParticles.CELESTIAL_RING, p.pos().getX() + 0.5, p.pos().getY() + 1.25, p.pos().getZ() + 0.5, 20, 0.35, 0.45, 0.35, 0.05
                        );
                        player.sendSystemMessage(Component.translatable("message.elayaplus_winter.hologram_updated", new Object[]{hp.getHologramText()}));
                    }
                    break;
                case "gift_box":
                    if (be instanceof GiftBoxBlockEntity gb) {
                        gb.setWrapColor(p.intA());
                        gb.setWishNote(p.textA());
                        if (gb.getSenderName().isEmpty()) {
                            gb.setSenderName(player.getScoreboardName());
                        }

                        if (p.intB() == 1) {
                            ItemStack hand = player.getMainHandItem();
                            if (gb.hasGiftItem()) {
                                player.sendSystemMessage(
                                    Component.translatable("message.elayaplus_winter.gift_already_packed", new Object[]{gb.getGiftItemSummary()})
                                );
                            } else if (hand.isEmpty()) {
                                player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_hold_item"));
                            } else {
                                gb.setGiftItem(hand.copy());
                                gb.setSenderName(player.getScoreboardName());
                                if (!player.getAbilities().instabuild) {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                                }

                                level.playSound(null, p.pos(), WinterSounds.COSMETIC_AURA_EQUIP, SoundSource.BLOCKS, 0.85F, 1.15F);
                                player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_packed", new Object[]{gb.getGiftItemSummary()}));
                            }

                            return;
                        }

                        if (p.triggerAction()) {
                            gb.triggerOpen();
                            level.playSound(null, p.pos(), WinterSounds.WINTER_CONSTELLATION_FORGE, SoundSource.BLOCKS, 0.9F, 1.1F);
                            level.sendParticles(
                                WinterParticles.WINTER_SPARK, p.pos().getX() + 0.5, p.pos().getY() + 0.9, p.pos().getZ() + 0.5, 28, 0.4, 0.5, 0.4, 0.1
                            );
                            if (gb.hasGiftItem()) {
                                String itemSummary = gb.getGiftItemSummary();
                                ItemStack gift = gb.takeGiftItem();
                                if (!player.getInventory().add(gift)) {
                                    Containers.dropItemStack(level, player.getX(), player.getY() + 0.5, player.getZ(), gift);
                                }

                                player.sendSystemMessage(
                                    Component.translatable("message.elayaplus_winter.gift_opened_item", new Object[]{itemSummary, gb.getWishNote()})
                                );
                            } else {
                                player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_opened_note", new Object[]{gb.getWishNote()}));
                            }
                        } else {
                            level.playSound(null, p.pos(), WinterSounds.COSMETIC_AURA_EQUIP, SoundSource.BLOCKS, 0.7F, 1.2F);
                        }
                    }
            }
        }
    }

    public static void sendOpenBlockGui(ServerPlayer player, String guiType, BlockPos pos, int intA, int intB, String textA, String textB) {
        ServerPlayNetworking.send(player, new WinterNetworking.OpenBlockGuiPayload(guiType, pos, intA, intB, textA, textB));
    }

    private static void handleAction(ServerPlayer player, String action, String value) {
        WinterSeasonState.PlayerCosmetics cur = WinterSeasonState.getCosmetics(player.getUUID());
        MinecraftServer server = player.level().getServer();
        switch (action) {
            case "set_aura": {
                if (!VALID_AURAS.contains(value)) {
                    return;
                }

                WinterSeasonState.PlayerCosmetics updated = new WinterSeasonState.PlayerCosmetics(value, cur.trailId(), cur.frostBreath(), cur.frostVignette());
                WinterSeasonState.setCosmetics(player.getUUID(), updated);
                ModComponents.WINTER_PLAYER_COSMETICS.get(player).applyRecord(updated);
                SoundEvent snd = value.equals("none") ? WinterSounds.COSMETIC_AURA_CLEAR : WinterSounds.COSMETIC_AURA_EQUIP;
                player.level().playSound(null, player.blockPosition(), snd, SoundSource.PLAYERS, 0.75F, 1.0F);
                if (!value.equals("none")) {
                    ServerLevel var21 = player.level();
                    if (var21 instanceof ServerLevel) {
                        SimpleParticleType particle = switch (value) {
                            case "winter" -> WinterParticles.WINTER_SNOWFLAKE;
                            case "flame" -> WinterParticles.LANTERN_SPARK;
                            case "tide" -> WinterParticles.FROST_BREATH;
                            case "storm" -> WinterParticles.WINTER_SPARK;
                            case "constellation" -> WinterParticles.CELESTIAL_RING;
                            default -> WinterParticles.WINTER_STAR;
                        };
                        var21.sendParticles(particle, player.getX(), player.getY() + 1.1, player.getZ(), 20, 0.65, 0.55, 0.65, 0.05);
                    }
                }

                syncToPlayer(player, false);
                broadcastCosmetics(server, player, updated);
                break;
            }
            case "set_trail": {
                if (!VALID_TRAILS.contains(value)) {
                    return;
                }

                WinterSeasonState.PlayerCosmetics updated = new WinterSeasonState.PlayerCosmetics(cur.auraId(), value, cur.frostBreath(), cur.frostVignette());
                WinterSeasonState.setCosmetics(player.getUUID(), updated);
                ModComponents.WINTER_PLAYER_COSMETICS.get(player).applyRecord(updated);
                SoundEvent trailSnd = value.equals("none") ? WinterSounds.COSMETIC_AURA_CLEAR : WinterSounds.COSMETIC_AURA_EQUIP;
                player.level().playSound(null, player.blockPosition(), trailSnd, SoundSource.PLAYERS, 0.65F, 1.15F);
                if (!value.equals("none")) {
                    ServerLevel var20 = player.level();
                    if (var20 instanceof ServerLevel) {
                        var20.sendParticles(WinterParticles.WINTER_SNOWFLAKE, player.getX(), player.getY() + 0.25, player.getZ(), 14, 0.45, 0.15, 0.45, 0.03);
                    }
                }

                syncToPlayer(player, false);
                broadcastCosmetics(server, player, updated);
                break;
            }
            case "toggle_breath": {
                WinterSeasonState.PlayerCosmetics updated = new WinterSeasonState.PlayerCosmetics(
                    cur.auraId(), cur.trailId(), !cur.frostBreath(), cur.frostVignette()
                );
                WinterSeasonState.setCosmetics(player.getUUID(), updated);
                ModComponents.WINTER_PLAYER_COSMETICS.get(player).applyRecord(updated);
                syncToPlayer(player, false);
                broadcastCosmetics(server, player, updated);
                break;
            }
            case "toggle_vignette": {
                WinterSeasonState.PlayerCosmetics updated = new WinterSeasonState.PlayerCosmetics(
                    cur.auraId(), cur.trailId(), cur.frostBreath(), !cur.frostVignette()
                );
                WinterSeasonState.setCosmetics(player.getUUID(), updated);
                ModComponents.WINTER_PLAYER_COSMETICS.get(player).applyRecord(updated);
                syncToPlayer(player, false);
                break;
            }
            case "wish":
                String trimmed = value == null ? "" : value.trim();
                if (trimmed.length() > 120) {
                    trimmed = trimmed.substring(0, 120);
                }

                String wishText = trimmed.isEmpty() ? "Пусть зима будет тёплой!" : trimmed;
                WinterSeasonState.addWish(player.getScoreboardName(), wishText);
                player.level().playSound(null, player.blockPosition(), WinterSounds.WINTER_WISH_CAST, SoundSource.PLAYERS, 0.9F, 1.0F);
                ServerLevel particle = player.level();
                if (particle instanceof ServerLevel) {
                    particle.sendParticles(WinterParticles.WINTER_STAR, player.getX(), player.getY() + 1.5, player.getZ(), 24, 0.6, 0.8, 0.6, 0.07);
                    particle.sendParticles(WinterParticles.CELESTIAL_RING, player.getX(), player.getY() + 2.0, player.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
                }

                player.sendSystemMessage(Component.translatable("message.elayaplus_winter.wish_cast", new Object[]{wishText}));
                break;
            case "gm_snow":
                if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    WinterSeasonState.setSnowEverywhere(!WinterSeasonState.snowEverywhere);
                    syncToAll(server);
                }
                break;
            case "gm_thaw":
                if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    WinterThawController.setThawMode(server, !WinterSeasonState.thawActive);
                    Component msg = WinterSeasonState.thawActive
                        ? Component.translatable("message.elayaplus_winter.thaw_on")
                        : Component.translatable("message.elayaplus_winter.thaw_off");
                    player.sendSystemMessage(msg);
                }
                break;
            case "gm_aurora":
                if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    WinterSeasonState.setAuroraEnabled(!WinterSeasonState.auroraEnabled);
                    syncToAll(server);
                }
                break;
            case "gm_starfall":
                if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) && server != null) {
                    if (WinterSeasonState.starfallActive) {
                        WinterSeasonState.stopStarfall(server);
                    } else {
                        WinterSeasonState.startStarfall(server, 900);
                    }
                }
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        syncToPlayer(player, false);
    }

    public static void syncToPlayer(ServerPlayer player, boolean openGui) {
        WinterSeasonState.PlayerCosmetics c = WinterSeasonState.getCosmetics(player.getUUID());
        ServerPlayNetworking.send(
            player,
            new WinterNetworking.WinterSyncPayload(
                WinterSeasonState.snowEverywhere,
                WinterSeasonState.thawActive,
                WinterSeasonState.auroraEnabled,
                WinterSeasonState.starfallActive,
                c.auraId(),
                c.trailId(),
                c.frostBreath(),
                c.frostVignette(),
                openGui
            )
        );
    }

    public static void broadcastCosmetics(MinecraftServer server, ServerPlayer source, WinterSeasonState.PlayerCosmetics c) {
        if (server != null) {
            WinterNetworking.RemoteCosmeticsPayload payload = new WinterNetworking.RemoteCosmeticsPayload(
                source.getUUID(), c.auraId(), c.trailId(), c.frostBreath()
            );

            for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    public static void syncAllCosmeticsTo(MinecraftServer server, ServerPlayer viewer) {
        if (server != null) {
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                WinterSeasonState.PlayerCosmetics c = WinterSeasonState.getCosmetics(other.getUUID());
                ServerPlayNetworking.send(viewer, new WinterNetworking.RemoteCosmeticsPayload(other.getUUID(), c.auraId(), c.trailId(), c.frostBreath()));
            }
        }
    }

    public static void syncToAll(MinecraftServer server) {
        if (server != null) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                syncToPlayer(p, false);
            }
        }
    }

    public record CosmeticActionPayload(String action, String value) implements CustomPacketPayload {
        public static final Type<WinterNetworking.CosmeticActionPayload> TYPE = new Type<>(WinterModule.id("cosmetic_action"));
        public static final StreamCodec<FriendlyByteBuf, WinterNetworking.CosmeticActionPayload> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.action, 32);
            buf.writeUtf(p.value, 160);
        }, buf -> new WinterNetworking.CosmeticActionPayload(buf.readUtf(32), buf.readUtf(160)));

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenBlockGuiPayload(String guiType, BlockPos pos, int intA, int intB, String textA, String textB) implements CustomPacketPayload {
        public static final Type<WinterNetworking.OpenBlockGuiPayload> TYPE = new Type<>(WinterModule.id("open_block_gui"));
        public static final StreamCodec<FriendlyByteBuf, WinterNetworking.OpenBlockGuiPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.guiType, 32);
                buf.writeBlockPos(p.pos);
                buf.writeInt(p.intA);
                buf.writeInt(p.intB);
                buf.writeUtf(p.textA, 160);
                buf.writeUtf(p.textB, 160);
            },
            buf -> new WinterNetworking.OpenBlockGuiPayload(
                buf.readUtf(32), buf.readBlockPos(), buf.readInt(), buf.readInt(), buf.readUtf(160), buf.readUtf(160)
            )
        );

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RemoteCosmeticsPayload(UUID playerId, String auraId, String trailId, boolean frostBreath) implements CustomPacketPayload {
        public static final Type<WinterNetworking.RemoteCosmeticsPayload> TYPE = new Type<>(WinterModule.id("remote_cosmetics"));
        public static final StreamCodec<FriendlyByteBuf, WinterNetworking.RemoteCosmeticsPayload> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUUID(p.playerId);
            buf.writeUtf(p.auraId, 32);
            buf.writeUtf(p.trailId, 32);
            buf.writeBoolean(p.frostBreath);
        }, buf -> new WinterNetworking.RemoteCosmeticsPayload(buf.readUUID(), buf.readUtf(32), buf.readUtf(32), buf.readBoolean()));

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record UpdateBlockGuiPayload(String guiType, BlockPos pos, int intA, int intB, String textA, boolean triggerAction) implements CustomPacketPayload {
        public static final Type<WinterNetworking.UpdateBlockGuiPayload> TYPE = new Type<>(WinterModule.id("update_block_gui"));
        public static final StreamCodec<FriendlyByteBuf, WinterNetworking.UpdateBlockGuiPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.guiType, 32);
                buf.writeBlockPos(p.pos);
                buf.writeInt(p.intA);
                buf.writeInt(p.intB);
                buf.writeUtf(p.textA, 160);
                buf.writeBoolean(p.triggerAction);
            },
            buf -> new WinterNetworking.UpdateBlockGuiPayload(
                buf.readUtf(32), buf.readBlockPos(), buf.readInt(), buf.readInt(), buf.readUtf(160), buf.readBoolean()
            )
        );

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WinterSyncPayload(
        boolean snowEverywhere,
        boolean thawActive,
        boolean auroraEnabled,
        boolean starfallActive,
        String auraId,
        String trailId,
        boolean frostBreath,
        boolean frostVignette,
        boolean openGuiNow
    ) implements CustomPacketPayload {
        public static final Type<WinterNetworking.WinterSyncPayload> TYPE = new Type<>(WinterModule.id("winter_sync"));
        public static final StreamCodec<FriendlyByteBuf, WinterNetworking.WinterSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.snowEverywhere);
                buf.writeBoolean(p.thawActive);
                buf.writeBoolean(p.auroraEnabled);
                buf.writeBoolean(p.starfallActive);
                buf.writeUtf(p.auraId, 32);
                buf.writeUtf(p.trailId, 32);
                buf.writeBoolean(p.frostBreath);
                buf.writeBoolean(p.frostVignette);
                buf.writeBoolean(p.openGuiNow);
            },
            buf -> new WinterNetworking.WinterSyncPayload(
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(32),
                buf.readUtf(32),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
            )
        );

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
