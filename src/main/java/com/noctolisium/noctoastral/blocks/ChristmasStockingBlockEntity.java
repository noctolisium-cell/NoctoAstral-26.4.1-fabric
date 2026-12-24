package com.noctolisium.noctoastral.blocks;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntity Новогоднего носка (Модуль 09): 1 слот тайного подарка, владелец и имя дарителя.
 */
public class ChristmasStockingBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.christmas_stocking.idle");
    private static final RawAnimation JINGLE_ANIM = RawAnimation.begin().thenPlay("animation.christmas_stocking.jingle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack storedItem = ItemStack.EMPTY;
    private String ownerUuid = "";
    private String senderName = "";

    public ChristmasStockingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHRISTMAS_STOCKING, pos, state);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ChristmasStockingBlockEntity>("main", state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("jingle", JINGLE_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public ItemStack getStoredItem() {
        return storedItem;
    }

    public void setStoredItem(ItemStack stack, String senderName) {
        this.storedItem = stack.copy();
        this.senderName = senderName == null ? "" : senderName;
        setChanged();
    }

    public ItemStack takeStoredItem() {
        ItemStack out = this.storedItem.copy();
        this.storedItem = ItemStack.EMPTY;
        this.senderName = "";
        setChanged();
        return out;
    }

    public String getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(String ownerUuid) {
        this.ownerUuid = ownerUuid == null ? "" : ownerUuid;
        setChanged();
    }

    public String getSenderName() {
        return senderName;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.ownerUuid = input.getStringOr("owner_uuid", "");
        this.senderName = input.getStringOr("sender_name", "");
        this.storedItem = input.read("gift_item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("owner_uuid", ownerUuid);
        output.putString("sender_name", senderName);
        if (!storedItem.isEmpty()) {
            output.store("gift_item", ItemStack.CODEC, storedItem);
        }
    }
}
