package com.noctolisium.noctostarsiege.client.renderer;

import com.noctolisium.noctostarsiege.client.model.ScorpionModel;
import com.noctolisium.noctostarsiege.entity.scorpion.ScorpionEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class ScorpionRenderer extends MobRenderer<ScorpionEntity, LivingEntityRenderState, ScorpionModel> {
    private final Identifier texture;

    public ScorpionRenderer(EntityRendererProvider.Context context, Identifier texture) {
        super(context, new ScorpionModel(ScorpionModel.createBodyLayer().bakeRoot()), 0.55f);
        this.texture = texture;
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return this.texture;
    }
}
