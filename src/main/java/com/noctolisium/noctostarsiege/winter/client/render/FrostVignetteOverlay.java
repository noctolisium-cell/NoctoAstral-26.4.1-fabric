package com.noctolisium.noctostarsiege.winter.client.render;

import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.client.WinterModuleClient;
import com.noctolisium.noctostarsiege.winter.client.config.WinterClientConfig;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

public class FrostVignetteOverlay {
    private static final Identifier FROST_VIGNETTE = WinterModule.id("textures/gui/frost_vignette.png");
    private static float intensity = 0.0F;

    public static void render(GuiGraphicsExtractor var0) {
        Minecraft var1 = Minecraft.getInstance();
        if (var1 != null
            && var1.player != null
            && var1.level != null
            && WinterModuleClient.clientFrostVignette
            && WinterClientConfig.frostVignette
            && WinterSeasonState.snowEverywhere
            && var1.level.dimension().equals(Level.OVERWORLD)) {
            boolean var2 = var1.level.canSeeSky(var1.player.blockPosition());
            boolean var3 = var1.level.isRaining();
            float var4 = var2 ? (var3 ? 0.42F : 0.14F) : 0.0F;
            intensity = intensity + (var4 - intensity) * 0.04F;
            if (!(intensity < 0.015F)) {
                int var5 = var1.getWindow().getGuiScaledWidth();
                int var6 = var1.getWindow().getGuiScaledHeight();
                int var7 = Math.max(0, Math.min(125, (int)(intensity * 215.0F)));
                int var8 = var7 << 24 | 16777215;
                var0.blit(GuiPipeline.TEXTURED, FROST_VIGNETTE, 0, 0, 0.0F, 0.0F, var5, var6, var5, var6, var8);
            }
        }
    }
}
