package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.entity.FallingStarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public class FallingStarRenderer extends GeoEntityRenderer<FallingStarEntity, EntityRenderState> {
    private static final DataTicket<Integer> STAR_ELEMENT = DataTicket.create("elayaplus_star_element", Integer.class);
    private static final String[] ELEMENT_IDS = new String[]{"flame", "tide", "echo", "storm"};

    public FallingStarRenderer(Context var1) {
        super(var1, new DefaultedEntityGeoModel<FallingStarEntity>(WinterModule.id("falling_star")) {
            public Identifier getTextureResource(GeoRenderState var1) {
                int var2 = Math.floorMod((Integer)var1.getOrDefaultGeckolibData(FallingStarRenderer.STAR_ELEMENT, 0), FallingStarRenderer.ELEMENT_IDS.length);
                return WinterModule.id("textures/entity/falling_star_" + FallingStarRenderer.ELEMENT_IDS[var2] + ".png");
            }
        });
        this.withRenderLayer(new AutoGlowingGeoLayer(this));
    }

    public void addRenderData(FallingStarEntity var1, Void var2, EntityRenderState var3, float var4) {
        if (var3 instanceof GeoRenderState) {
            var3.addGeckolibData(STAR_ELEMENT, var1.getElementId());
        }
    }

    protected int getBlockLightLevel(FallingStarEntity var1, BlockPos var2) {
        return 15;
    }
}
