package com.noctolisium.noctostarsiege.item;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class EternitysBaneItem extends Item {
    public static final int MAX_SLOTS = 5;
    private static final String TAG_UPGRADES = "noctostarsiege_upgrades";
    private static final String TAG_OWNER_UUID = "noctostarsiege_owner_uuid";
    private static final String TAG_OWNER_NAME = "noctostarsiege_owner_name";
    private static final String TAG_SOUL_POINTS = "noctostarsiege_soul_points";
    private static final String TAG_MOB_KILLS = "noctostarsiege_mob_kills";
    private static final String TAG_PLAYER_KILLS = "noctostarsiege_player_kills";
    private static final String LEGACY_TAG_UPGRADES = "epicsiege_upgrades";
    private static final String LEGACY_TAG_OWNER_NAME = "epicsiege_owner_name";
    private static final Identifier SOUL_DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "eternitys_bane_soul_damage");

    public static final String UPG_SOULBOUND = "soulbound";
    public static final String UPG_UNBREAKABLE_FIREPROOF = "unbreakable_fireproof";
    public static final String UPG_WITHER = "wither";
    public static final String UPG_ECHO_REACH = "echo_reach";
    public static final String UPG_DRAGON = "dragon_fury";
    public static final String UPG_LIFESTEAL = "lifesteal";
    public static final String UPG_HASTE = "eternal_haste";

    public EternitysBaneItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy()
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
    }

    private static final ThreadLocal<Boolean> IN_CLEAVE = ThreadLocal.withInitial(() -> false);
    private static final double CONE_HALF_ANGLE_COS = Math.cos(Math.toRadians(45.0)); // 90-degree cone total

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            performRadialReap(serverLevel, stack, player);
            player.getCooldowns().addCooldown(stack, 33); // ~1.65 seconds cooldown
            if (!stack.has(DataComponents.UNBREAKABLE)) {
                stack.hurtAndBreak(2, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
        }
        player.swing(hand, SwingAnimation.DEFAULT, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Cleaving strike: deals 75% of incoming damage to the primary target
     * in a 90-degree cone with a 4-block radius behind the struck target.
     */
    public static void performConeCleave(
            ServerLevel level,
            ItemStack stack,
            LivingEntity attacker,
            LivingEntity primaryTarget,
            float incomingDamage
    ) {
        if (IN_CLEAVE.get() || incomingDamage <= 0.0f) {
            return;
        }
        boolean hasEcho = hasUpgrade(stack, UPG_ECHO_REACH);
        boolean hasWither = hasUpgrade(stack, UPG_WITHER);
        boolean hasDragon = hasUpgrade(stack, UPG_DRAGON);
        boolean hasLifesteal = hasUpgrade(stack, UPG_LIFESTEAL);
        boolean hasHaste = hasUpgrade(stack, UPG_HASTE);

        double soulBonus = getSoulBonus(stack);
        double radius = 4.0 + (hasEcho ? 2.5 : 0.0) + soulBonus;
        float cleaveDamage = incomingDamage * 0.75f + (float) (soulBonus * 0.25);
        if (hasEcho) {
            cleaveDamage *= 1.35f;
        }
        if (hasDragon) {
            cleaveDamage += 4.0f;
        }

        double tx = primaryTarget.getX();
        double ty = primaryTarget.getY() + primaryTarget.getBbHeight() * 0.5;
        double tz = primaryTarget.getZ();

        // Forward direction from attacker through target (behind the target)
        double fx = tx - attacker.getX();
        double fz = tz - attacker.getZ();
        double fLen = Math.hypot(fx, fz);
        if (fLen < 1.0e-4) {
            var look = attacker.getLookAngle();
            fx = look.x;
            fz = look.z;
            fLen = Math.hypot(fx, fz);
            if (fLen < 1.0e-4) {
                fx = 0.0;
                fz = 1.0;
                fLen = 1.0;
            }
        }
        fx /= fLen;
        fz /= fLen;

        AABB box = new AABB(tx - radius, primaryTarget.getY() - 2.0, tz - radius, tx + radius, primaryTarget.getY() + 2.5, tz + radius);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, entity ->
                entity.isAlive()
                        && entity != attacker
                        && entity != primaryTarget
                        && !entity.isAlliedTo(attacker)
        );

        DamageSource source = (attacker instanceof Player p)
                ? level.damageSources().playerAttack(p)
                : level.damageSources().mobAttack(attacker);

        int hits = 0;
        IN_CLEAVE.set(true);
        try {
            double rSq = radius * radius;
            for (LivingEntity victim : candidates) {
                double dx = victim.getX() - tx;
                double dz = victim.getZ() - tz;
                double dSq = dx * dx + dz * dz;
                if (dSq > rSq) {
                    continue;
                }
                double dLen = Math.sqrt(dSq);
                if (dLen > 0.2) {
                    double dot = (dx * fx + dz * fz) / dLen;
                    if (dot < CONE_HALF_ANGLE_COS) {
                        continue;
                    }
                }
                if (victim.hurtServer(level, source, cleaveDamage)) {
                    hits++;
                    applyUpgradeEffects(victim, attacker, hasWither, hasDragon);
                }
            }
        } finally {
            IN_CLEAVE.set(false);
        }

        if (primaryTarget.isAlive()) {
            applyUpgradeEffects(primaryTarget, attacker, hasWither, hasDragon);
            hits++;
        }

        if (hits > 0) {
            if (hasLifesteal) {
                attacker.heal(Math.min(10.0f, hits * 1.5f));
            }
            if (hasHaste) {
                attacker.addEffect(new MobEffectInstance(MobEffects.HASTE, 80, 1));
                attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0));
            }
        }

        // 90-degree cone sweep visuals behind the struck target
        double baseAngle = Math.atan2(fz, fx);
        int arcSteps = Math.min(32, Math.max(9, (int) Math.round(radius * 2.2)));
        for (int i = 0; i <= arcSteps; i++) {
            double offset = Math.toRadians(-45.0 + (90.0 * i) / arcSteps);
            double a = baseAngle + offset;
            double px = tx + Math.cos(a) * (radius * 0.75);
            double pz = tz + Math.sin(a) * (radius * 0.75);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, ty, pz, 1, 0.05, 0.05, 0.05, 0.01);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, tx + Math.cos(a) * (radius * 0.5), ty, tz + Math.sin(a) * (radius * 0.5), 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (hasDragon) {
                level.sendParticles(ParticleTypes.PORTAL, px, ty + 0.15, pz, 1, 0.08, 0.08, 0.08, 0.03);
            }
        }
        level.playSound(null, tx, ty, tz, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.95f);
    }

    private void performRadialReap(ServerLevel level, ItemStack stack, LivingEntity attacker) {
        boolean hasEcho = hasUpgrade(stack, UPG_ECHO_REACH);
        boolean hasWither = hasUpgrade(stack, UPG_WITHER);
        boolean hasDragon = hasUpgrade(stack, UPG_DRAGON);
        boolean hasLifesteal = hasUpgrade(stack, UPG_LIFESTEAL);
        boolean hasHaste = hasUpgrade(stack, UPG_HASTE);

        double cx = attacker.getX();
        double cy = attacker.getY() + 1.0;
        double cz = attacker.getZ();
        double soulBonus = getSoulBonus(stack);
        double radius = 5.5 + (hasEcho ? 2.5 : 0.0) + soulBonus;
        float baseDamage = 10.0f + (float) soulBonus;
        if (hasEcho) {
            baseDamage *= 1.35f;
        }
        if (hasDragon) {
            baseDamage += 4.0f;
        }

        AABB box = new AABB(cx - radius, cy - 2.0, cz - radius, cx + radius, cy + 2.5, cz + radius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, entity ->
                entity.isAlive()
                        && entity != attacker
                        && !entity.isAlliedTo(attacker)
        );

        DamageSource source = (attacker instanceof Player p)
                ? level.damageSources().playerAttack(p)
                : level.damageSources().mobAttack(attacker);

        int hits = 0;
        IN_CLEAVE.set(true);
        try {
            for (LivingEntity victim : nearby) {
                if (victim.distanceToSqr(cx, cy, cz) > radius * radius) {
                    continue;
                }
                if (victim.hurtServer(level, source, baseDamage)) {
                    hits++;
                    applyUpgradeEffects(victim, attacker, hasWither, hasDragon);
                }
            }
        } finally {
            IN_CLEAVE.set(false);
        }

        if (hits > 0) {
            if (hasLifesteal) {
                attacker.heal(Math.min(10.0f, hits * 1.5f));
            }
            if (hasHaste) {
                attacker.addEffect(new MobEffectInstance(MobEffects.HASTE, 80, 1));
                attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0));
            }
        }

        level.sendParticles(ParticleTypes.SWEEP_ATTACK, cx, cy, cz, 6, 0.8, 0.2, 0.8, 0.0);
        int ringSteps = Math.min(48, Math.max(24, (int) Math.round(radius * 4.0)));
        for (int i = 0; i < ringSteps; i++) {
            double angle = (Math.PI * 2.0 * i) / ringSteps;
            double px = cx + Math.cos(angle) * (radius * 0.75);
            double pz = cz + Math.sin(angle) * (radius * 0.75);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, cy, pz, 1, 0.05, 0.05, 0.05, 0.01);
            level.sendParticles(ParticleTypes.PORTAL, px, cy + 0.2, pz, 1, 0.1, 0.1, 0.1, 0.04);
        }
        level.playSound(null, cx, cy, cz, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.75f);
    }

    private static void applyUpgradeEffects(LivingEntity victim, LivingEntity attacker, boolean hasWither, boolean hasDragon) {
        if (hasWither) {
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1), attacker);
        }
        if (hasDragon) {
            victim.igniteForSeconds(4.0f);
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1), attacker);
        }
    }

    @Override
    public boolean overrideOtherStackedOnMe(
            ItemStack scythe,
            ItemStack carried,
            Slot slot,
            ClickAction action,
            Player player,
            SlotAccess access
    ) {
        if (action != ClickAction.SECONDARY || carried.isEmpty()) {
            return false;
        }
        String upgradeId = resolveUpgradeId(carried);
        if (upgradeId == null) {
            return false;
        }
        List<String> installed = getUpgrades(scythe);
        if (installed.size() >= MAX_SLOTS || installed.contains(upgradeId)) {
            return false;
        }

        installed.add(upgradeId);
        saveUpgrades(scythe, installed, upgradeId.equals(UPG_SOULBOUND) ? player : null);

        if (upgradeId.equals(UPG_UNBREAKABLE_FIREPROOF)) {
            scythe.setDamageValue(0);
            scythe.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            HolderSet<DamageType> fireTypes = player.level().registryAccess()
                    .lookupOrThrow(Registries.DAMAGE_TYPE)
                    .getOrThrow(DamageTypeTags.IS_FIRE);
            scythe.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(fireTypes));
        }

        if (!player.hasInfiniteMaterials()) {
            carried.shrink(1);
        }
        player.playSound(SoundEvents.SMITHING_TABLE_USE, 0.9f, 1.15f);
        return true;
    }

    public static String resolveUpgradeId(ItemStack item) {
        if (item.is(Items.NETHER_STAR)) return UPG_SOULBOUND;
        if (item.is(Items.NETHERITE_BLOCK)) return UPG_UNBREAKABLE_FIREPROOF;
        if (item.is(Items.WITHER_SKELETON_SKULL)) return UPG_WITHER;
        if (item.is(Items.ECHO_SHARD)) return UPG_ECHO_REACH;
        if (item.is(Items.DRAGON_BREATH)) return UPG_DRAGON;
        if (item.is(Items.ENCHANTED_GOLDEN_APPLE)) return UPG_LIFESTEAL;
        if (item.is(Items.AMETHYST_BLOCK)) return UPG_HASTE;
        return null;
    }

    public static List<String> getUpgrades(ItemStack stack) {
        List<String> list = new ArrayList<>();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return list;
        }
        CompoundTag tag = data.copyTag();
        ListTag upgrades = tag.getListOrEmpty(TAG_UPGRADES);
        if (upgrades.isEmpty()) {
            upgrades = tag.getListOrEmpty(LEGACY_TAG_UPGRADES);
        }
        for (int i = 0; i < upgrades.size(); i++) {
            upgrades.getString(i).ifPresent(list::add);
        }
        return list;
    }

    public static boolean hasUpgrade(ItemStack stack, String upgradeId) {
        return getUpgrades(stack).contains(upgradeId);
    }

    public static boolean isSoulbound(ItemStack stack) {
        return stack.getItem() instanceof EternitysBaneItem && hasUpgrade(stack, UPG_SOULBOUND);
    }

    private static void saveUpgrades(ItemStack stack, List<String> upgrades, Player bindToPlayer) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            ListTag listTag = new ListTag();
            for (String u : upgrades) {
                listTag.add(StringTag.valueOf(u));
            }
            tag.put(TAG_UPGRADES, listTag);
            if (bindToPlayer != null) {
                tag.putString(TAG_OWNER_UUID, bindToPlayer.getUUID().toString());
                tag.putString(TAG_OWNER_NAME, bindToPlayer.getName().getString());
            }
        });
    }

    public static int getSoulPoints(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return 0;
        }
        return data.copyTag().getIntOr(TAG_SOUL_POINTS, 0);
    }

    public static double getSoulBonus(ItemStack stack) {
        return getSoulPoints(stack) * 0.01;
    }

    public static int getMobKills(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return 0;
        }
        return data.copyTag().getIntOr(TAG_MOB_KILLS, 0);
    }

    public static int getPlayerKills(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return 0;
        }
        return data.copyTag().getIntOr(TAG_PLAYER_KILLS, 0);
    }

    /**
     * Records a kill on the scythe: +0.01 damage & cleave radius/range per mob, +1.00 per player.
     */
    public static void recordKill(ItemStack stack, boolean isPlayer) {
        int delta = isPlayer ? 100 : 1;
        final int[] updatedPoints = new int[1];
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            int nextPoints = tag.getIntOr(TAG_SOUL_POINTS, 0) + delta;
            tag.putInt(TAG_SOUL_POINTS, nextPoints);
            if (isPlayer) {
                tag.putInt(TAG_PLAYER_KILLS, tag.getIntOr(TAG_PLAYER_KILLS, 0) + 1);
            } else {
                tag.putInt(TAG_MOB_KILLS, tag.getIntOr(TAG_MOB_KILLS, 0) + 1);
            }
            updatedPoints[0] = nextPoints;
        });
        double bonus = updatedPoints[0] * 0.01;
        ItemAttributeModifiers current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        ItemAttributeModifiers updated = current.withModifierAdded(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(SOUL_DAMAGE_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND
        );
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, updated);
    }

    public static void appendTooltip(ItemStack stack, Consumer<Component> out) {
        out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.mythic")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.aoe")
                .withStyle(ChatFormatting.AQUA));
        out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.passive")
                .withStyle(ChatFormatting.DARK_AQUA));
        int points = getSoulPoints(stack);
        if (points > 0) {
            String formatted = String.format(Locale.ROOT, "%.2f", points * 0.01);
            out.accept(Component.translatable(
                    "tooltip.noctostarsiege.eternitys_bane.soul_bonus",
                    formatted, getMobKills(stack), getPlayerKills(stack)
            ).withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        List<String> upgrades = getUpgrades(stack);
        out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.slots", upgrades.size(), MAX_SLOTS)
                .withStyle(ChatFormatting.LIGHT_PURPLE));

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        String ownerName = "";
        if (data != null && !data.isEmpty()) {
            CompoundTag tag = data.copyTag();
            ownerName = tag.getStringOr(TAG_OWNER_NAME, tag.getStringOr(LEGACY_TAG_OWNER_NAME, ""));
        }

        for (String upg : upgrades) {
            if (upg.equals(UPG_SOULBOUND) && !ownerName.isEmpty()) {
                out.accept(Component.translatable("tooltip.noctostarsiege.upgrade.soulbound_named", ownerName)
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                out.accept(Component.translatable("tooltip.noctostarsiege.upgrade." + upg)
                        .withStyle(ChatFormatting.GREEN));
            }
        }
        for (int i = upgrades.size(); i < MAX_SLOTS; i++) {
            out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.empty_slot")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        if (upgrades.size() < MAX_SLOTS) {
            out.accept(Component.translatable("tooltip.noctostarsiege.eternitys_bane.hint")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
