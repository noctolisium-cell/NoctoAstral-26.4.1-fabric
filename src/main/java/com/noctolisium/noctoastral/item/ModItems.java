package com.noctolisium.noctoastral.item;

import com.noctolisium.noctoastral.core.NoctoAstralMod;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;

public final class ModItems {
    public static final Item ETERNITYS_BANE = registerScythe();
    public static final Item HEART_OF_THE_STORM = registerHeartOfTheStorm();
    public static final Item BLACK_IRON_LANTERN = registerBlackIronLantern();
    public static final Item STORM_BLACK_IRON_LANTERN = registerStormBlackIronLantern();
    public static final Item SULFUR_DUST = registerSimpleItem("sulfur_dust");
    public static final Item COAL_DUST = registerSimpleItem("coal_dust");
    public static final Item WINTER_CRATE_KEY = registerCrateKey("winter_crate_key", "winter", "Новогодний сундук", "§b", Rarity.EPIC);
    public static final Item BASE_CRATE_KEY = registerCrateKey("base_crate_key", "base", "Сундук Фрагментов", "§d", Rarity.RARE);

    private static Item registerCrateKey(String name, String keyType, String crateLabel, String colorCode, Rarity rarity) {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .stacksTo(64)
                .fireResistant()
                .rarity(rarity)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return Registry.register(BuiltInRegistries.ITEM, key, new CrateKeyItem(props, keyType, crateLabel, colorCode));
    }

    private static Item registerSimpleItem(String name) {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties().setId(key);
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(props));
    }

    private static Item registerScythe() {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "eternitys_bane");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .sword(ToolMaterial.NETHERITE, 7.0f, 0.5f)
                .durability(3072)
                .rarity(Rarity.EPIC);
        Item registered = Registry.register(BuiltInRegistries.ITEM, key, new EternitysBaneItem(props));
        BuiltInRegistries.ITEM.addAlias(Identifier.fromNamespaceAndPath(NoctoAstralMod.LEGACY_ID, "eternitys_bane"), newId);
        return registered;
    }

    private static Item registerHeartOfTheStorm() {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "heart_of_the_storm");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .stacksTo(16)
                .fireResistant()
                .rarity(Rarity.EPIC)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return Registry.register(BuiltInRegistries.ITEM, key, new HeartOfTheStormItem(props));
    }

    private static Item registerBlackIronLantern() {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "black_iron_lantern");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.RARE);
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(props));
    }

    private static Item registerStormBlackIronLantern() {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "storm_black_iron_lantern");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.EPIC)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return Registry.register(BuiltInRegistries.ITEM, key, new StormLanternItem(props));
    }

    public static void register() {
        StormLanternItem.register();
    }
}
