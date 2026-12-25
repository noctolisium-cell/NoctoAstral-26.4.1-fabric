package com.noctolisium.noctoastral.core;

import com.noctolisium.noctoastral.elaya.block.ElayaBlocks;
import com.noctolisium.noctoastral.elaya.item.ElayaItems;
import com.noctolisium.noctoastral.entity.ModEntities;
import com.noctolisium.noctoastral.item.ModItems;
import com.noctolisium.noctoastral.item.ModPotions;
import com.noctolisium.noctoastral.winter.registry.WinterBlocks;
import com.noctolisium.noctoastral.winter.registry.WinterItems;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.List;

public final class ModCreativeTab {
    public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(
            BuiltInRegistries.CREATIVE_MODE_TAB.key(),
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "main")
    );

    private static final List<Holder<Potion>> ALL_POTIONS = List.of(
            ModPotions.HASTE,
            ModPotions.LONG_HASTE,
            ModPotions.STRONG_HASTE,
            ModPotions.RESISTANCE,
            ModPotions.LONG_RESISTANCE,
            ModPotions.STRONG_RESISTANCE,
            ModPotions.ABSORPTION,
            ModPotions.LONG_ABSORPTION,
            ModPotions.STRONG_ABSORPTION,
            ModPotions.WITHER,
            ModPotions.LONG_WITHER,
            ModPotions.STRONG_WITHER,
            ModPotions.BLINDNESS,
            ModPotions.LONG_BLINDNESS,
            ModPotions.GLOWING,
            ModPotions.LONG_GLOWING
    );

    public static void register() {
        Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                TAB_KEY,
                FabricCreativeModeTab.builder()
                        .icon(() -> PotionContents.createItemStack(Items.POTION, ModPotions.HASTE))
                        .title(Component.translatable("itemGroup." + NoctoAstralMod.I + ".main"))
                        .displayItems((params, output) -> {
                            // Mythic weapons & relics
                            output.accept(new ItemStack(ModItems.ETERNITYS_BANE));
                            output.accept(new ItemStack(ModItems.HEART_OF_THE_STORM));
                            output.accept(new ItemStack(ModItems.BLACK_IRON_LANTERN));
                            output.accept(new ItemStack(ModItems.STORM_BLACK_IRON_LANTERN));

                            // Ручной дробитель и пыль
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.HAND_CRUSHER));
                            output.accept(new ItemStack(ModItems.SULFUR_DUST));
                            output.accept(new ItemStack(ModItems.COAL_DUST));

                            // ElayaPlus artifacts & blocks
                            for (Item artifact : ElayaItems.ARTIFACTS.values()) {
                                output.accept(new ItemStack(artifact));
                            }
                            output.accept(new ItemStack(ElayaBlocks.ARILO_ALTAR));
                            output.accept(new ItemStack(ElayaBlocks.SPARK_PEDESTAL));
                            output.accept(new ItemStack(ElayaBlocks.ARILO_RUNE_STONE));

                            // ElayaPlus: Winter blocks & items
                            output.accept(new ItemStack(WinterBlocks.HOLOGRAM_PROJECTOR));
                            output.accept(new ItemStack(WinterBlocks.FESTIVE_SNOWMAN));
                            output.accept(new ItemStack(WinterBlocks.GIFT_BOX));
                            output.accept(new ItemStack(WinterBlocks.FESTIVE_GARLAND));
                            output.accept(new ItemStack(WinterBlocks.FESTIVE_LANTERN));
                            output.accept(new ItemStack(WinterBlocks.HOLIDAY_WREATH));
                            output.accept(new ItemStack(WinterItems.SKY_LANTERN));
                            output.accept(new ItemStack(WinterItems.YEAR_SHARD_FLAME));
                            output.accept(new ItemStack(WinterItems.YEAR_SHARD_TIDE));
                            output.accept(new ItemStack(WinterItems.YEAR_SHARD_ECHO));
                            output.accept(new ItemStack(WinterItems.YEAR_SHARD_STORM));
                            output.accept(new ItemStack(WinterItems.YEAR_SHARD_CONSTELLATION));

                            // NoctoStarSiege 2.8.0: Сундуки-монументы, физические ключи, Наряжаемая ёлка и 9 новых блоков (Модули 06, 08, 09)
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.WINTER_CRATE_MONUMENT));
                            output.accept(new ItemStack(ModItems.WINTER_CRATE_KEY));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.BASE_CRATE_MONUMENT));
                            output.accept(new ItemStack(ModItems.BASE_CRATE_KEY));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.CUSTOM_CHRISTMAS_TREE));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.FROST_STREET_LANTERN));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.CHRISTMAS_STOCKING));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.WINTER_MUSIC_BOX));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.ICE_PEDESTAL));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.HOT_COCOA_MUG));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.SNOW_GLOBE));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.TANGERINE_PLATE));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.ICICLE_FRINGE));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.FESTIVE_CARPET_RED_GOLD));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.FESTIVE_CARPET_BLUE_SILVER));
                            output.accept(new ItemStack(com.noctolisium.noctoastral.blocks.ModBlocks.FESTIVE_CARPET_PINE));

                            // Ветка Atum 2 (показывается только при наличии микро-мода atum_unlocker)
                            if (com.noctolisium.noctoastral.atum.AtumModule.isUnlocked()) {
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.STRANGE_SAND));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.LIMESTONE));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.LIMESTONE_BRICKS));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.LIMESTONE_BRICKS_CARVED));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.LIMESTONE_BRICKS_CRACKED));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.LIMESTONE_PILLAR));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.KHNUMITE_BLOCK));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.ALABASTER));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.PORPHYRY));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.FERTILE_SOIL));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.NEBU_ORE));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.NEBU_BLOCK));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.PALM_LOG));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.PALM_LEAVES));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumBlocks.DEADWOOD_LOG));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumItems.NEBU_DROP));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumItems.NEBU_INGOT));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumItems.SCARAB));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumItems.KHNUMITE));
                                output.accept(new ItemStack(com.noctolisium.noctoastral.atum.AtumItems.DATE));
                            }

                            // Custom mob spawn eggs
                            output.accept(new ItemStack(ModEntities.NETHER_CREEPER_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.END_CREEPER_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.ICE_CREEPER_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.SULFUR_CREEPER_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.DESERT_SCORPION_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.RED_DESERT_SCORPION_SPAWN_EGG));
                            output.accept(new ItemStack(ModEntities.SOUL_SCORPION_SPAWN_EGG));

                            addPotions(output, Items.POTION);
                            addPotions(output, Items.SPLASH_POTION);
                            addPotions(output, Items.LINGERING_POTION);
                            addPotions(output, Items.TIPPED_ARROW);

                            // Brewing reagents for quick reference
                            output.accept(new ItemStack(Items.AMETHYST_SHARD));
                            output.accept(new ItemStack(Items.ARMADILLO_SCUTE));
                            output.accept(new ItemStack(Items.GOLDEN_APPLE));
                            output.accept(new ItemStack(Items.WITHER_ROSE));
                            output.accept(new ItemStack(Items.INK_SAC));
                            output.accept(new ItemStack(Items.GLOW_INK_SAC));
                        })
                        .build()
        );
        BuiltInRegistries.CREATIVE_MODE_TAB.addAlias(
                Identifier.fromNamespaceAndPath(NoctoAstralMod.LEGACY_ID, "main"),
                Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "main")
        );
    }

    private static void addPotions(CreativeModeTab.Output output, Item containerItem) {
        for (Holder<Potion> potion : ALL_POTIONS) {
            output.accept(PotionContents.createItemStack(containerItem, potion));
        }
    }
}
