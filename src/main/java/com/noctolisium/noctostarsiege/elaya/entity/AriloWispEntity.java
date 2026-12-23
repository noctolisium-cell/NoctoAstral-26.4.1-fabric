package com.noctolisium.noctostarsiege.elaya.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.level.Level;
import net.tslat.smartbrainlib.api.SmartBrainOwner;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;

import java.util.List;
import java.util.UUID;

/**
 * Огонёк Арилы — нативная сущность на GeckoLib 5.6 + SmartBrainLib 2.0.4.
 */
public class AriloWispEntity extends PathfinderMob implements GeoEntity, SmartBrainOwner<AriloWispEntity> {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.arilo_wisp.idle");
    private static final RawAnimation INTERCEPT_ANIM = RawAnimation.begin().thenPlay("animation.arilo_wisp.intercept");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;

    public AriloWispEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    @Override
    public List<? extends ExtendedSensor<? extends AriloWispEntity>> getSensors(AriloWispEntity entity) {
        return List.of();
    }

    @Override
    public List<BehaviorControl<? super AriloWispEntity>> getAlwaysRunningBehaviours(AriloWispEntity entity) {
        return List.of();
    }

    @Override
    public List<BehaviorControl<? super AriloWispEntity>> getIdleBehaviours(AriloWispEntity entity) {
        return List.of();
    }

    @Override
    public List<BehaviorControl<? super AriloWispEntity>> getFightingBehaviours(AriloWispEntity entity) {
        return List.of();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("intercept", INTERCEPT_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
