package com.noctolisium.noctostarsiege.elaya.item;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Все 15 оригинальных артефактов ElayaPlus 1.2.3 с точными атрибутами,
 * многоцветными HEX-именами и тултипами (чистая Java, 0 датапаков).
 */
public final class ElayaItems {
    public static final Map<String, Item> ARTIFACTS = new LinkedHashMap<>();

    private ElayaItems() {
    }

    public static void init() {
        registerArtifact("arilo_sovereign", ElayaArtifactItem.AbilityKind.ARILO_SOVEREIGN, 280, 400,
                baseProps("arilo_sovereign", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ATTACK_DAMAGE, mod("sov_dmg", 11.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ATTACK_SPEED, mod("sov_aspd", -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("sov_reach", 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.MOVEMENT_SPEED, mod("sov_spd", 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.KNOCKBACK_RESISTANCE, mod("sov_kb", 0.3, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.MAX_HEALTH, mod("sov_hp", 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, mod("sov_swim", 0.85, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .add(Attributes.OXYGEN_BONUS, mod("sov_oxy", 12.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .add(Attributes.SAFE_FALL_DISTANCE, mod("sov_fall", 3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .build()));

        registerArtifact("arilo_spark_echo", ElayaArtifactItem.AbilityKind.ARILO_SPARK_ECHO, 200, 240,
                baseProps("arilo_spark_echo", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MOVEMENT_SPEED, mod("echo_spd", 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("echo_reach", 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.KNOCKBACK_RESISTANCE, mod("echo_kb", 0.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .build()));

        registerArtifact("arilo_spark_storm", ElayaArtifactItem.AbilityKind.ARILO_SPARK_STORM, 6, 10,
                baseProps("arilo_spark_storm", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MOVEMENT_SPEED, mod("storm_spd_off", 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.MOVEMENT_SPEED, mod("storm_spd_main", 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.SAFE_FALL_DISTANCE, mod("storm_fall_off", 1000.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.SAFE_FALL_DISTANCE, mod("storm_fall_main", 1000.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .build()));

        registerArtifact("arilo_spark_tide", ElayaArtifactItem.AbilityKind.ARILO_SPARK_TIDE, 200, 240,
                baseProps("arilo_spark_tide", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MAX_HEALTH, mod("tide_hp", 2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, mod("tide_swim", 0.7, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.OXYGEN_BONUS, mod("tide_oxy", 10.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .build()));

        registerArtifact("celestial_cube", ElayaArtifactItem.AbilityKind.CELESTIAL_CUBE, 280, 360,
                baseProps("celestial_cube", false));

        registerArtifact("crimson_scythe", ElayaArtifactItem.AbilityKind.CRIMSON_SCYTHE, 280, 360,
                baseProps("crimson_scythe", false).sword(ToolMaterial.NETHERITE, 3.0f, -2.4f));

        registerArtifact("eclipse_lantern", ElayaArtifactItem.AbilityKind.ECLIPSE_LANTERN, 300, 300,
                baseProps("eclipse_lantern", false)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MAX_HEALTH, mod("lantern_hp", 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.ARMOR_TOUGHNESS, mod("lantern_toughness", 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.KNOCKBACK_RESISTANCE, mod("lantern_kb", 0.3, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .build()));

        registerArtifact("ink_brush", ElayaArtifactItem.AbilityKind.INK_BRUSH, 120, 120,
                baseProps("ink_brush", false)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ATTACK_DAMAGE, mod("brush_dmg", 6.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ATTACK_SPEED, mod("brush_aspd", -2.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("brush_reach", 0.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .build()));

        registerArtifact("mole_drill_hammer", ElayaArtifactItem.AbilityKind.MOLE_DRILL_HAMMER, 30, 80,
                baseProps("mole_drill_hammer", false).pickaxe(ToolMaterial.NETHERITE, 1.0f, -2.8f));

        registerArtifact("sculk_greatsword", ElayaArtifactItem.AbilityKind.SCULK_GREATSWORD, 280, 360,
                baseProps("sculk_greatsword", false)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ATTACK_DAMAGE, mod("gs_dmg", 9.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ATTACK_SPEED, mod("gs_aspd", -2.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("gs_reach", 1.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.KNOCKBACK_RESISTANCE, mod("gs_kb", 0.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .build()));

        ResourceKey<EquipmentAsset> seraphAsset = ResourceKey.create(EquipmentAssets.ROOT_ID, ElayaModule.id("seraph_wings"));
        registerArtifact("seraph_wing_mantle", ElayaArtifactItem.AbilityKind.SERAPH_WING_MANTLE, 0, 0,
                baseProps("seraph_wing_mantle", false)
                        .component(DataComponents.GLIDER, Unit.INSTANCE)
                        .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                                .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                                .setAsset(seraphAsset)
                                .setDamageOnHurt(false)
                                .build())
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ARMOR, mod("seraph_armor", 6.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                                .add(Attributes.ARMOR_TOUGHNESS, mod("seraph_toughness", 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                                .add(Attributes.MOVEMENT_SPEED, mod("seraph_speed", 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.CHEST)
                                .add(Attributes.SAFE_FALL_DISTANCE, mod("seraph_fall", 2.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                                .build()));

        registerArtifact("sift_resonator", ElayaArtifactItem.AbilityKind.SIFT_RESONATOR, 240, 400,
                baseProps("sift_resonator", false));

        registerArtifact("tidal_heart", ElayaArtifactItem.AbilityKind.TIDAL_HEART, 160, 200,
                baseProps("tidal_heart", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ATTACK_DAMAGE, mod("tidal_damage", 9.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("tidal_reach", 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                                .add(Attributes.MOVEMENT_SPEED, mod("tidal_speed", 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.HAND)
                                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, mod("tidal_swim", 0.85, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .add(Attributes.OXYGEN_BONUS, mod("tidal_oxygen", 12.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .add(Attributes.SUBMERGED_MINING_SPEED, mod("tidal_mining", 0.85, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
                                .build()));

        registerArtifact("wayfarer_astrolabe", ElayaArtifactItem.AbilityKind.WAYFARER_ASTROLABE, 400, 20,
                baseProps("wayfarer_astrolabe", false)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MOVEMENT_SPEED, mod("astrolabe_speed", 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.BLOCK_INTERACTION_RANGE, mod("astrolabe_reach", 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.STEP_HEIGHT, mod("astrolabe_step", 0.45, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .build()));

        registerArtifact("yarilo_ember", ElayaArtifactItem.AbilityKind.YARILO_EMBER, 110, 240,
                baseProps("yarilo_ember", true)
                        .attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.MOVEMENT_SPEED, mod("yarilo_speed", 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.ATTACK_DAMAGE, mod("yarilo_damage", 2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .add(Attributes.ENTITY_INTERACTION_RANGE, mod("yarilo_reach", 0.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
                                .build()));
    }

    private static Item.Properties baseProps(String name, boolean glint) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ElayaModule.id(name));
        Item.Properties props = new Item.Properties()
                .setId(key)
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .component(DataComponents.LORE, ElayaTooltips.lore(name));
        if (glint) {
            props.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return props;
    }

    private static AttributeModifier mod(String id, double amount, AttributeModifier.Operation op) {
        return new AttributeModifier(ElayaModule.id(id), amount, op);
    }

    private static void registerArtifact(
            String name,
            ElayaArtifactItem.AbilityKind kind,
            int cooldown,
            int shiftCooldown,
            Item.Properties props
    ) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ElayaModule.id(name));
        Item item = Registry.register(
                BuiltInRegistries.ITEM,
                key,
                new ElayaArtifactItem(props, kind, cooldown, shiftCooldown, ElayaTooltips.customName(name))
        );
        ARTIFACTS.put(name, item);
    }
}
