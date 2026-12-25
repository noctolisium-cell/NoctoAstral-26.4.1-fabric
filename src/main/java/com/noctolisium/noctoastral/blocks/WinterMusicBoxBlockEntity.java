package com.noctolisium.noctoastral.blocks;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity Зимней музыкальной шкатулки (Модуль 09): хранит индекс выбранной мелодии.
 */
public class WinterMusicBoxBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int TRACK_COUNT = 3;
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WIND_AND_PLAY = RawAnimation.begin().thenPlay("play").thenLoop("playing");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int trackIndex = 0;

    public WinterMusicBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINTER_MUSIC_BOX, pos, state);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<WinterMusicBoxBlockEntity>("main", state ->
                state.setAndContinue(getBlockState().getValue(WinterMusicBoxBlock.PLAYING) ? WIND_AND_PLAY : IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public int nextTrack() {
        trackIndex = (trackIndex + 1) % TRACK_COUNT;
        setChanged();
        return trackIndex;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.trackIndex = input.getIntOr("track_index", 0) % TRACK_COUNT;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("track_index", trackIndex);
    }
}
