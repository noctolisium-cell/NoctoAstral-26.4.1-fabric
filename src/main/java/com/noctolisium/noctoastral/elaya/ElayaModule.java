package com.noctolisium.noctoastral.elaya;

import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.elaya.block.ElayaBlocks;
import com.noctolisium.noctoastral.elaya.command.ElayaCommands;
import com.noctolisium.noctoastral.elaya.entity.ElayaEntities;
import com.noctolisium.noctoastral.elaya.entity.ElayaParticles;
import com.noctolisium.noctoastral.elaya.item.ElayaItems;
import com.noctolisium.noctoastral.elaya.sound.ElayaSounds;
import com.noctolisium.noctoastral.elaya.system.ElayaTickManager;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Единая точка входа ветки ElayaPlus внутри NoctoStarSiege.
 */
public final class ElayaModule {
    public static final String MOD_ID = "elayaplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private ElayaModule() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        ElayaSounds.init();
        ElayaBlocks.init();
        ElayaItems.init();
        ElayaEntities.init();
        ElayaParticles.init();

        ServerTickEvents.END_SERVER_TICK.register(ElayaTickManager::tickServer);

        // Сброс временных стаков Жара и Грозы при смерти (смена измерения отслеживается в ElayaPlayerComponent)
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            var comp = ModComponents.ELAYA_PLAYER_STATE.get(newPlayer);
            comp.resetFlameTransientState();
            comp.resetStormTransientState();
        });

        LOGGER.info("ElayaPlus module initialized (pure Java, 0 datapacks).");
    }
}
