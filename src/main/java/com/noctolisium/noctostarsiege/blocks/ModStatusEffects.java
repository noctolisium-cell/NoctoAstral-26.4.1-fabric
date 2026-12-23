package com.noctolisium.noctostarsiege.blocks;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

/**
 * Регистрация статус-эффектов NoctoStarSiege (Модуль 09: эффект Согревания Warmth).
 */
public final class ModStatusEffects {
    public static final Holder<MobEffect> WARMTH = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "warmth"),
            new WarmthStatusEffect()
    );

    private ModStatusEffects() {}

    public static void register() {
        // Триггерит статическую инициализацию
    }
}
