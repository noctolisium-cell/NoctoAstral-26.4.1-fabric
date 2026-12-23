package com.noctolisium.noctostarsiege.winter.client.render;

import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.item.YearShardItem;
import net.minecraft.resources.Identifier;

public class YearShardRenderer extends GeoItemRenderer<YearShardItem> {
    public YearShardRenderer(final YearShardItem.Element var1) {
        super(
            new DefaultedItemGeoModel<YearShardItem>(WinterModule.id(var1 == YearShardItem.Element.CONSTELLATION ? "year_shard_constellation" : "year_shard")) {
                public Identifier getTextureResource(GeoRenderState var1x) {
                    return WinterModule.id("textures/item/year_shard_" + var1.getId() + ".png");
                }
            }
        );
        this.withRenderLayer(new AutoGlowingGeoLayer(this));
    }
}
