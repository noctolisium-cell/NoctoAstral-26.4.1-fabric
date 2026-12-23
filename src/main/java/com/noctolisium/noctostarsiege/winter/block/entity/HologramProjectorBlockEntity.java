package com.noctolisium.noctostarsiege.winter.block.entity;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctostarsiege.winter.registry.WinterBlockEntities;
import com.noctolisium.noctostarsiege.winter.registry.WinterItems;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import com.noctolisium.noctostarsiege.winter.util.WinterEntityHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class HologramProjectorBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final int MAX_TEXT_LENGTH = 64;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.hologram_projector.idle");
    private static final RawAnimation PULSE = RawAnimation.begin().thenPlay("animation.hologram_projector.pulse");
    public static final int[] HOLO_HEX = new int[]{7136511, 16765530, 13143295, 16743514};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String hologramText = "";
    private int colorIndex = 0;

    public HologramProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(WinterBlockEntities.HOLOGRAM_PROJECTOR, pos, state);
    }

    public String getHologramText() {
        return this.hologramText;
    }

    public void setHologramText(String text) {
        this.hologramText = WinterEntityHelper.sanitizeText(text, 64, "");
        this.setChanged();
        this.syncBlock();
    }

    public int getColorIndex() {
        return this.colorIndex;
    }

    public void setColorIndex(int index) {
        this.colorIndex = Math.max(0, Math.min(HOLO_HEX.length - 1, index));
        this.setChanged();
        this.syncBlock();
    }

    public int getColorRgb() {
        return HOLO_HEX[Math.max(0, Math.min(HOLO_HEX.length - 1, this.colorIndex))];
    }

    public void updateHologramDisplay(ServerLevel level) {
        this.setChanged();
        this.syncBlock();
    }

    public void removeHologramDisplay(ServerLevel level) {
    }

    public boolean tryForgeConstellation(ServerLevel level, Player player) {
        boolean hasAll = player.getInventory().countItem(WinterItems.YEAR_SHARD_FLAME) > 0
            && player.getInventory().countItem(WinterItems.YEAR_SHARD_TIDE) > 0
            && player.getInventory().countItem(WinterItems.YEAR_SHARD_ECHO) > 0
            && player.getInventory().countItem(WinterItems.YEAR_SHARD_STORM) > 0;
        if (!hasAll) {
            return false;
        } else {
            if (!player.getAbilities().instabuild) {
                consumeOne(player, WinterItems.YEAR_SHARD_FLAME);
                consumeOne(player, WinterItems.YEAR_SHARD_TIDE);
                consumeOne(player, WinterItems.YEAR_SHARD_ECHO);
                consumeOne(player, WinterItems.YEAR_SHARD_STORM);
            }

            BlockPos pos = this.getBlockPos();
            level.sendParticles(WinterParticles.WINTER_STAR, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5, 32, 0.7, 0.7, 0.7, 0.08);
            level.sendParticles(WinterParticles.CELESTIAL_RING, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, 16, 0.5, 0.4, 0.5, 0.05);
            level.playSound(null, pos, WinterSounds.WINTER_CONSTELLATION_FORGE, SoundSource.BLOCKS, 1.0F, 1.0F);
            ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5, new ItemStack(WinterItems.YEAR_SHARD_CONSTELLATION));
            item.setGlowingTag(true);
            item.setDeltaMovement(0.0, 0.16, 0.0);
            level.addFreshEntity(item);
            this.playPulseAnimation();
            return true;
        }
    }

    private static void consumeOne(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                stack.shrink(1);
                return;
            }
        }
    }

    private void syncBlock() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public void playPulseAnimation() {
        this.triggerAnim("main", "pulse");
    }

    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("HologramText", this.hologramText);
        output.putInt("ColorIndex", this.colorIndex);
    }

    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.hologramText = WinterEntityHelper.sanitizeText(input.getStringOr("HologramText", ""), 64, "");
        this.colorIndex = Math.max(0, Math.min(HOLO_HEX.length - 1, input.getIntOr("ColorIndex", 0)));
    }

    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public CompoundTag getUpdateTag(Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController("main", state -> state.setAndContinue(IDLE)).triggerableAnim("pulse", PULSE));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
