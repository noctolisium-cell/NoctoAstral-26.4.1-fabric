package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.block.entity.FestiveSnowmanBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

public class FestiveSnowmanRenderer extends GeoBlockRenderer<FestiveSnowmanBlockEntity, BlockEntityRenderState> {
    private static final int SCARF_COUNT = 5;
    private static final int HAT_COUNT = 4;
    static final DataTicket<Integer> SCARF_STYLE = DataTicket.create("elayaplus_snowman_scarf", Integer.class);
    static final DataTicket<Integer> HAT_STYLE = DataTicket.create("elayaplus_snowman_hat", Integer.class);
    static final Identifier[] MODELS = createModels();
    static final Identifier[][] TEXTURES = createTextures();

    private static Identifier[] createModels() {
        Identifier[] models = new Identifier[4];

        for (int h = 0; h < 4; h++) {
            models[h] = WinterModule.id("block/festive_snowman_h" + h);
        }

        return models;
    }

    private static Identifier[][] createTextures() {
        Identifier[][] table = new Identifier[5][4];

        for (int s = 0; s < 5; s++) {
            for (int h = 0; h < 4; h++) {
                table[s][h] = WinterModule.id("textures/block/festive_snowman_geo_s" + s + "_h" + h + ".png");
            }
        }

        return table;
    }

    public FestiveSnowmanRenderer(Context context) {
        super(context, new DefaultedBlockGeoModel<FestiveSnowmanBlockEntity>(WinterModule.id("festive_snowman")) {
            public Identifier getModelResource(GeoRenderState renderState) {
                int hat = Math.floorMod((Integer)renderState.getOrDefaultGeckolibData(FestiveSnowmanRenderer.HAT_STYLE, 0), 4);
                return FestiveSnowmanRenderer.MODELS[hat];
            }

            public Identifier getTextureResource(GeoRenderState renderState) {
                int scarf = Math.floorMod((Integer)renderState.getOrDefaultGeckolibData(FestiveSnowmanRenderer.SCARF_STYLE, 0), 5);
                int hat = Math.floorMod((Integer)renderState.getOrDefaultGeckolibData(FestiveSnowmanRenderer.HAT_STYLE, 0), 4);
                return FestiveSnowmanRenderer.TEXTURES[scarf][hat];
            }
        });
    }

    public void addRenderData(FestiveSnowmanBlockEntity animatable, Void relatedObject, BlockEntityRenderState renderState, float partialTick) {
        if (renderState instanceof GeoRenderState) {
            renderState.addGeckolibData(SCARF_STYLE, animatable.getScarfStyle());
            renderState.addGeckolibData(HAT_STYLE, animatable.getHatStyle());
        }
    }
}
