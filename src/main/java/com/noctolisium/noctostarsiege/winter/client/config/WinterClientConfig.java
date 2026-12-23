package com.noctolisium.noctostarsiege.winter.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class WinterClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("elayaplus_winter.json");
    public static int ambientSnowDensity = 4;
    public static int auroraIntensity = 2;
    public static boolean shootingStars = true;
    public static boolean frostBreath = true;
    public static boolean frostVignette = true;
    public static float winterSoundVolume = 0.7F;

    public static void load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                WinterClientConfig.Data d = (WinterClientConfig.Data)GSON.fromJson(Files.readString(CONFIG_PATH), WinterClientConfig.Data.class);
                if (d != null) {
                    ambientSnowDensity = Math.max(0, Math.min(8, d.ambientSnowDensity));
                    auroraIntensity = Math.max(1, Math.min(5, d.auroraIntensity));
                    shootingStars = d.shootingStars;
                    frostBreath = d.frostBreath;
                    frostVignette = d.frostVignette;
                    winterSoundVolume = Math.max(0.0F, Math.min(1.0F, d.winterSoundVolume));
                }
            } else {
                save();
            }
        } catch (Exception var1) {
        }
    }

    public static void save() {
        try {
            WinterClientConfig.Data d = new WinterClientConfig.Data();
            d.ambientSnowDensity = ambientSnowDensity;
            d.auroraIntensity = auroraIntensity;
            d.shootingStars = shootingStars;
            d.frostBreath = frostBreath;
            d.frostVignette = frostVignette;
            d.winterSoundVolume = winterSoundVolume;
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(d));
        } catch (Exception var1) {
        }
    }

    private static class Data {
        int ambientSnowDensity = 4;
        int auroraIntensity = 2;
        boolean shootingStars = true;
        boolean frostBreath = true;
        boolean frostVignette = true;
        float winterSoundVolume = 0.7F;
    }
}
