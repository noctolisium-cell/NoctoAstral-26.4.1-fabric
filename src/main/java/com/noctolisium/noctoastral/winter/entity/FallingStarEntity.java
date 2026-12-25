package com.noctolisium.noctoastral.winter.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctoastral.winter.item.YearShardItem;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.registry.WinterSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class FallingStarEntity extends Entity implements GeoEntity {
    private static final RawAnimation ANIM_SPIN = RawAnimation.begin().thenLoop("fall_spin");
    private static final EntityDataAccessor<Integer> ELEMENT_ID = SynchedEntityData.defineId(FallingStarEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions FLAME_GLOW = new DustParticleOptions(0xFF8C32, 2.0F);
    private static final DustParticleOptions FLAME_CORE = new DustParticleOptions(0xFFE484, 1.35F);
    private static final DustParticleOptions TIDE_GLOW = new DustParticleOptions(0x3CE0FF, 2.0F);
    private static final DustParticleOptions TIDE_CORE = new DustParticleOptions(0xC2F7FF, 1.35F);
    private static final DustParticleOptions ECHO_GLOW = new DustParticleOptions(0x0B3D4D, 2.0F);
    private static final DustParticleOptions ECHO_CORE = new DustParticleOptions(0x29F0E3, 1.35F);
    private static final DustParticleOptions STORM_GLOW = new DustParticleOptions(0x4CFFB8, 2.0F);
    private static final DustParticleOptions STORM_CORE = new DustParticleOptions(0xA6F2FF, 1.35F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ageTicks = 0;

    public FallingStarEntity(EntityType<? extends FallingStarEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(ELEMENT_ID, 0);
    }

    public int getElementId() {
        Integer id = (Integer)this.entityData.get(ELEMENT_ID);
        return id == null ? 0 : id;
    }

    public YearShardItem.Element getElement() {
        return switch (this.getElementId()) {
            case 1 -> YearShardItem.Element.TIDE;
            case 2 -> YearShardItem.Element.ECHO;
            case 3 -> YearShardItem.Element.STORM;
            default -> YearShardItem.Element.FLAME;
        };
    }

    public void setElement(YearShardItem.Element element) {
        int id = switch (element) {
            case TIDE -> 1;
            case ECHO -> 2;
            case STORM -> 3;
            default -> 0;
        };
        this.entityData.set(ELEMENT_ID, id);
    }

    private SimpleParticleType getTrailParticle() {
        return switch (this.getElement()) {
            case TIDE -> WinterParticles.WINTER_SNOWFLAKE;
            case ECHO -> ParticleTypes.SCULK_SOUL;
            case STORM -> WinterParticles.WINTER_SPARK;
            case FLAME -> WinterParticles.LANTERN_SPARK;
            default -> WinterParticles.WINTER_STAR;
        };
    }

    private DustParticleOptions getGlowDust() {
        return switch (this.getElement()) {
            case TIDE -> TIDE_GLOW;
            case ECHO -> ECHO_GLOW;
            case STORM -> STORM_GLOW;
            default -> FLAME_GLOW;
        };
    }

    private DustParticleOptions getCoreDust() {
        return switch (this.getElement()) {
            case TIDE -> TIDE_CORE;
            case ECHO -> ECHO_CORE;
            case STORM -> STORM_CORE;
            default -> FLAME_CORE;
        };
    }

    public void tick() {
        super.tick();
        this.ageTicks++;
        Vec3 oldPos = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 nextPos = oldPos.add(motion);
        if (this.level().isClientSide()) {
            this.setPos(nextPos.x, nextPos.y, nextPos.z);
            DustParticleOptions glowDust = this.getGlowDust();
            DustParticleOptions coreDust = this.getCoreDust();
            SimpleParticleType elemParticle = this.getTrailParticle();

            // Плотный кометный шлейф из 5 интерполированных точек вдоль вектора падения
            int steps = 5;
            for (int i = 0; i < steps; i++) {
                double frac = i / (double) steps;
                double px = oldPos.x + (nextPos.x - oldPos.x) * frac;
                double py = oldPos.y + (nextPos.y - oldPos.y) * frac;
                double pz = oldPos.z + (nextPos.z - oldPos.z) * frac;

                this.level().addParticle(
                    coreDust,
                    px + (this.random.nextDouble() - 0.5) * 0.14,
                    py + (this.random.nextDouble() - 0.5) * 0.14,
                    pz + (this.random.nextDouble() - 0.5) * 0.14,
                    -motion.x * 0.08,
                    0.015,
                    -motion.z * 0.08
                );
                this.level().addParticle(
                    glowDust,
                    px + (this.random.nextDouble() - 0.5) * 0.38,
                    py + (this.random.nextDouble() - 0.5) * 0.38,
                    pz + (this.random.nextDouble() - 0.5) * 0.38,
                    -motion.x * 0.14,
                    0.025,
                    -motion.z * 0.14
                );
                if (i % 2 == 0) {
                    this.level().addParticle(
                        elemParticle,
                        px + (this.random.nextDouble() - 0.5) * 0.45,
                        py + (this.random.nextDouble() - 0.5) * 0.45,
                        pz + (this.random.nextDouble() - 0.5) * 0.45,
                        -motion.x * 0.18 + (this.random.nextDouble() - 0.5) * 0.06,
                        0.03,
                        -motion.z * 0.18 + (this.random.nextDouble() - 0.5) * 0.06
                    );
                }
            }

            // Искры звёздной пыли и сияющие блики в хвосте кометы (для Эха — скалк-эффекты)
            boolean isEcho = this.getElement() == YearShardItem.Element.ECHO;
            this.level().addParticle(
                isEcho ? ParticleTypes.SCULK_CHARGE_POP : WinterParticles.STARDUST_MOTE,
                oldPos.x + (this.random.nextDouble() - 0.5) * 0.5,
                oldPos.y + (this.random.nextDouble() - 0.5) * 0.5,
                oldPos.z + (this.random.nextDouble() - 0.5) * 0.5,
                -motion.x * 0.1,
                0.03,
                -motion.z * 0.1
            );
            this.level().addParticle(
                isEcho ? ParticleTypes.SCULK_SOUL : WinterParticles.WINTER_STAR,
                nextPos.x + (this.random.nextDouble() - 0.5) * 0.3,
                nextPos.y + (this.random.nextDouble() - 0.5) * 0.3,
                nextPos.z + (this.random.nextDouble() - 0.5) * 0.3,
                0.0,
                0.03,
                0.0
            );
            if ((this.ageTicks & 1) == 0) {
                this.level().addParticle(
                    isEcho ? ParticleTypes.SCULK_CHARGE_POP : ParticleTypes.END_ROD,
                    oldPos.x,
                    oldPos.y,
                    oldPos.z,
                    -motion.x * 0.16,
                    0.01,
                    -motion.z * 0.16
                );
            }
        } else {
            ServerLevel serverLevel = (ServerLevel) this.level();
            if (this.ageTicks == 2) {
                serverLevel.playSound(null, this.blockPosition(), WinterSounds.STARFALL_WHOOSH, SoundSource.WEATHER, 1.4F, 0.9F + this.random.nextFloat() * 0.25F);
            }

            // Серверные дальние частицы для яркой видимости падающей звезды издалека
            if ((this.ageTicks & 1) == 0) {
                serverLevel.sendParticles(this.getGlowDust(), oldPos.x, oldPos.y, oldPos.z, 3, 0.18, 0.18, 0.18, 0.02);
                serverLevel.sendParticles(this.getTrailParticle(), oldPos.x, oldPos.y, oldPos.z, 2, 0.25, 0.25, 0.25, 0.04);
            }

            if (this.ageTicks <= 200 && !(nextPos.y < serverLevel.getMinY())) {
                BlockHitResult hit = serverLevel.clip(new ClipContext(oldPos, nextPos, Block.COLLIDER, Fluid.NONE, this));
                if (hit.getType() == Type.BLOCK) {
                    Vec3 loc = hit.getLocation();
                    this.setPos(loc.x, loc.y, loc.z);
                    this.onImpact(serverLevel, loc);
                } else {
                    this.setPos(nextPos.x, nextPos.y, nextPos.z);
                }
            } else {
                this.discard();
            }
        }
    }

    private void onImpact(ServerLevel serverLevel, Vec3 impactPos) {
        YearShardItem.Element element = this.getElement();

        SoundEvent sound = switch (element) {
            case TIDE -> WinterSounds.STARFALL_IMPACT_TIDE;
            case ECHO -> WinterSounds.STARFALL_IMPACT_ECHO;
            case STORM -> WinterSounds.STARFALL_IMPACT_STORM;
            default -> WinterSounds.STARFALL_IMPACT_FLAME;
        };
        serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.WEATHER, 1.35F, 1.0F);

        DustParticleOptions glowDust = this.getGlowDust();
        DustParticleOptions coreDust = this.getCoreDust();
        SimpleParticleType elemParticle = this.getTrailParticle();

        // Ударная волна кольцом по земле
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0 * i) / 24.0;
            double rx = impactPos.x + Math.cos(angle) * 0.9;
            double rz = impactPos.z + Math.sin(angle) * 0.9;
            serverLevel.sendParticles(i % 2 == 0 ? glowDust : coreDust, rx, impactPos.y + 0.35, rz, 2, 0.12, 0.1, 0.12, 0.04);
            if (i % 3 == 0) {
                serverLevel.sendParticles(elemParticle, rx, impactPos.y + 0.45, rz, 1, 0.15, 0.15, 0.15, 0.08);
            }
        }

        boolean isEcho = element == YearShardItem.Element.ECHO;
        // Световой столб вверх, чтобы место падения осколка было видно издалека
        for (int h = 0; h < 12; h++) {
            double py = impactPos.y + 0.35 + h * 0.32;
            serverLevel.sendParticles(coreDust, impactPos.x, py, impactPos.z, 2, 0.18, 0.08, 0.18, 0.02);
            if (h % 2 == 0) {
                serverLevel.sendParticles(isEcho ? ParticleTypes.SCULK_SOUL : WinterParticles.WINTER_STAR, impactPos.x, py, impactPos.z, 2, 0.25, 0.12, 0.25, 0.04);
                serverLevel.sendParticles(isEcho ? ParticleTypes.SCULK_CHARGE_POP : WinterParticles.STARDUST_MOTE, impactPos.x, py, impactPos.z, 2, 0.3, 0.15, 0.3, 0.03);
            }
        }
        if (isEcho) {
            serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, impactPos.x, impactPos.y + 0.8, impactPos.z, 1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ParticleTypes.SCULK_CHARGE_POP, impactPos.x, impactPos.y + 0.6, impactPos.z, 24, 0.7, 0.9, 0.7, 0.08);
            serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, impactPos.x, impactPos.y + 0.5, impactPos.z, 26, 0.9, 0.55, 0.9, 0.07);
        } else {
            serverLevel.sendParticles(ParticleTypes.END_ROD, impactPos.x, impactPos.y + 0.6, impactPos.z, 18, 0.6, 0.9, 0.6, 0.08);
            serverLevel.sendParticles(elemParticle, impactPos.x, impactPos.y + 0.5, impactPos.z, 28, 0.9, 0.55, 0.9, 0.1);
        }

        FloatingYearShardManager.spawnFloatingShard(serverLevel, impactPos, element);
        this.discard();
    }

    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(ELEMENT_ID, input.getIntOr("ElementId", 0));
        this.ageTicks = input.getIntOr("AgeTicks", 0);
    }

    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("ElementId", this.getElementId());
        output.putInt("AgeTicks", this.ageTicks);
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController("main", state -> state.setAndContinue(ANIM_SPIN)));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
