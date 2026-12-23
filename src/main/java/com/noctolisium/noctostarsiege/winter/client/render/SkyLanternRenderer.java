package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.entity.SkyLanternEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;

public class SkyLanternRenderer extends GeoEntityRenderer<SkyLanternEntity, EntityRenderState> {
    public SkyLanternRenderer(Context var1) {
        super(var1, new DefaultedEntityGeoModel(WinterModule.id("sky_lantern")));
        this.withRenderLayer(new AutoGlowingGeoLayer(this));
    }

    protected int getBlockLightLevel(SkyLanternEntity var1, BlockPos var2) {
        return 15;
    }
}
