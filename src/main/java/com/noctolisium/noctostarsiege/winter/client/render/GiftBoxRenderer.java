package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.block.entity.GiftBoxBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

public class GiftBoxRenderer extends GeoBlockRenderer<GiftBoxBlockEntity, BlockEntityRenderState> {
    private static final int WRAP_COUNT = 4;
    static final DataTicket<Integer> WRAP_COLOR = DataTicket.create("elayaplus_gift_wrap", Integer.class);
    static final DataTicket<Boolean> OPENED = DataTicket.create("elayaplus_gift_opened", Boolean.class);
    static final Identifier[] TEXTURES = createTextures();

    private static Identifier[] createTextures() {
        Identifier[] textures = new Identifier[4];

        for (int i = 0; i < 4; i++) {
            textures[i] = WinterModule.id("textures/block/gift_box_geo_" + i + ".png");
        }

        return textures;
    }

    public GiftBoxRenderer(Context context) {
        super(context, new DefaultedBlockGeoModel<GiftBoxBlockEntity>(WinterModule.id("gift_box")) {
            public Identifier getTextureResource(GeoRenderState renderState) {
                int wrap = Math.floorMod((Integer)renderState.getOrDefaultGeckolibData(GiftBoxRenderer.WRAP_COLOR, 0), 4);
                return GiftBoxRenderer.TEXTURES[wrap];
            }
        });
    }

    public void addRenderData(GiftBoxBlockEntity animatable, Void relatedObject, BlockEntityRenderState renderState, float partialTick) {
        if (renderState instanceof GeoRenderState) {
            renderState.addGeckolibData(WRAP_COLOR, animatable.getWrapColor());
            renderState.addGeckolibData(OPENED, animatable.isOpened());
        }
    }
}
