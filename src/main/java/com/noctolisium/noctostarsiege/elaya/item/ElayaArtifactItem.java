package com.noctolisium.noctostarsiege.elaya.item;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.elaya.component.ElayaPlayerComponent;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.sound.ElayaSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/**
 * Полноценная чистая Java-реализация всех 16 артефактов ElayaPlus под MC 26.4.1.
 */
public class ElayaArtifactItem extends Item {
    public enum AbilityKind {
        ARILO_SOVEREIGN,
        ARILO_SPARK_ECHO,
        ARILO_SPARK_STORM,
        ARILO_SPARK_TIDE,
        CELESTIAL_CUBE,
        CRIMSON_SCYTHE,
        ECLIPSE_LANTERN,
        INK_BRUSH,
        LIGHTNING_SPEAR,
        MOLE_DRILL_HAMMER,
        SCULK_GREATSWORD,
        SERAPH_WING_MANTLE,
        SIFT_RESONATOR,
        TIDAL_HEART,
        WAYFARER_ASTROLABE,
        YARILO_EMBER
    }

    private final AbilityKind abilityKind;
    private final int cooldownTicks;
    private final int shiftCooldownTicks;
    private final Component displayName;

    public ElayaArtifactItem(
            Properties properties,
            AbilityKind abilityKind,
            int cooldownTicks,
            int shiftCooldownTicks,
            Component displayName
    ) {
        super(properties);
        this.abilityKind = abilityKind;
        this.cooldownTicks = cooldownTicks;
        this.shiftCooldownTicks = shiftCooldownTicks;
        this.displayName = displayName;
    }

    public AbilityKind getAbilityKind() {
        return abilityKind;
    }

    @Override
    public Component getName(ItemStack stack) {
        return displayName.copy();
    }

    public void appendTooltip(ItemStack stack, Consumer<Component> adder) {
        // Полный HEX-лор рендерится нативно через DataComponents.LORE (как в ElayaPlus 1.2.3).
    }

    private static ParticleOptions elayaParticle(String name, ParticleOptions fallback) {
        ParticleOptions custom = ElayaParticles.ALL.get(name);
        return custom != null ? custom : fallback;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (!(entity instanceof ServerPlayer player) || level.getGameTime() % 20 != 0) {
            return;
        }
        boolean held = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
        if (held && (abilityKind == AbilityKind.YARILO_EMBER || abilityKind == AbilityKind.ARILO_SOVEREIGN)) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
        }
        if (held && (abilityKind == AbilityKind.TIDAL_HEART || abilityKind == AbilityKind.ARILO_SPARK_TIDE || abilityKind == AbilityKind.ARILO_SOVEREIGN)) {
            if (player.isInWaterOrRain()) {
                player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, false));
            }
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (abilityKind == AbilityKind.SERAPH_WING_MANTLE) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            boolean shift = serverPlayer.isShiftKeyDown();
            int cd = activateServerAbility(serverLevel, serverPlayer, stack, shift);
            if (cd > 0) {
                if (abilityKind == AbilityKind.TIDAL_HEART && serverPlayer.isInWaterOrRain()) {
                    cd = (int) (cd * 0.75);
                }
                player.getCooldowns().addCooldown(stack, cd);
            }
        }
        return InteractionResult.SUCCESS;
    }

    protected int activateServerAbility(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shift) {
        ElayaPlayerComponent state = ModComponents.ELAYA_PLAYER_STATE.get(player);
        return switch (abilityKind) {
            case ARILO_SOVEREIGN -> castAriloSovereign(level, player, shift);
            case ARILO_SPARK_ECHO -> castSparkEcho(level, player, shift);
            case ARILO_SPARK_STORM -> castSparkStorm(level, player, state, shift);
            case ARILO_SPARK_TIDE -> castSparkTide(level, player, shift);
            case CELESTIAL_CUBE -> castCelestialCube(level, player, stack, shift);
            case CRIMSON_SCYTHE -> castCrimsonScythe(level, player, shift);
            case ECLIPSE_LANTERN -> castEclipseLantern(level, player);
            case INK_BRUSH -> castInkBrush(level, player);
            case LIGHTNING_SPEAR -> castLightningSpear(level, player, state);
            case MOLE_DRILL_HAMMER -> castMoleDrill(level, player, shift);
            case SCULK_GREATSWORD -> castSculkGreatsword(level, player, shift);
            case SIFT_RESONATOR -> castSiftResonator(level, player, shift);
            case TIDAL_HEART -> castTidalHeart(level, player, shift);
            case WAYFARER_ASTROLABE -> castWayfarerAstrolabe(level, player, stack, shift);
            case YARILO_EMBER -> castYariloEmber(level, player, state, shift);
            case SERAPH_WING_MANTLE -> 0;
        };
    }

    public void onArtifactHit(ServerLevel level, ServerPlayer attacker, LivingEntity target, ItemStack stack) {
        ElayaPlayerComponent state = ModComponents.ELAYA_PLAYER_STATE.get(attacker);
        switch (abilityKind) {
            case YARILO_EMBER -> {
                target.igniteForSeconds(4);
                state.addYariloHeat(25);
                level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.3, 0.3, 0.04);
                if (state.getYariloHeat() >= 100) {
                    state.addYariloHeat(-100);
                    // 1.2.3: На 4 стаках удар выпускает дугу Огненного среза
                    damageNearby(level, attacker, target.position(), 4.5, 8.0f, true);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.5), ent -> ent != attacker && ent.isAlive())) {
                        e.igniteForSeconds(4);
                    }
                    level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.LAVA), target.getX(), target.getY() + 1.0, target.getZ(), 22, 1.4, 0.4, 1.4, 0.08);
                    level.playSound(null, target.blockPosition(), ElayaSounds.YARILO_SLASH, SoundSource.PLAYERS, 1.0f, 1.0f);
                }
            }
            case INK_BRUSH -> {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
                level.sendParticles(elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK), target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.35, 0.4, 0.35, 0.03);
            }
            case ARILO_SPARK_STORM, LIGHTNING_SPEAR -> {
                state.incrementStormCombo();
                if (!attacker.onGround() && attacker.getDeltaMovement().y < -0.1) {
                    chainLightning(level, attacker, target.position(), 8.0, 5, 7.0f);
                    level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85f, 1.35f);
                }
            }
            case TIDAL_HEART -> {
                int charges = state.getTidalCharges() + 1;
                if (charges >= 3) {
                    state.setTidalCharges(0);
                    target.hurtServer(level, level.damageSources().magic(), 3.0f);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                    level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.4, 0.4, 0.4, 0.08);
                    level.playSound(null, target.blockPosition(), ElayaSounds.TIDE_PULSE_HIT, SoundSource.PLAYERS, 0.95f, 1.05f);
                } else {
                    state.setTidalCharges(charges);
                }
            }
            case CRIMSON_SCYTHE -> {
                target.igniteForSeconds(3);
                attacker.heal(1.0f);
            }
            case ARILO_SOVEREIGN -> {
                target.igniteForSeconds(3);
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            }
            default -> {
            }
        }
    }

    /**
     * 1.2.3: Крылья Звёздного Вихря — Крылатый Отпор при получении урона (КД 12с).
     */
    public void onSeraphDamaged(ServerLevel level, ServerPlayer victim, ItemStack stack) {
        if (victim.getCooldowns().isOnCooldown(stack)) {
            return;
        }
        victim.getCooldowns().addCooldown(stack, 240);
        AABB box = victim.getBoundingBox().inflate(5.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != victim && ent.isAlive())) {
            Vec3 push = e.position().subtract(victim.position());
            if (push.lengthSqr() < 1e-4) {
                push = new Vec3(0.0, 0.5, 1.0);
            }
            Vec3 v = push.normalize().scale(1.15);
            e.setDeltaMovement(v.x, 0.45, v.z);
            e.syncVelocity = true;
        }
        victim.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, true, false));
        victim.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false));
        victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        level.sendParticles(elayaParticle("seraph_feather", ParticleTypes.CLOUD), victim.getX(), victim.getY() + 1.0, victim.getZ(), 26, 1.4, 0.6, 1.4, 0.08);
        level.playSound(null, victim.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.9f, 1.25f);
    }

    // ==================== ABILITIES ====================

    private int castAriloSovereign(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            pullAndDamage(level, player, player.position(), 12.0, 16.0f, true);
            spawnLightningAt(level, player.position().add(player.getLookAngle().scale(4.0)));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), player.getX(), player.getY() + 1.0, player.getZ(), 24, 2.5, 0.8, 2.5, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.1f);
            return shiftCooldownTicks;
        }
        fireBeam(level, player, 18.0, 14.0f, true, elayaParticle("celestial_slash", ParticleTypes.END_ROD));
        player.heal(6.0f);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 2));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
        return cooldownTicks;
    }

    private int castSparkEcho(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            dashForward(player, 1.65, 0.32);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0));
            level.sendParticles(elayaParticle("echo_ripple", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 1.4f);
            return shiftCooldownTicks;
        }
        AABB scan = player.getBoundingBox().inflate(28.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, scan, ent -> ent != player && ent.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            if (e.distanceToSqr(player) <= 64.0) {
                e.hurtServer(level, level.damageSources().sonicBoom(player), 9.0f);
            }
        }
        level.sendParticles(elayaParticle("echo_ripple", ParticleTypes.SONIC_BOOM), player.getX(), player.getY() + 1.1, player.getZ(), 18, 1.8, 0.4, 1.8, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7f, 1.3f);
        return cooldownTicks;
    }

    private int castSparkStorm(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        // 1.2.3: Взгляд вниз (>= 60°) — взрывной подброс (storm_rocket_jump)
        if (player.getXRot() >= 60.0f) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20, 4, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
            dashForward(player, 1.15, 1.25);
            damageNearby(level, player, player.position(), 4.5, 7.0f, true);
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.SONIC_BOOM), player.getX(), player.getY() + 0.3, player.getZ(), 12, 0.5, 0.1, 0.5, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85f, 1.4f);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0f, 0.85f);
            return 25;
        }
        // 1.2.3: Shift в воздухе — Воздушный шаг (storm_air_step)
        if (shift) {
            dashForward(player, 1.25, 0.85);
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.CLOUD), player.getX(), player.getY() + 0.15, player.getZ(), 6, 0.2, 0.05, 0.2, 0.02);
            level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.ELECTRIC_SPARK), player.getX(), player.getY() + 0.2, player.getZ(), 10, 0.55, 0.08, 0.55, 0.03);
            level.sendParticles(elayaParticle("celestial_star", ParticleTypes.CLOUD), player.getX(), player.getY() + 0.7, player.getZ(), 12, 0.7, 0.2, 0.7, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.95f, 1.35f);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.65f, 1.5f);
            return shiftCooldownTicks;
        }
        // 1.2.3: Копьё молнии / Грозовой фронт
        state.incrementStormCombo();
        Vec3 hit = fireBeam(level, player, 20.0, 9.0f, true, elayaParticle("signal_glitch", ParticleTypes.ELECTRIC_SPARK));
        chainLightning(level, player, hit, 7.0, 4, 6.0f);
        if (state.getStormCombo() >= 3) {
            state.resetStormCombo();
            spawnLightningAt(level, hit);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.75f, 1.55f);
        level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.4f);
        return 30;
    }

    private int castSparkTide(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0));
            AABB box = player.getBoundingBox().inflate(7.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 1));
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
                e.syncVelocity = true;
            }
            level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), player.getX(), player.getY() + 1.0, player.getZ(), 28, 2.5, 0.8, 2.5, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.2f);
            return shiftCooldownTicks;
        }
        player.clearFire();
        player.heal(2.0f);
        fireBeam(level, player, 12.0, 8.0f, false, elayaParticle("tidal_wave", ParticleTypes.SPLASH));
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.9f, 1.1f);
        return cooldownTicks;
    }

    private int castCelestialCube(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shift) {
        if (shift) {
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            long now = level.getGameTime();
            long expires = tag.getLongOr("cube_anchor_exp", 0L);
            if (expires > now) {
                double ax = tag.getDoubleOr("cube_ax", player.getX());
                double ay = tag.getDoubleOr("cube_ay", player.getY());
                double az = tag.getDoubleOr("cube_az", player.getZ());
                damageNearby(level, player, player.position(), 6.0, 10.0f, true);
                player.teleportTo(ax, ay, az);
                player.heal(6.0f);
                clearNegativeEffects(player);
                tag.remove("cube_anchor_exp");
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                level.sendParticles(elayaParticle("celestial_star", ParticleTypes.PORTAL), ax, ay + 1.0, az, 30, 0.6, 0.8, 0.6, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
                return shiftCooldownTicks;
            }
            tag.putDouble("cube_ax", player.getX());
            tag.putDouble("cube_ay", player.getY());
            tag.putDouble("cube_az", player.getZ());
            tag.putLong("cube_anchor_exp", now + 120L);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.setDeltaMovement(player.getDeltaMovement().x, 1.15, player.getDeltaMovement().z);
            player.syncVelocity = true;
            player.sendSystemMessage(Component.translatable("message.elayaplus.cube_anchor_set").withStyle(ChatFormatting.AQUA));
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), player.getX(), player.getY() + 0.5, player.getZ(), 16, 0.6, 0.4, 0.6, 0.03);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.4f);
            return 10;
        }
        Vec3 center = player.position().add(player.getLookAngle().scale(5.0));
        pullAndDamage(level, player, center, 9.0, 16.0f, true);
        level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), center.x, center.y + 1.0, center.z, 36, 2.0, 2.0, 2.0, 0.04);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.9f);
        return cooldownTicks;
    }

    private int castCrimsonScythe(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            damageNearby(level, player, player.position(), 8.0, 10.0f, false);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), ent -> ent != player && ent.isAlive())) {
                e.igniteForSeconds(5);
            }
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
            level.sendParticles(elayaParticle("crimson_slash", ParticleTypes.FLAME), player.getX(), player.getY() + 0.8, player.getZ(), 40, 3.0, 0.6, 3.0, 0.08);
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.7f);
            return shiftCooldownTicks;
        }
        fireBeam(level, player, 12.0, 14.0f, true, elayaParticle("crimson_slash", ParticleTypes.FLAME));
        player.heal(4.0f);
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0));
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.8f);
        return cooldownTicks;
    }

    private int castEclipseLantern(ServerLevel level, ServerPlayer player) {
        Vec3 center = player.position().add(player.getLookAngle().scale(4.0));
        AABB box = new AABB(center, center).inflate(10.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            Vec3 pull = center.subtract(e.position()).normalize().scale(0.65);
            e.setDeltaMovement(pull.x, 0.25, pull.z);
            e.syncVelocity = true;
            e.hurtServer(level, level.damageSources().magic(), 4.0f);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        }
        clearNegativeEffects(player);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0));
        level.sendParticles(elayaParticle("eclipse_wisp", ParticleTypes.GLOW), center.x, center.y + 1.0, center.z, 30, 2.5, 1.0, 2.5, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, 1.4f);
        return cooldownTicks;
    }

    private int castInkBrush(ServerLevel level, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(18.0);
        int detonated = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive() && ent.hasEffect(MobEffects.GLOWING))) {
            e.hurtServer(level, level.damageSources().magic(), 9.0f);
            e.removeEffect(MobEffects.GLOWING);
            level.sendParticles(elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK), e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.4, 0.5, 0.4, 0.06);
            detonated++;
        }
        if (detonated > 0) {
            player.heal(Math.min(8.0f, detonated * 2.0f));
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.3f);
        } else {
            fireBeam(level, player, 10.0, 6.0f, false, elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK));
            level.playSound(null, player.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
        return cooldownTicks;
    }

    private int castLightningSpear(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state) {
        state.incrementStormCombo();
        Vec3 hit = fireBeam(level, player, 20.0, 11.0f, true, elayaParticle("signal_glitch", ParticleTypes.ELECTRIC_SPARK));
        spawnLightningAt(level, hit);
        chainLightning(level, player, hit, 6.0, 3, 6.0f);
        return cooldownTicks;
    }

    private int castMoleDrill(ServerLevel level, ServerPlayer player, boolean shift) {
        HitResult hr = player.pick(5.5, 0.0f, false);
        if (hr.getType() != HitResult.Type.BLOCK || !(hr instanceof BlockHitResult bhr)) {
            return 0;
        }
        BlockPos origin = bhr.getBlockPos();
        Direction face = bhr.getDirection();
        int broken = 0;
        if (shift) {
            // 3x3x4 tunnel along look direction
            Direction forward = face.getOpposite();
            for (int depth = 0; depth < 4; depth++) {
                BlockPos sliceCenter = origin.relative(forward, depth);
                broken += breakSlice(level, player, sliceCenter, forward.getAxis(), 1);
            }
            if (broken > 0) {
                level.sendParticles(elayaParticle("drill_spark", ParticleTypes.CRIT), origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 24, 1.2, 1.2, 1.2, 0.08);
            }
            level.playSound(null, origin, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9f, 0.7f);
            return broken > 0 ? shiftCooldownTicks : 0;
        } else {
            // 5x5 flat wall/floor/ceiling
            broken += breakSlice(level, player, origin, face.getAxis(), 2);
            if (broken > 0) {
                level.sendParticles(elayaParticle("drill_spark", ParticleTypes.CRIT), origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 20, 1.5, 1.5, 1.5, 0.08);
            }
            level.playSound(null, origin, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
            return broken > 0 ? cooldownTicks : 0;
        }
    }

    private int breakSlice(ServerLevel level, ServerPlayer player, BlockPos center, Direction.Axis axis, int radius) {
        int count = 0;
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                BlockPos p = switch (axis) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (canDrillBreak(level, p)) {
                    level.destroyBlock(p, !player.getAbilities().instabuild, player);
                    count++;
                }
            }
        }
        return count;
    }

    private static boolean canDrillBreak(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0f) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            return false;
        }
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(Blocks.GLASS) || state.is(Blocks.BEDROCK)) {
            return false;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    private int castSculkGreatsword(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            AABB box = player.getBoundingBox().inflate(10.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
                e.hurtServer(level, level.damageSources().sonicBoom(player), 12.0f);
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
            }
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1));
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), player.getX(), player.getY() + 1.0, player.getZ(), 24, 2.5, 0.4, 2.5, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 0.8f, 0.9f);
            return shiftCooldownTicks;
        }
        fireBeam(level, player, 15.0, 15.0f, true, elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.0f);
        return cooldownTicks;
    }

    private int castSiftResonator(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), ent -> ent != player && ent.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
            }
            level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.5, 0.6, 1.5, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 1.3f);
            return shiftCooldownTicks;
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(18.0), ent -> ent != player && ent.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        }
        player.removeEffect(MobEffects.DARKNESS);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0));
        level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 20, 2.0, 0.5, 2.0, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.3f);
        return cooldownTicks;
    }

    private int castTidalHeart(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            // 1.2.3: Нырок в Течение (2с невидимый быстрый водный поток + очищение + всплеск)
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.SLOWNESS);
            player.removeEffect(MobEffects.WEAKNESS);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 2, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 2, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            dashForward(player, 1.65, 0.35);
            damageNearby(level, player, player.position(), 5.0, 12.0f, true);
            player.heal(3.0f);
            level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), player.getX(), player.getY() + 0.2, player.getZ(), 16, 1.1, 0.15, 1.1, 0.04);
            level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), player.getX(), player.getY() + 0.8, player.getZ(), 24, 0.8, 0.7, 0.8, 0.05);
            level.playSound(null, player.blockPosition(), ElayaSounds.TIDE_CRADLE_OPEN, SoundSource.PLAYERS, 1.05f, 1.05f);
            return shiftCooldownTicks;
        }
        // 1.2.3: Катящийся Водоворот — стягивает мобов, гасит снаряды и схлопывается с гейзером
        Vec3 target = player.position().add(player.getLookAngle().scale(6.0));
        AABB projBox = new AABB(target, target).inflate(5.5);
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, projBox, p -> p.getOwner() != player)) {
            proj.discard();
        }
        pullAndDamage(level, player, target, 7.0, 10.0f, false);
        level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), target.x, target.y + 0.8, target.z, 30, 2.0, 1.0, 2.0, 0.12);
        level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), target.x, target.y + 1.0, target.z, 20, 1.6, 0.8, 1.6, 0.06);
        level.playSound(null, BlockPos.containing(target), ElayaSounds.TIDE_HEART_CAST, SoundSource.PLAYERS, 1.05f, 0.95f);
        level.playSound(null, BlockPos.containing(target), ElayaSounds.TIDE_HEART_IMPLODE, SoundSource.PLAYERS, 0.85f, 1.0f);
        return cooldownTicks;
    }

    private int castWayfarerAstrolabe(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shift) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (shift) {
            tag.putDouble("beacon_x", player.getX());
            tag.putDouble("beacon_y", player.getY());
            tag.putDouble("beacon_z", player.getZ());
            tag.putString("beacon_dim", level.dimension().identifier().toString());
            tag.putBoolean("beacon_set", true);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.sendSystemMessage(Component.translatable("message.elayaplus.astrolabe_beacon_set", player.blockPosition().toShortString()).withStyle(ChatFormatting.GOLD));
            level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.5, 0.6, 0.5, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.3f);
            return 20;
        }
        if (tag.getBooleanOr("beacon_set", false)
                && level.dimension().identifier().toString().equals(tag.getStringOr("beacon_dim", ""))) {
            double bx = tag.getDoubleOr("beacon_x", player.getX());
            double by = tag.getDoubleOr("beacon_y", player.getY());
            double bz = tag.getDoubleOr("beacon_z", player.getZ());
            player.teleportTo(bx, by, bz);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
            level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), bx, by + 1.0, bz, 30, 0.5, 0.8, 0.5, 0.1);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.2f);
            return cooldownTicks;
        }
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 0));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
        level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.5, 0.6, 0.5, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.2f);
        return cooldownTicks / 2;
    }

    private int castYariloEmber(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        ItemStack held = player.getMainHandItem().getItem() == this ? player.getMainHandItem() : player.getOffhandItem();
        CompoundTag tag = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        long now = level.getGameTime();

        if (shift) {
            // 1.2.3: Shift + ПКМ — Вспышка сверхновой на месте (КД 12с)
            tag.remove("yarilo_win");
            held.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            triggerYariloSupernova(level, player, state);
            return shiftCooldownTicks;
        }

        long windowEnd = tag.getLongOr("yarilo_win", 0L);
        if (windowEnd > now) {
            // 1.2.3: 2-е ПКМ (в окно 2.5с) — Перегрев + Вспышка сверхновой (КД 13с = 260t)
            tag.remove("yarilo_win");
            held.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            dashForward(player, 1.55, 0.36);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
            level.playSound(null, player.blockPosition(), ElayaSounds.YARILO_OVERHEAT, SoundSource.PLAYERS, 1.0f, 1.0f);
            triggerYariloSupernova(level, player, state);
            return 260;
        }

        // 1.2.3: 1-е ПКМ — Огненный выпад с горящим шлейфом (открывает окно 2.5с на Перегрев)
        tag.putLong("yarilo_win", now + 50L);
        held.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        dashForward(player, 1.45, 0.34);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 120, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 2, true, false));
        state.addYariloHeat(25);
        level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), player.getX(), player.getY() + 0.5, player.getZ(), 24, 0.5, 0.4, 0.5, 0.06);
        level.playSound(null, player.blockPosition(), ElayaSounds.YARILO_DASH1, SoundSource.PLAYERS, 0.95f, 1.0f);
        player.sendOverlayMessage(Component.literal("✦ Выпад! Нажми ПКМ снова для Перегрева (2.5с)").withStyle(Style.EMPTY.withColor(0xFF8C42).withBold(true)));
        return 7;
    }

    private void triggerYariloSupernova(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state) {
        clearNegativeEffects(player);
        // Сбиваем снаряды в радиусе 6.5 бл.
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(6.5), p -> p.getOwner() != player)) {
            proj.discard();
        }
        boolean boosted = state.getYariloHeat() >= 75;
        state.addYariloHeat(-state.getYariloHeat());
        damageNearby(level, player, player.position(), 6.5, boosted ? 16.0f : 10.0f, true);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6.5), ent -> ent != player && ent.isAlive())) {
            e.igniteForSeconds(5);
            Vec3 push = e.position().subtract(player.position());
            if (push.lengthSqr() > 1e-4) {
                Vec3 v = push.normalize().scale(boosted ? 1.1 : 0.75);
                e.setDeltaMovement(v.x, 0.45, v.z);
                e.syncVelocity = true;
            }
        }
        level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.FLAME), player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.1, 0.3, 0.02);
        level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), player.getX(), player.getY() + 0.9, player.getZ(), 45, 2.5, 0.7, 2.5, 0.08);
        level.playSound(null, player.blockPosition(), ElayaSounds.YARILO_OVERHEAT, SoundSource.PLAYERS, 0.9f, boosted ? 0.9f : 1.1f);
        player.sendOverlayMessage(Component.literal("✦ Вспышка Сверхновой! ✦").withStyle(Style.EMPTY.withColor(0xFFC618).withBold(true)));
    }

    // ==================== HELPERS ====================

    private static void dashForward(ServerPlayer player, double speed, double minY) {
        Vec3 look = player.getLookAngle().normalize().scale(speed);
        player.setDeltaMovement(look.x, Math.max(minY, look.y * 0.65), look.z);
        player.syncVelocity = true;
    }

    private static Vec3 fireBeam(ServerLevel level, ServerPlayer player, double range, float damage, boolean armorPiercing, ParticleOptions particle) {
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 end = start.add(dir.scale(range));
        BlockHitResult bhr = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (bhr.getType() != HitResult.Type.MISS) {
            end = bhr.getLocation();
        }
        double dist = start.distanceTo(end);
        int steps = Math.max(4, (int) (dist * 2.0));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = start.lerp(end, (double) i / steps);
            level.sendParticles(particle, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.01);
            AABB hitBox = new AABB(p, p).inflate(1.1);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, hitBox, ent -> ent != player && ent.isAlive())) {
                var src = armorPiercing ? level.damageSources().sonicBoom(player) : level.damageSources().magic();
                e.hurtServer(level, src, damage);
            }
        }
        return end;
    }

    private static void pullAndDamage(ServerLevel level, ServerPlayer player, Vec3 center, double radius, float damage, boolean armorPiercing) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            Vec3 pull = center.subtract(e.position()).normalize().scale(0.8);
            e.setDeltaMovement(pull.x, 0.3, pull.z);
            e.syncVelocity = true;
            var src = armorPiercing ? level.damageSources().sonicBoom(player) : level.damageSources().magic();
            e.hurtServer(level, src, damage);
        }
    }

    private static void damageNearby(ServerLevel level, ServerPlayer player, Vec3 center, double radius, float damage, boolean armorPiercing) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            var src = armorPiercing ? level.damageSources().sonicBoom(player) : level.damageSources().magic();
            e.hurtServer(level, src, damage);
        }
    }

    private static void chainLightning(ServerLevel level, ServerPlayer player, Vec3 origin, double radius, int maxTargets, float damage) {
        AABB box = new AABB(origin, origin).inflate(radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive());
        int hits = 0;
        for (LivingEntity e : targets) {
            if (hits >= maxTargets) {
                break;
            }
            e.hurtServer(level, level.damageSources().lightningBolt(), damage);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 14, 0.3, 0.4, 0.3, 0.08);
            hits++;
        }
    }

    private static void spawnLightningAt(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void clearNegativeEffects(ServerPlayer player) {
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.SLOWNESS);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.DARKNESS);
        player.removeEffect(MobEffects.MINING_FATIGUE);
    }
}
