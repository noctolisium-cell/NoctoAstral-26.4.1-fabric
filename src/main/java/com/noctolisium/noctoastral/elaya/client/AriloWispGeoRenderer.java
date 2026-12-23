package com.noctolisium.noctoastral.elaya.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.noctolisium.noctoastral.elaya.ElayaModule;
import com.noctolisium.noctoastral.elaya.entity.AriloWispEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class AriloWispGeoRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<AriloWispEntity, R> {
    public AriloWispGeoRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ElayaModule.id("arilo_wisp")));
        this.withRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
