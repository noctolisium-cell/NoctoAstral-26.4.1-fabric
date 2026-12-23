package com.noctolisium.noctostarsiege.winter.block.entity;

import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.noctolisium.noctostarsiege.winter.registry.WinterBlockEntities;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import com.noctolisium.noctostarsiege.winter.util.WinterEntityHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class GiftBoxBlockEntity extends AbstractWinterGeoBlockEntity {
    public static final int WRAP_COUNT = 4;
    private static final int MAX_WISH_LENGTH = 100;
    private static final String DEFAULT_WISH = "Счастливого Нового года!";
    private static final String MAIN_CONTROLLER = "main";
    private static final String OPEN_TRIGGER = "open";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.gift_box.idle");
    private static final RawAnimation OPENED_IDLE = RawAnimation.begin().thenLoop("animation.gift_box.opened_idle");
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlay("animation.gift_box.open");
    private String senderName = "";
    private String wishNote = "Счастливого Нового года!";
    private int wrapColor = 0;
    private boolean opened = false;
    private ItemStack giftItem = ItemStack.EMPTY;

    public GiftBoxBlockEntity(BlockPos pos, BlockState state) {
        super(WinterBlockEntities.GIFT_BOX, pos, state, IDLE, "open", OPEN);
    }

    public String getSenderName() {
        return this.senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName == null ? "" : senderName;
        this.syncBlock();
    }

    public String getWishNote() {
        return this.wishNote;
    }

    public void setWishNote(String wishNote) {
        this.wishNote = WinterEntityHelper.sanitizeText(wishNote, 100, "");
        this.syncBlock();
    }

    public int getWrapColor() {
        return this.wrapColor;
    }

    public void setWrapColor(int wrapColor) {
        int normalized = Math.floorMod(wrapColor, 4);
        if (this.wrapColor != normalized) {
            this.wrapColor = normalized;
            this.syncBlock();
        }
    }

    public boolean isOpened() {
        return this.opened;
    }

    public ItemStack getGiftItem() {
        return this.giftItem;
    }

    public boolean hasGiftItem() {
        return !this.giftItem.isEmpty();
    }

    public String getGiftItemSummary() {
        if (this.giftItem.isEmpty()) {
            return "";
        } else {
            String name = this.giftItem.getHoverName().getString();
            return this.giftItem.getCount() > 1 ? name + " x" + this.giftItem.getCount() : name;
        }
    }

    public void setGiftItem(ItemStack stack) {
        this.giftItem = stack == null ? ItemStack.EMPTY : stack.copy();
        if (!this.giftItem.isEmpty()) {
            this.opened = false;
        }

        this.syncBlock();
    }

    public ItemStack takeGiftItem() {
        ItemStack copy = this.giftItem.copy();
        this.giftItem = ItemStack.EMPTY;
        this.syncBlock();
        return copy;
    }

    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && !this.level.isClientSide() && !this.giftItem.isEmpty()) {
            ItemStack drop = this.giftItem.copy();
            this.giftItem = ItemStack.EMPTY;
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
        }
    }

    public boolean tryPackFromMainHand(ServerPlayer player, Level level, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        if (this.hasGiftItem()) {
            player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_already_packed", new Object[]{this.getGiftItemSummary()}));
            return false;
        } else if (held.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_hold_item"));
            return false;
        } else {
            this.setGiftItem(held.copy());
            this.setSenderName(player.getScoreboardName());
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }

            level.playSound(null, pos, WinterSounds.COSMETIC_AURA_EQUIP, SoundSource.BLOCKS, 0.85F, 1.15F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(WinterParticles.WINTER_SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 14, 0.28, 0.22, 0.28, 0.02);
                serverLevel.sendParticles(WinterParticles.WINTER_STAR, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 8, 0.22, 0.18, 0.22, 0.02);
            }

            player.sendSystemMessage(Component.translatable("message.elayaplus_winter.gift_packed", new Object[]{this.getGiftItemSummary()}));
            return true;
        }
    }

    public void triggerOpen() {
        this.opened = true;
        this.syncBlock();
        this.triggerAnim("main", "open");
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                WinterParticles.WINTER_STAR,
                this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.9,
                this.worldPosition.getZ() + 0.5,
                16,
                0.3,
                0.25,
                0.3,
                0.06
            );
            serverLevel.sendParticles(
                WinterParticles.WINTER_SNOWFLAKE,
                this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.95,
                this.worldPosition.getZ() + 0.5,
                14,
                0.32,
                0.28,
                0.32,
                0.04
            );
        }
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController("main", state -> this.opened && !this.hasGiftItem() ? state.setAndContinue(OPENED_IDLE) : state.setAndContinue(IDLE))
                .triggerableAnim("open", OPEN)
        );
    }

    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("SenderName", this.senderName);
        output.putString("WishNote", this.wishNote);
        output.putInt("WrapColor", this.wrapColor);
        output.putBoolean("Opened", this.opened);
        if (!this.giftItem.isEmpty()) {
            output.store("GiftItem", ItemStack.CODEC, this.giftItem);
        }
    }

    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.senderName = input.getStringOr("SenderName", "");
        this.wishNote = input.getStringOr("WishNote", "Счастливого Нового года!");
        this.wrapColor = Math.floorMod(input.getIntOr("WrapColor", 0), 4);
        this.opened = input.getBooleanOr("Opened", false);
        this.giftItem = input.read("GiftItem", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
