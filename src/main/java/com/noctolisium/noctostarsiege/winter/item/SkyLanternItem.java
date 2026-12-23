package com.noctolisium.noctostarsiege.winter.item;

import java.util.function.Consumer;
import com.noctolisium.noctostarsiege.winter.entity.SkyLanternEntity;
import com.noctolisium.noctostarsiege.winter.registry.WinterEntities;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SkyLanternItem extends Item {
    public SkyLanternItem(Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.elayaplus_winter.sky_lantern").withStyle(ChatFormatting.GOLD));
    }

    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            SkyLanternEntity lantern = new SkyLanternEntity(WinterEntities.SKY_LANTERN, serverLevel);
            Vec3 offset = player.getLookAngle().scale(0.85);
            lantern.setPos(player.getX() + offset.x, player.getEyeY() - 0.15, player.getZ() + offset.z);
            serverLevel.addFreshEntity(lantern);
            serverLevel.playSound(null, player.blockPosition(), WinterSounds.WINTER_LANTERN_RELEASE, SoundSource.PLAYERS, 0.9F, 1.0F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.SUCCESS;
    }
}
