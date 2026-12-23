package com.noctolisium.noctostarsiege.elaya.client;

import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import com.noctolisium.noctostarsiege.elaya.item.ArilaSparkFlameItem;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import net.minecraft.resources.Identifier;

/**
 * 3D-рендерер Искры Арилы: Пламя (GeckoLib 5.6, Vulkan + OpenGL safe, бинарная альфа).
 */
public class ArilaSparkFlameRenderer extends GeoItemRenderer<ArilaSparkFlameItem> {
    private static final Identifier TEXTURE = WinterModule.id("textures/item/year_shard_flame.png");

    public ArilaSparkFlameRenderer() {
        super(new DefaultedItemGeoModel<ArilaSparkFlameItem>(ElayaModule.id("arila_spark_flame")) {
            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return TEXTURE;
            }
        });
        this.withRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
