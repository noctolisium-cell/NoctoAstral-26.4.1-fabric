package com.noctolisium.noctostarsiege.winter.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctostarsiege.winter.item.YearShardItem;
import com.noctolisium.noctostarsiege.winter.registry.WinterItems;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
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
            case ECHO -> WinterParticles.CELESTIAL_RING;
            case STORM -> WinterParticles.WINTER_SPARK;
            case FLAME -> WinterParticles.LANTERN_SPARK;
            default -> WinterParticles.WINTER_STAR;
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
            this.level()
                .addParticle(
                    this.getTrailParticle(),
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.25,
                    this.getY() + (this.random.nextDouble() - 0.5) * 0.25,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.25,
                    -motion.x * 0.12,
                    0.02,
                    -motion.z * 0.12
                );
        } else {
            if (this.ageTicks == 2) {
                this.level()
                    .playSound(null, this.blockPosition(), WinterSounds.STARFALL_WHOOSH, SoundSource.WEATHER, 1.4F, 0.9F + this.random.nextFloat() * 0.25F);
            }

            if (this.ageTicks <= 200 && !(nextPos.y < this.level().getMinY())) {
                BlockHitResult hit = this.level().clip(new ClipContext(oldPos, nextPos, Block.COLLIDER, Fluid.NONE, this));
                if (hit.getType() == Type.BLOCK) {
                    Vec3 loc = hit.getLocation();
                    this.setPos(loc.x, loc.y, loc.z);
                    this.onImpact((ServerLevel)this.level(), loc);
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
        serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.WEATHER, 1.25F, 1.0F);
        serverLevel.sendParticles(this.getTrailParticle(), impactPos.x, impactPos.y + 0.35, impactPos.z, 20, 0.8, 0.45, 0.8, 0.08);
        serverLevel.sendParticles(WinterParticles.WINTER_STAR, impactPos.x, impactPos.y + 0.45, impactPos.z, 10, 0.5, 0.35, 0.5, 0.05);

        ItemStack stack = switch (element) {
            case TIDE -> new ItemStack(WinterItems.YEAR_SHARD_TIDE);
            case ECHO -> new ItemStack(WinterItems.YEAR_SHARD_ECHO);
            case STORM -> new ItemStack(WinterItems.YEAR_SHARD_STORM);
            default -> new ItemStack(WinterItems.YEAR_SHARD_FLAME);
        };
        ItemEntity item = new ItemEntity(serverLevel, impactPos.x, impactPos.y + 0.45, impactPos.z, stack);
        item.setGlowingTag(true);
        item.setDeltaMovement(0.0, 0.18, 0.0);
        serverLevel.addFreshEntity(item);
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
