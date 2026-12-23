package com.noctolisium.noctostarsiege.cosmetic;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.vfx.GradientTextHelper;
import eu.pb4.placeholders.api.PlaceholderResult;
import eu.pb4.placeholders.api.Placeholders;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * Регистрация серверных плейсхолдеров NoctoStarSiege в Text Placeholder API (3.3.0+26.4):
 * - %noctostarsiege:supporter_tier%
 * - %noctostarsiege:supporter_badge%
 * - %noctostarsiege:supporter_days%
 * - %noctostarsiege:keys_winter% / keys_base / keys_style
 * - %noctostarsiege:keys <type>%
 * - %noctostarsiege:title%
 * - %noctostarsiege:unlocked_count%
 */
public final class ModPlaceholders {
    private ModPlaceholders() {}

    public static void register() {
        Placeholders.registerServer(id("supporter_tier"), (ctx, arg) -> {
            if (!ctx.hasPlayer()) return PlaceholderResult.invalid("No player");
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(ctx.player());
            return PlaceholderResult.value(Component.literal(String.valueOf(comp.getSupporterTierLevel())));
        });

        Placeholders.registerServer(id("supporter_badge"), (ctx, arg) -> {
            if (!ctx.hasPlayer()) return PlaceholderResult.invalid("No player");
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(ctx.player());
            if (!comp.isSupporterActive() || comp.isHideSupporterBadge()) {
                return PlaceholderResult.value(Component.empty());
            }
            int color = comp.getSupporterTierLevel() >= 2 ? 0xD4A5FF : 0xFFD76A;
            return PlaceholderResult.value(Component.literal("✦").withStyle(Style.EMPTY.withColor(color)));
        });

        Placeholders.registerServer(id("supporter_days"), (ctx, arg) -> {
            if (!ctx.hasPlayer()) return PlaceholderResult.invalid("No player");
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(ctx.player());
            long daysLeft = comp.isSupporterActive()
                    ? Math.max(1L, (comp.getSubExpiresAt() - System.currentTimeMillis()) / 86_400_000L)
                    : 0L;
            return PlaceholderResult.value(Component.literal(String.valueOf(daysLeft)));
        });

        Placeholders.registerServer(id("keys_winter"), (ctx, arg) -> keyCount(ctx.player(), "winter"));
        Placeholders.registerServer(id("keys_base"), (ctx, arg) -> keyCount(ctx.player(), "base"));
        Placeholders.registerServer(id("keys_style"), (ctx, arg) -> keyCount(ctx.player(), "style"));

        Placeholders.registerServer(id("keys"), (ctx, arg) -> {
            if (arg == null || arg.isBlank()) return PlaceholderResult.invalid("Missing key type");
            return keyCount(ctx.player(), arg.toLowerCase(Locale.ROOT));
        });

        Placeholders.registerServer(id("title"), (ctx, arg) -> {
            if (!ctx.hasPlayer()) return PlaceholderResult.invalid("No player");
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(ctx.player());
            EquippedCosmetic eq = comp.getEquipped(CosmeticSlot.TITLE);
            if (eq == null) return PlaceholderResult.value(Component.empty());
            GradientTextHelper.TitleSpec spec = GradientTextHelper.TITLES.get(eq.id().getPath());
            if (spec == null) return PlaceholderResult.value(Component.empty());
            float phase = spec.animated() ? (System.currentTimeMillis() % 4000L) / 4000.0f : 0f;
            return PlaceholderResult.value(GradientTextHelper.applyGradient(spec.icon() + spec.displayText(), spec.rgbStops(), phase));
        });

        Placeholders.registerServer(id("unlocked_count"), (ctx, arg) -> {
            if (!ctx.hasPlayer()) return PlaceholderResult.invalid("No player");
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(ctx.player());
            return PlaceholderResult.value(Component.literal(String.valueOf(comp.getUnlockedCosmetics().size())));
        });
    }

    private static PlaceholderResult keyCount(Player player, String keyType) {
        if (player == null) return PlaceholderResult.invalid("No player");
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        return PlaceholderResult.value(Component.literal(String.valueOf(comp.getKeys(keyType))));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, path);
    }
}
