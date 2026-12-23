package com.noctolisium.noctostarsiege.crate;

import com.noctolisium.noctostarsiege.blocks.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity главного блока сундука-монумента 2x2x2 (Модуль 06).
 */
public class CrateMonumentBlockEntity extends BlockEntity {
    private String crateType = "winter_2026";
    private long lastEffectStartMs = 0L;
    private int lastEffectColorRgb = 0x5CE1E6;

    public CrateMonumentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRATE_MONUMENT, pos, state);
        if (state.getBlock() instanceof CrateMonumentBlock cmb) {
            this.crateType = cmb.getDefaultCrateType();
        }
    }

    public String getCrateType() {
        return crateType;
    }

    public void setCrateType(String crateType) {
        this.crateType = crateType;
        setChanged();
    }

    public void triggerClientEffect(int colorRgb) {
        this.lastEffectStartMs = System.currentTimeMillis();
        this.lastEffectColorRgb = colorRgb;
    }

    public long getLastEffectStartMs() {
        return lastEffectStartMs;
    }

    public int getLastEffectColorRgb() {
        return lastEffectColorRgb;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String saved = input.getStringOr("crate_type", "");
        if (!saved.isEmpty()) {
            this.crateType = saved;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("crate_type", crateType);
    }
}
