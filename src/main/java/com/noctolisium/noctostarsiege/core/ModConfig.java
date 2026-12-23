package com.noctolisium.noctostarsiege.core;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve(NoctoStarSiegeMod.I + ".json");
    private static final Path LEGACY_CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve(NoctoStarSiegeMod.LEGACY_ID + ".json");

    public static final ConfigClassHandler<ModConfig> HANDLER = ConfigClassHandler.createBuilder(ModConfig.class)
            .id(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "config"))
            .serializer(config -> GsonConfigSerializerBuilder.create(config)
                    .setPath(CONFIG_PATH)
                    .build())
            .build();

    public static ModConfig i = HANDLER.instance();

    @SerialEntry public double p0 = 36.0;
    @SerialEntry public boolean p1 = false;
    @SerialEntry public int p2 = 40;
    @SerialEntry public boolean p3 = true;
    @SerialEntry public double p4 = 8.0;
    @SerialEntry public double p5 = 0.026;
    @SerialEntry public double p6 = 0.006;
    @SerialEntry public int p7 = 7;
    @SerialEntry public int p8 = 1;
    @SerialEntry public int p9 = 2;
    @SerialEntry public double p10 = 0.75;
    @SerialEntry public int p11 = 10;
    @SerialEntry public double p12 = 0.10;
    @SerialEntry public int p13 = 12;
    @SerialEntry public int p14 = 10;
    @SerialEntry public double p15 = 0.001;
    @SerialEntry public int p16 = 15;
    @SerialEntry public int p17 = 12;

    public static void l() {
        migrateLegacyConfig();
        HANDLER.load();
        i = HANDLER.instance();
        HANDLER.save();
    }

    private static void migrateLegacyConfig() {
        try {
            if (!Files.exists(CONFIG_PATH) && Files.exists(LEGACY_CONFIG_PATH)) {
                Files.copy(LEGACY_CONFIG_PATH, CONFIG_PATH);
            }
        } catch (Exception ignored) {
        }
    }

    public static void s() {
        HANDLER.save();
    }
}
