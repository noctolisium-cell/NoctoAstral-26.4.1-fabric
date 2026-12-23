package com.noctolisium.noctostarsiege.winter.thaw;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Контроллер «Весенней Оттепели»:
 * 1) При включении автоматически отключает глобальный снег, чтобы новый снег не перекрывал таяние.
 * 2) Постепенно и без нагрузки на TPS растапливает снег и речной лёд в загруженных чанках вокруг игроков.
 * 3) Поддерживает мгновенную очистку области вокруг игрока по кнопке в GM-меню.
 */
public final class WinterThawController {
    private static final int GENTLE_RADIUS = 48;
    private static final int SAMPLES_PER_PLAYER_PER_TICK = 12;
    public static final int DEFAULT_BUTTON_CLEANUP_RADIUS = 64;

    private WinterThawController() {
    }

    /**
     * Переключение режима оттепели (из кнопки GM или команды /winter thaw).
     */
    public static void setThawMode(MinecraftServer server, boolean enable) {
        if (enable && WinterSeasonState.snowEverywhere) {
            WinterSeasonState.setSnowEverywhere(false);
        }
        WinterSeasonState.setThawActive(enable);

        ServerLevel overworld = server.overworld();
        if (overworld != null) {
            ModComponents.WINTER_LEVEL_SEASON.get(overworld).updateState(
                    WinterSeasonState.snowEverywhere,
                    WinterSeasonState.thawActive,
                    WinterSeasonState.auroraEnabled,
                    WinterSeasonState.starfallActive
            );
        }
        WinterNetworking.syncToAll(server);
    }

    /**
     * Мягкое фоновое таяние снега и речного льда вокруг игроков (вызывается в конце тика сервера).
     * Не трогает родные зимние биомы. Использует MutableBlockPos и проверяет блок ДО биома.
     */
    public static void tickGentleThaw(ServerLevel level) {
        if (!WinterSeasonState.thawActive || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if ((level.getGameTime() & 1L) != 0L) {
            return;
        }

        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = level.getMinY();
        int maxY = level.getMaxY();

        for (ServerPlayer player : level.players()) {
            BlockPos center = player.blockPosition();
            int cx = center.getX();
            int cy = center.getY();
            int cz = center.getZ();
            for (int i = 0; i < SAMPLES_PER_PLAYER_PER_TICK; i++) {
                int x = cx + random.nextInt(GENTLE_RADIUS * 2 + 1) - GENTLE_RADIUS;
                int z = cz + random.nextInt(GENTLE_RADIUS * 2 + 1) - GENTLE_RADIUS;

                cursor.set(x, cy, z);
                if (!level.isLoaded(cursor)) {
                    continue;
                }

                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (surfaceY >= minY && surfaceY < maxY) {
                    cursor.set(x, surfaceY, z);
                    meltBlockIfSeasonal(level, cursor);
                }
                if (surfaceY - 1 >= minY && surfaceY - 1 < maxY) {
                    cursor.set(x, surfaceY - 1, z);
                    meltBlockIfSeasonal(level, cursor);
                }
            }
        }
    }

    /**
     * Безопасно растапливает один блок снега или льда в не-зимнем биоме.
     * Возвращает true, если блок был изменён.
     */
    public static boolean meltBlockIfSeasonal(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean isSnow = state.is(Blocks.SNOW);
        boolean isIce = !isSnow && (state.is(Blocks.ICE) || state.is(Blocks.BRITTLE_ICE));
        if (!isSnow && !isIce) {
            return false;
        }
        if (WinterSeasonState.isNaturallySnowyBiome(level, pos)) {
            return false;
        }
        if (isSnow) {
            int layers = state.getValue(SnowLayerBlock.LAYERS);
            if (layers > 1) {
                level.setBlock(pos, state.setValue(SnowLayerBlock.LAYERS, layers - 1), Block.UPDATE_CLIENTS);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            return true;
        }
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }

    /**
     * Быстрая очистка снега и речного льда вокруг игрока по нажатию кнопки в GM-меню.
     */
    public static void triggerQuickCleanup(ServerPlayer player, int radius) {
        int clampedRadius = Math.max(8, Math.min(radius, 128));
        ServerLevel level = player.level();
        WinterSeasonState.CleanupResult result = WinterSeasonState.cleanupArea(level, player.blockPosition(), clampedRadius);
        player.sendSystemMessage(
                Component.translatable(
                        "message.elayaplus_winter.cmd_cleanup_done",
                        clampedRadius,
                        result.meltedSnow(),
                        result.meltedIce()
                )
        );
    }
}
