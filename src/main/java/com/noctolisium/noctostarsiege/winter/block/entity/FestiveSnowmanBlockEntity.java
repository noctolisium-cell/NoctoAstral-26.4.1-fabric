package com.noctolisium.noctostarsiege.winter.block.entity;

import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.noctolisium.noctostarsiege.winter.registry.WinterBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class FestiveSnowmanBlockEntity extends AbstractWinterGeoBlockEntity {
    public static final int SCARF_COUNT = 5;
    public static final int HAT_COUNT = 4;
    private static final String MAIN_CONTROLLER = "main";
    private static final String WAVE_TRIGGER = "wave";
    private static final String CELEBRATE_TRIGGER = "celebrate";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.festive_snowman.idle");
    private static final RawAnimation WAVE = RawAnimation.begin().thenPlay("animation.festive_snowman.wave");
    private static final RawAnimation CELEBRATE = RawAnimation.begin().thenPlay("animation.festive_snowman.celebrate");
    private int scarfStyle = 0;
    private int hatStyle = 0;

    public FestiveSnowmanBlockEntity(BlockPos pos, BlockState state) {
        super(WinterBlockEntities.FESTIVE_SNOWMAN, pos, state, IDLE, "wave", WAVE);
    }

    public int getScarfStyle() {
        return this.scarfStyle;
    }

    public void setScarfStyle(int style) {
        int normalized = Math.floorMod(style, 5);
        if (this.scarfStyle != normalized) {
            this.scarfStyle = normalized;
            this.syncBlock();
            this.playCelebrateAnimation();
        }
    }

    public int getHatStyle() {
        return this.hatStyle;
    }

    public void setHatStyle(int style) {
        int normalized = Math.floorMod(style, 4);
        if (this.hatStyle != normalized) {
            this.hatStyle = normalized;
            this.syncBlock();
            this.playCelebrateAnimation();
        }
    }

    public void playWaveAnimation() {
        this.triggerAnim("main", "wave");
    }

    public void playCelebrateAnimation() {
        this.triggerAnim("main", "celebrate");
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController("main", state -> state.setAndContinue(IDLE)).triggerableAnim("wave", WAVE).triggerableAnim("celebrate", CELEBRATE)
        );
    }

    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("ScarfStyle", this.scarfStyle);
        output.putInt("HatStyle", this.hatStyle);
    }

    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.scarfStyle = Math.floorMod(input.getIntOr("ScarfStyle", 0), 5);
        this.hatStyle = Math.floorMod(input.getIntOr("HatStyle", 0), 4);
    }
}
