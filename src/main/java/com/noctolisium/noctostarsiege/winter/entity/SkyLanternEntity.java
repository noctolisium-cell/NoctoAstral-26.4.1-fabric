package com.noctolisium.noctostarsiege.winter.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class SkyLanternEntity extends Entity implements GeoEntity {
    private static final int MAX_LIFE_TICKS = 420;
    private static final int FADE_START_TICKS = 390;
    private static final RawAnimation ANIM_RISE = RawAnimation.begin().thenLoop("rise_sway");
    private static final RawAnimation ANIM_FADE = RawAnimation.begin().thenPlay("fade_out");
    private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(SkyLanternEntity.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int lifeTicks = 0;
    private double windX;
    private double windZ;

    public SkyLanternEntity(EntityType<? extends SkyLanternEntity> var1, Level var2) {
        super(var1, var2);
        this.noPhysics = true;
        this.windX = (var2.getRandom().nextDouble() - 0.5) * 0.028;
        this.windZ = (var2.getRandom().nextDouble() - 0.5) * 0.028;
    }

    protected void defineSynchedData(Builder var1) {
        var1.define(FADING, false);
    }

    public void tick() {
        super.tick();
        this.lifeTicks++;
        double var1 = Math.sin(this.lifeTicks * 0.06) * 0.012;
        double var3 = Math.cos(this.lifeTicks * 0.045) * 0.012;
        this.setPos(this.getX() + this.windX + var1, this.getY() + 0.055, this.getZ() + this.windZ + var3);
        if (this.level().isClientSide()) {
            if (this.lifeTicks % 5 == 0) {
                this.level()
                    .addParticle(
                        WinterParticles.LANTERN_SPARK,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.16,
                        this.getY() + 0.08,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.16,
                        0.0,
                        -0.015,
                        0.0
                    );
            }
        } else {
            if (this.lifeTicks == 390) {
                this.entityData.set(FADING, true);
            }

            if (this.lifeTicks >= 420 || this.getY() > this.level().getMaxY() + 18) {
                this.discard();
            }
        }
    }

    public boolean hurtServer(ServerLevel var1, DamageSource var2, float var3) {
        return false;
    }

    protected void readAdditionalSaveData(ValueInput var1) {
        this.lifeTicks = var1.getIntOr("LifeTicks", 0);
        this.windX = var1.getDoubleOr("WindX", 0.0);
        this.windZ = var1.getDoubleOr("WindZ", 0.0);
    }

    protected void addAdditionalSaveData(ValueOutput var1) {
        var1.putInt("LifeTicks", this.lifeTicks);
        var1.putDouble("WindX", this.windX);
        var1.putDouble("WindZ", this.windZ);
    }

    public void registerControllers(ControllerRegistrar var1) {
        var1.add(
            new AnimationController(
                "main", var1x -> Boolean.TRUE.equals(this.entityData.get(FADING)) ? var1x.setAndContinue(ANIM_FADE) : var1x.setAndContinue(ANIM_RISE)
            )
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
