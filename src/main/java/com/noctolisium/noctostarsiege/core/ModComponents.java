package com.noctolisium.noctostarsiege.core;

import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import com.noctolisium.noctostarsiege.elaya.component.ElayaPlayerComponent;
import com.noctolisium.noctostarsiege.elaya.component.ElayaWorldComponent;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.component.WinterLevelSeasonComponent;
import com.noctolisium.noctostarsiege.winter.component.WinterPlayerCosmeticsComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;
import org.ladysnake.cca.api.v8.level.LevelComponentFactoryRegistry;
import org.ladysnake.cca.api.v8.level.LevelComponentInitializer;

public final class ModComponents implements EntityComponentInitializer, LevelComponentInitializer {
    public static final ComponentKey<MobStateComponent> MOB_STATE =
            ComponentRegistry.getOrCreate(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "mob_state"), MobStateComponent.class);

    public static final ComponentKey<ElayaPlayerComponent> ELAYA_PLAYER_STATE =
            ComponentRegistry.getOrCreate(ElayaModule.id("player_state"), ElayaPlayerComponent.class);

    public static final ComponentKey<ElayaWorldComponent> ELAYA_WORLD_STATE =
            ComponentRegistry.getOrCreate(ElayaModule.id("world_state"), ElayaWorldComponent.class);

    public static final ComponentKey<WinterPlayerCosmeticsComponent> WINTER_PLAYER_COSMETICS =
            ComponentRegistry.getOrCreate(WinterModule.id("player_cosmetics"), WinterPlayerCosmeticsComponent.class);

    public static final ComponentKey<WinterLevelSeasonComponent> WINTER_LEVEL_SEASON =
            ComponentRegistry.getOrCreate(WinterModule.id("level_season"), WinterLevelSeasonComponent.class);

    public static final ComponentKey<PlayerCosmeticComponent> PLAYER_COSMETICS =
            ComponentRegistry.getOrCreate(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "player_cosmetics"), PlayerCosmeticComponent.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerFor(Mob.class, MOB_STATE, MobStateComponent::new);
        registry.registerForPlayers(ELAYA_PLAYER_STATE, ElayaPlayerComponent::new, RespawnCopyStrategy.ALWAYS_COPY);
        registry.registerForPlayers(WINTER_PLAYER_COSMETICS, WinterPlayerCosmeticsComponent::new, RespawnCopyStrategy.ALWAYS_COPY);
        registry.registerForPlayers(PLAYER_COSMETICS, PlayerCosmeticComponent::new, RespawnCopyStrategy.ALWAYS_COPY);
    }

    @Override
    public void registerLevelComponentFactories(LevelComponentFactoryRegistry registry) {
        registry.registerFor(Level.OVERWORLD, ELAYA_WORLD_STATE, ElayaWorldComponent::new);
        registry.registerFor(Level.OVERWORLD, WINTER_LEVEL_SEASON, WinterLevelSeasonComponent::new);
    }
}
