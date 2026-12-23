package com.noctolisium.noctostarsiege.client;

import com.noctolisium.noctostarsiege.item.StormLanternItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.List;

/**
 * Client-side state for active Storm Lantern localized snowstorms.
 * Tracks storm zones synced from the server and follows the bearer smoothly
 * using the live client player entity position when loaded.
 */
public final class StormWeatherClient {
    private static final double OUTER_FADE_MARGIN = 16.0;
    private static volatile List<StormLanternItem.StormEntry> activeStorms = Collections.emptyList();
    private static boolean registered = false;

    private StormWeatherClient() {
    }

    public static void register() {
        if (registered) return;
        registered = true;

        ClientPlayNetworking.registerGlobalReceiver(StormLanternItem.StormSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> activeStorms = List.copyOf(payload.storms()))
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                activeStorms = Collections.emptyList()
        );

        ClientTickEvents.END_CLIENT_TICK.register(StormWeatherClient::onClientTick);
    }

    public static boolean hasActiveStorms() {
        return !activeStorms.isEmpty();
    }

    /**
     * Returns true if the horizontal column (x, z) is inside any active Storm Lantern radius.
     */
    public static boolean isInStorm(ClientLevel level, double x, double z) {
        List<StormLanternItem.StormEntry> storms = activeStorms;
        if (storms.isEmpty()) return false;

        for (StormLanternItem.StormEntry storm : storms) {
            if (storm.intensity() <= 0.0f) continue;
            double sx = storm.x();
            double sz = storm.z();
            if (level != null) {
                Player owner = level.getPlayerByUUID(storm.ownerId());
                if (owner != null) {
                    sx = owner.getX();
                    sz = owner.getZ();
                }
            }
            double dx = x - sx;
            double dz = z - sz;
            double r = storm.radius();
            if ((dx * dx + dz * dz) <= (r * r)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Computes weather intensity for the camera position (1.0 inside radius, smoothly fading outside).
     */
    public static float getCameraStormIntensity(ClientLevel level, Vec3 cameraPos) {
        List<StormLanternItem.StormEntry> storms = activeStorms;
        if (storms.isEmpty()) return 0.0f;

        float best = 0.0f;
        for (StormLanternItem.StormEntry storm : storms) {
            float intensity = storm.intensity();
            if (intensity <= 0.0f) continue;

            double sx = storm.x();
            double sz = storm.z();
            if (level != null) {
                Player owner = level.getPlayerByUUID(storm.ownerId());
                if (owner != null) {
                    sx = owner.getX();
                    sz = owner.getZ();
                }
            }

            double dx = cameraPos.x - sx;
            double dz = cameraPos.z - sz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            double r = storm.radius();
            if (dist <= r) {
                best = Math.max(best, intensity);
            } else if (dist < r + OUTER_FADE_MARGIN) {
                float factor = (float) (1.0 - ((dist - r) / OUTER_FADE_MARGIN));
                best = Math.max(best, intensity * factor);
            }
        }
        return best;
    }

    private static void onClientTick(Minecraft client) {
        ClientLevel level = client.level;
        Player player = client.player;
        if (level == null || player == null || client.isPaused()) return;
        if (activeStorms.isEmpty()) return;

        float intensity = getCameraStormIntensity(level, player.position());
        if (intensity <= 0.05f) return;

        RandomSource rng = level.getRandom();
        int flakes = Math.max(4, Math.round(14 * intensity));
        for (int i = 0; i < flakes; i++) {
            double px = player.getX() + (rng.nextDouble() - 0.5) * 24.0;
            double py = player.getY() + 2.0 + rng.nextDouble() * 10.0;
            double pz = player.getZ() + (rng.nextDouble() - 0.5) * 24.0;
            if (!isInStorm(level, px, pz)) continue;

            double vx = (rng.nextDouble() - 0.5) * 0.14;
            double vy = -0.08 - rng.nextDouble() * 0.08;
            double vz = (rng.nextDouble() - 0.5) * 0.14;
            level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, vx, vy, vz);
        }
    }
}
