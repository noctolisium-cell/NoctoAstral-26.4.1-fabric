package com.noctolisium.noctostarsiege.elaya;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.elaya.block.ElayaBlocks;
import com.noctolisium.noctostarsiege.elaya.command.ElayaCommands;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaEntities;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.item.ElayaItems;
import com.noctolisium.noctostarsiege.elaya.sound.ElayaSounds;
import com.noctolisium.noctostarsiege.elaya.system.ElayaTickManager;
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

        // Сброс временных стаков Жара при смерти (смена измерения отслеживается в ElayaPlayerComponent)
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                ModComponents.ELAYA_PLAYER_STATE.get(newPlayer).resetFlameTransientState()
        );

        LOGGER.info("ElayaPlus module initialized (pure Java, 0 datapacks).");
    }
}
