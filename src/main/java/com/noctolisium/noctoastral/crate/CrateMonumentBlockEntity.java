package com.noctolisium.noctoastral.crate;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctoastral.blocks.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity главного блока сундука-монумента 2x2x2 (Модуль 06).
 */
public class CrateMonumentBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private String crateType = "winter_2026";
    private long lastEffectStartMs = 0L;
    private int lastEffectColorRgb = 0x5CE1E6;

    public CrateMonumentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRATE_MONUMENT, pos, state);
        if (state.getBlock() instanceof CrateMonumentBlock cmb) {
            this.crateType = cmb.getDefaultCrateType();
        }
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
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
