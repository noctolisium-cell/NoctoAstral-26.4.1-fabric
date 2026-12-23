package com.noctolisium.noctostarsiege.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity Зимней музыкальной шкатулки (Модуль 09): хранит индекс выбранной мелодии.
 */
public class WinterMusicBoxBlockEntity extends BlockEntity {
    public static final int TRACK_COUNT = 3;
    private int trackIndex = 0;

    public WinterMusicBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINTER_MUSIC_BOX, pos, state);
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
