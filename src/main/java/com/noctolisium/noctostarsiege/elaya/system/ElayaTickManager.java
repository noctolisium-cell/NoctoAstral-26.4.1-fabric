package com.noctolisium.noctostarsiege.elaya.system;

import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.state.ElayaWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Серверный тик мировых лор-узлов ElayaPlus (частицы раз в 20 тиков).
 * Тик компонентов игроков делегирован CCA ServerTickingComponent.
 */
public final class ElayaTickManager {
    private static int tickCounter = 0;

    private ElayaTickManager() {
    }

    public static void tickServer(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % 20 != 0) {
            return;
        }
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }
        SimpleParticleType mote = ElayaParticles.ALL.get("memory_mote");
        if (mote == null) {
            return;
        }
        for (ElayaWorldData.LoreNode node : ElayaWorldData.get(overworld).getLoreNodes()) {
            BlockPos pos = node.pos();
            if (overworld.isLoaded(pos)) {
                overworld.sendParticles(mote, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.15, 0.15, 0.15, 0.01);
            }
        }
    }
}
