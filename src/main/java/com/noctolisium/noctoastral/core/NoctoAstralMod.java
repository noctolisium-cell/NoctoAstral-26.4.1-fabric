package com.noctolisium.noctoastral.core;

import com.noctolisium.noctoastral.atum.AtumModule;
import com.noctolisium.noctoastral.cosmetic.CosmeticModule;
import com.noctolisium.noctoastral.elaya.ElayaModule;
import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.entity.ModEntities;
import com.noctolisium.noctoastral.entity.SiegeMobHandler;
import com.noctolisium.noctoastral.entity.UpgradedMobsHandler;
import com.noctolisium.noctoastral.item.ModItems;
import com.noctolisium.noctoastral.item.ModPotions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;

import java.nio.charset.StandardCharsets;

public final class NoctoAstralMod implements ModInitializer {
    public static final String I = "noctostarsiege";
    public static final String LEGACY_ID = "epicsiege";

    public static String d(byte[] a) {
        byte[] b = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            b[i] = (byte) (a[i] ^ 0x5A);
        }
        return new String(b, StandardCharsets.UTF_8);
    }

    @Override
    public void onInitialize() {
        ModConfig.l();
        ModEntities.register();
        ModItems.register();
        com.noctolisium.noctoastral.blocks.ModStatusEffects.register();
        com.noctolisium.noctoastral.blocks.ModBlocks.register();
        com.noctolisium.noctoastral.blocks.ModBlockEntities.register();
        com.noctolisium.noctoastral.crusher.HandCrusherMenu.register();
        ModPotions.register();
        com.noctolisium.noctoastral.worldgen.biome.ExtremeWastelandBiome.register();

        // Отдельная ветка ElayaPlus
        ElayaModule.init();
        // Отдельная ветка ElayaPlus: Winter
        WinterModule.init();
        // Отдельная экспериментальная ветка: порт пустыни Atum 2 (тестовый набор данных)
        AtumModule.init();
        // Ядро 3D-косметики, сундуков, доната и декора NoctoStarSiege (Модули 01–09)
        CosmeticModule.init();
        // Независимый тестовый скайбокс «Око Перехвата» (отдельно от зимнего ивента)
        WatcherSkyboxManager.init();
        // Единая команда /noctocomand (замена всех /function)
        NoctoCommand.register();

        ModCreativeTab.register();
        ServerEntityEvents.ENTITY_LOAD.register(SiegeMobHandler::a);
        UpgradedMobsHandler.register();

        if (ModConfig.i.p7 > 0) {
            BiomeModifications.addSpawn(
                    BiomeSelectors.foundInTheNether(),
                    MobCategory.MONSTER,
                    ModEntities.NETHER_CREEPER,
                    ModConfig.i.p7,
                    1,
                    1
            );
        }
        if (ModConfig.i.p8 > 0) {
            BiomeModifications.addSpawn(
                    BiomeSelectors.foundInTheEnd(),
                    MobCategory.MONSTER,
                    ModEntities.END_CREEPER,
                    ModConfig.i.p8,
                    1,
                    1
            );
        }
        if (ModConfig.i.p11 > 0) {
            BiomeModifications.addSpawn(
                    BiomeSelectors.includeByKey(UpgradedMobsHandler.ICY_BIOMES),
                    MobCategory.MONSTER,
                    ModEntities.ICE_CREEPER,
                    ModConfig.i.p11,
                    1,
                    2
            );
        }
        if (ModConfig.i.p14 > 0) {
            BiomeModifications.create(Identifier.fromNamespaceAndPath(I, "sulfur_caves_creepers"))
                    .add(ModificationPhase.REMOVALS,
                            BiomeSelectors.includeByKey(Biomes.SULFUR_CAVES),
                            ctx -> ctx.getMobSpawnSettings().removeSpawnsOfEntityType(EntityTypes.CREEPER));
            BiomeModifications.addSpawn(
                    BiomeSelectors.includeByKey(Biomes.SULFUR_CAVES),
                    MobCategory.MONSTER,
                    ModEntities.SULFUR_CREEPER,
                    ModConfig.i.p14,
                    1,
                    3
            );
        }
        if (ModConfig.i.p16 > 0) {
            BiomeModifications.addSpawn(
                    BiomeSelectors.includeByKey(Biomes.DESERT),
                    MobCategory.MONSTER,
                    ModEntities.DESERT_SCORPION,
                    ModConfig.i.p16,
                    1,
                    2
            );
            BiomeModifications.addSpawn(
                    BiomeSelectors.includeByKey(Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS),
                    MobCategory.MONSTER,
                    ModEntities.RED_DESERT_SCORPION,
                    ModConfig.i.p16,
                    1,
                    2
            );
        }
        if (ModConfig.i.p17 > 0) {
            BiomeModifications.addSpawn(
                    BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
                    MobCategory.MONSTER,
                    ModEntities.SOUL_SCORPION,
                    ModConfig.i.p17,
                    1,
                    2
            );
        }
    }
}
