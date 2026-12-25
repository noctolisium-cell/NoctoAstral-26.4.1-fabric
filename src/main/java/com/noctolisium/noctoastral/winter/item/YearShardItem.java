package com.noctolisium.noctoastral.winter.item;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.registry.WinterSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class YearShardItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_ACTIVATE = RawAnimation.begin().thenPlay("activate");
    public static Function<YearShardItem.Element, Supplier<GeoRenderProvider>> clientRendererFactory = null;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final YearShardItem.Element element;

    public YearShardItem(YearShardItem.Element element, Properties properties) {
        super(properties);
        this.element = element;
        GeoItem.registerSyncedAnimatable(this);
    }

    public YearShardItem.Element getElement() {
        return this.element;
    }

    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        } else {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                long animId = GeoItem.getOrAssignId(stack, serverLevel);
                this.triggerAnim(serverPlayer, animId, "main", "activate");
                switch (this.element) {
                    case FLAME:
                        serverPlayer.setTicksFrozen(0);
                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0, true, false, true));
                        serverLevel.sendParticles(
                            WinterParticles.LANTERN_SPARK, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 18, 0.5, 0.5, 0.5, 0.05
                        );
                        serverLevel.playSound(null, serverPlayer.blockPosition(), WinterSounds.STARFALL_IMPACT_FLAME, SoundSource.PLAYERS, 0.75F, 1.15F);
                        break;
                    case TIDE:
                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.SPEED, 180, 1, true, false, true));
                        serverLevel.sendParticles(
                            WinterParticles.FROST_BREATH, serverPlayer.getX(), serverPlayer.getY() + 0.3, serverPlayer.getZ(), 18, 0.6, 0.2, 0.6, 0.04
                        );
                        serverLevel.playSound(null, serverPlayer.blockPosition(), WinterSounds.STARFALL_IMPACT_TIDE, SoundSource.PLAYERS, 0.75F, 1.1F);
                        break;
                    case ECHO:
                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, true, false, true));
                        serverLevel.sendParticles(
                            ParticleTypes.SCULK_SOUL, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 18, 0.7, 0.5, 0.7, 0.05
                        );
                        serverLevel.sendParticles(
                            ParticleTypes.SCULK_CHARGE_POP, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 16, 0.8, 0.5, 0.8, 0.06
                        );
                        serverLevel.sendParticles(
                            new DustParticleOptions(0x29F0E3, 1.4F), serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 14, 0.65, 0.45, 0.65, 0.04
                        );
                        serverLevel.sendParticles(
                            ParticleTypes.SONIC_BOOM, serverPlayer.getX(), serverPlayer.getY() + 1.1, serverPlayer.getZ(), 1, 0.0, 0.0, 0.0, 0.0
                        );
                        serverLevel.playSound(null, serverPlayer.blockPosition(), WinterSounds.STARFALL_IMPACT_ECHO, SoundSource.PLAYERS, 0.8F, 1.0F);
                        break;
                    case STORM:
                        Vec3 boost = serverPlayer.getLookAngle().multiply(1.15, 0.25, 1.15).add(0.0, 0.2, 0.0);
                        serverPlayer.setDeltaMovement(serverPlayer.getDeltaMovement().add(boost));
                        serverPlayer.needsSync = true;
                        serverLevel.sendParticles(
                            WinterParticles.WINTER_SPARK, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 16, 0.4, 0.4, 0.4, 0.08
                        );
                        serverLevel.playSound(null, serverPlayer.blockPosition(), WinterSounds.STARFALL_IMPACT_STORM, SoundSource.PLAYERS, 0.8F, 1.2F);
                        break;
                    case CONSTELLATION:
                        serverPlayer.setTicksFrozen(0);
                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0, true, false, true));
                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0, true, false, true));
                        serverLevel.sendParticles(
                            WinterParticles.WINTER_STAR, serverPlayer.getX(), serverPlayer.getY() + 1.2, serverPlayer.getZ(), 24, 1.0, 0.8, 1.0, 0.08
                        );
                        serverLevel.sendParticles(
                            WinterParticles.CELESTIAL_RING, serverPlayer.getX(), serverPlayer.getY() + 1.1, serverPlayer.getZ(), 10, 0.7, 0.5, 0.7, 0.04
                        );
                        serverLevel.playSound(null, serverPlayer.blockPosition(), WinterSounds.WINTER_CONSTELLATION_FORGE, SoundSource.PLAYERS, 0.85F, 1.05F);
                }

                serverPlayer.getCooldowns().addCooldown(stack, 100);
            }

            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        ChatFormatting style = this.element == YearShardItem.Element.ECHO ? ChatFormatting.DARK_AQUA : ChatFormatting.GOLD;
        tooltip.accept(Component.translatable("tooltip.elayaplus_winter.year_shard_" + this.element.getId()).withStyle(style));
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController("main", state -> state.setAndContinue(ANIM_IDLE)).triggerableAnim("activate", ANIM_ACTIVATE));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        if (clientRendererFactory != null) {
            consumer.accept(clientRendererFactory.apply(this.element).get());
        }
    }

    public static enum Element {
        FLAME("flame"),
        TIDE("tide"),
        ECHO("echo"),
        STORM("storm"),
        CONSTELLATION("constellation");

        private final String id;

        private Element(String id) {
            this.id = id;
        }

        public String getId() {
            return this.id;
        }
    }
}
