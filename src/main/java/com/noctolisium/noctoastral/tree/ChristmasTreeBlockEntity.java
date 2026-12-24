package com.noctolisium.noctoastral.tree;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctoastral.blocks.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity Наряжаемой ёлки (Модуль 08).
 * На сервере не тикает (TPS = 0), хранит и синхронизирует ChristmasTreeConfig.
 */
public class ChristmasTreeBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.custom_christmas_tree.idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private ChristmasTreeConfig config = ChristmasTreeConfig.classicPreset();

    public ChristmasTreeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHRISTMAS_TREE, pos, state);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ChristmasTreeBlockEntity>("main", state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("celebrate", RawAnimation.begin().thenPlay("animation.custom_christmas_tree.celebrate")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public ChristmasTreeConfig getConfig() {
        return config;
    }

    public void setConfig(ChristmasTreeConfig config) {
        this.config = config != null ? config : ChristmasTreeConfig.classicPreset();
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState cur = level.getBlockState(worldPosition);
            boolean lit = this.config.isLit();
            if (cur.hasProperty(CustomizableChristmasTreeBlock.LIT) && cur.getValue(CustomizableChristmasTreeBlock.LIT) != lit) {
                level.setBlock(worldPosition, cur.setValue(CustomizableChristmasTreeBlock.LIT, lit), 3);
            }
            BlockPos upper = worldPosition.above();
            BlockState upState = level.getBlockState(upper);
            if (upState.hasProperty(CustomizableChristmasTreeBlock.LIT) && upState.getValue(CustomizableChristmasTreeBlock.LIT) != lit) {
                level.setBlock(upper, upState.setValue(CustomizableChristmasTreeBlock.LIT, lit), 3);
            }
            level.sendBlockUpdated(worldPosition, cur, level.getBlockState(worldPosition), 3);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.config = ChristmasTreeConfig.fromJson(input.getStringOr("tree_config", ""));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("tree_config", this.config.toJson());
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("tree_config", this.config.toJson());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
