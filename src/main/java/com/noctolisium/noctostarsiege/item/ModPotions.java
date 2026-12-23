package com.noctolisium.noctostarsiege.item;


import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;

public final class ModPotions {
    // Haste (Awkward + Amethyst Shard)
    public static final Holder<Potion> HASTE = register("haste", "epicsiege_haste",
            new MobEffectInstance(MobEffects.HASTE, 3600, 0));
    public static final Holder<Potion> LONG_HASTE = register("long_haste", "epicsiege_haste",
            new MobEffectInstance(MobEffects.HASTE, 9600, 0));
    public static final Holder<Potion> STRONG_HASTE = register("strong_haste", "epicsiege_haste",
            new MobEffectInstance(MobEffects.HASTE, 1800, 1));

    // Resistance (Awkward + Armadillo Scute)
    public static final Holder<Potion> RESISTANCE = register("resistance", "epicsiege_resistance",
            new MobEffectInstance(MobEffects.RESISTANCE, 1800, 0));
    public static final Holder<Potion> LONG_RESISTANCE = register("long_resistance", "epicsiege_resistance",
            new MobEffectInstance(MobEffects.RESISTANCE, 4800, 0));
    public static final Holder<Potion> STRONG_RESISTANCE = register("strong_resistance", "epicsiege_resistance",
            new MobEffectInstance(MobEffects.RESISTANCE, 900, 1));

    // Absorption (Awkward + Golden Apple)
    public static final Holder<Potion> ABSORPTION = register("absorption", "epicsiege_absorption",
            new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
    public static final Holder<Potion> LONG_ABSORPTION = register("long_absorption", "epicsiege_absorption",
            new MobEffectInstance(MobEffects.ABSORPTION, 6000, 0));
    public static final Holder<Potion> STRONG_ABSORPTION = register("strong_absorption", "epicsiege_absorption",
            new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));

    // Wither / Decay (Awkward + Wither Rose)
    public static final Holder<Potion> WITHER = register("wither", "epicsiege_wither",
            new MobEffectInstance(MobEffects.WITHER, 600, 0));
    public static final Holder<Potion> LONG_WITHER = register("long_wither", "epicsiege_wither",
            new MobEffectInstance(MobEffects.WITHER, 1200, 0));
    public static final Holder<Potion> STRONG_WITHER = register("strong_wither", "epicsiege_wither",
            new MobEffectInstance(MobEffects.WITHER, 300, 1));

    // Blindness (Awkward + Ink Sac)
    public static final Holder<Potion> BLINDNESS = register("blindness", "epicsiege_blindness",
            new MobEffectInstance(MobEffects.BLINDNESS, 400, 0));
    public static final Holder<Potion> LONG_BLINDNESS = register("long_blindness", "epicsiege_blindness",
            new MobEffectInstance(MobEffects.BLINDNESS, 900, 0));

    // Glowing (Awkward + Glow Ink Sac)
    public static final Holder<Potion> GLOWING = register("glowing", "epicsiege_glowing",
            new MobEffectInstance(MobEffects.GLOWING, 1800, 0));
    public static final Holder<Potion> LONG_GLOWING = register("long_glowing", "epicsiege_glowing",
            new MobEffectInstance(MobEffects.GLOWING, 4800, 0));

    private static Holder<Potion> register(String id, String translationKey, MobEffectInstance effect) {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, id);
        ResourceKey<Potion> key = ResourceKey.create(Registries.POTION, newId);
        Holder<Potion> registered = Registry.registerForHolder(BuiltInRegistries.POTION, key, new Potion(translationKey, effect));
        BuiltInRegistries.POTION.addAlias(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.LEGACY_ID, id), newId);
        return registered;
    }

    public static void register() {
        // Triggers static initialization of all potion holders
    }
}
