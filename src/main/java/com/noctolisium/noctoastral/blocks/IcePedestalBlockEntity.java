package com.noctolisium.noctoastral.blocks;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity Ледяного пьедестала (Модуль 09): хранит 1 демонстрационный предмет.
 */
public class IcePedestalBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.ice_pedestal.idle");
    private static final RawAnimation SHIMMER_ANIM = RawAnimation.begin().thenPlay("animation.ice_pedestal.shimmer");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack displayedItem = ItemStack.EMPTY;

    public IcePedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICE_PEDESTAL, pos, state);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("shimmer", SHIMMER_ANIM));
    }

    public void playShimmer() {
        if (level != null && !level.isClientSide()) {
            this.triggerAnim("main", "shimmer");
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public ItemStack getDisplayedItem() {
        return displayedItem;
    }

    public void setDisplayedItem(ItemStack stack) {
        this.displayedItem = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        boolean hasItem = input.getBooleanOr("has_item", true);
        if (!hasItem) {
            this.displayedItem = ItemStack.EMPTY;
        } else {
            this.displayedItem = input.read("displayed_item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        boolean hasItem = !displayedItem.isEmpty();
        output.putBoolean("has_item", hasItem);
        if (hasItem) {
            output.store("displayed_item", ItemStack.CODEC, displayedItem);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
