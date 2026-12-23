package com.noctolisium.noctostarsiege.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Heart of the Storm — right-clicking in the air while holding a Black Iron Lantern
 * in the offhand infuses the lantern with the Heart of the Storm.
 */
public final class HeartOfTheStormItem extends Item {
    public HeartOfTheStormItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.is(ModItems.BLACK_IRON_LANTERN)) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel serverLevel) {
            ItemStack mainHand = player.getMainHandItem();
            if (!player.isCreative()) {
                mainHand.shrink(1);
            }
            ItemStack filledLantern = new ItemStack(ModItems.STORM_BLACK_IRON_LANTERN);
            player.setItemInHand(InteractionHand.OFF_HAND, filledLantern);

            double x = player.getX();
            double y = player.getY() + 1.1;
            double z = player.getZ();
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 32, 0.5, 0.5, 0.5, 0.12);
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 18, 0.4, 0.4, 0.4, 0.06);
            serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.25f);
            serverLevel.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.1f);
        }

        return InteractionResult.SUCCESS;
    }
}
