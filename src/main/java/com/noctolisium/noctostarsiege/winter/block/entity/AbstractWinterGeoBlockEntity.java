package com.noctolisium.noctostarsiege.winter.block.entity;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractWinterGeoBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final String DEFAULT_CONTROLLER = "main";
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RawAnimation idleAnimation;
    @Nullable
    private final String triggerName;
    @Nullable
    private final RawAnimation triggerAnimation;

    protected AbstractWinterGeoBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state,
        RawAnimation idleAnimation,
        @Nullable String triggerName,
        @Nullable RawAnimation triggerAnimation
    ) {
        super(type, pos, state);
        this.idleAnimation = idleAnimation;
        this.triggerName = triggerName;
        this.triggerAnimation = triggerAnimation;
    }

    protected void syncBlock() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public CompoundTag getUpdateTag(Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void registerControllers(ControllerRegistrar controllers) {
        AnimationController<AbstractWinterGeoBlockEntity> controller = new AnimationController("main", state -> state.setAndContinue(this.idleAnimation));
        if (this.triggerName != null && this.triggerAnimation != null) {
            controller.triggerableAnim(this.triggerName, this.triggerAnimation);
        }

        controllers.add(controller);
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
