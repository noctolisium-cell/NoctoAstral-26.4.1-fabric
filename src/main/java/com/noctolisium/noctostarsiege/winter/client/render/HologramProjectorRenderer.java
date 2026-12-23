package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.block.entity.HologramProjectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class HologramProjectorRenderer extends GeoBlockRenderer<HologramProjectorBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Integer> HOLO_COLOR = DataTicket.create("elayaplus_holo_color", Integer.class);
    private static final DataTicket<String> HOLO_TEXT = DataTicket.create("elayaplus_holo_text", String.class);

    public HologramProjectorRenderer(Context var1) {
        super(var1, new DefaultedBlockGeoModel<HologramProjectorBlockEntity>(WinterModule.id("hologram_projector")) {
            public Identifier getTextureResource(GeoRenderState var1) {
                int var2 = Math.floorMod((Integer)var1.getOrDefaultGeckolibData(HologramProjectorRenderer.HOLO_COLOR, 0), 4);
                return WinterModule.id("textures/block/hologram_projector_geo_" + var2 + ".png");
            }
        });
    }

    public void addRenderData(HologramProjectorBlockEntity var1, Void var2, BlockEntityRenderState var3, float var4) {
        if (var3 instanceof GeoRenderState) {
            var3.addGeckolibData(HOLO_COLOR, var1.getColorIndex());
            var3.addGeckolibData(HOLO_TEXT, var1.getHologramText());
        }
    }

    public void submit(BlockEntityRenderState var1, PoseStack var2, SubmitNodeCollector var3, CameraRenderState var4) {
        super.submit(var1, var2, var3, var4);
        if (var1 instanceof GeoRenderState) {
            String var13 = (String)var1.getOrDefaultGeckolibData(HOLO_TEXT, "");
            if (var13 != null && !var13.isBlank()) {
                int var7 = Math.floorMod((Integer)var1.getOrDefaultGeckolibData(HOLO_COLOR, 0), HologramProjectorBlockEntity.HOLO_HEX.length);
                int var8 = HologramProjectorBlockEntity.HOLO_HEX[var7];
                float var9 = (float)Math.sin(System.currentTimeMillis() % 6283L / 500.0) * 0.06F;
                var2.pushPose();
                var2.translate(0.5F, 1.48F + var9, 0.5F);
                if (var4 != null && var4.orientation != null) {
                    var2.rotate(var4.orientation);
                }

                var2.scale(-0.025F, -0.025F, 0.025F);
                Font var10 = Minecraft.getInstance().font;
                MutableComponent var11 = Component.literal(var13);
                float var12 = -var10.width(var11) / 2.0F;
                var3.submitText(var2, var12, 0.0F, var11.getVisualOrderText(), false, DisplayMode.NORMAL, 15728880, var8 | 0xFF000000, 1140850688, 0);
                var2.popPose();
            }
        }
    }
}
