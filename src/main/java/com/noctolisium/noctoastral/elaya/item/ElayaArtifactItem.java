package com.noctolisium.noctoastral.elaya.item;

import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.elaya.component.ElayaPlayerComponent;
import com.noctolisium.noctoastral.elaya.entity.ElayaParticles;
import com.noctolisium.noctoastral.elaya.sound.ElayaSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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

    private static final DustParticleOptions TIDAL_CYAN_DUST = new DustParticleOptions(0x5CE1E6, 1.0f);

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
        // 1-в-1 с оригинальным ElayaPlus 1.2.3 (EndRodParticle.Provider + 19 кастомных частиц elayaplus:*)
        ParticleOptions custom = ElayaParticles.ALL.get(name);
        return custom != null ? custom : fallback;
    }

    private static SoundEvent vanillaSound(String path, SoundEvent fallback) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace(path)).orElse(fallback);
    }

    public static boolean isHoldingStormSpark(ServerPlayer player) {
        return isAbilityItem(player.getMainHandItem(), AbilityKind.ARILO_SPARK_STORM)
                || isAbilityItem(player.getOffhandItem(), AbilityKind.ARILO_SPARK_STORM);
    }

    public static boolean isHoldingYariloEmber(ServerPlayer player) {
        return isAbilityItem(player.getMainHandItem(), AbilityKind.YARILO_EMBER)
                || isAbilityItem(player.getOffhandItem(), AbilityKind.YARILO_EMBER);
    }

    private static boolean isAbilityItem(ItemStack stack, AbilityKind kind) {
        return stack.getItem() instanceof ElayaArtifactItem art && art.abilityKind == kind;
    }

    /**
     * 1.2.3: Громоотвод (storm_lightning_rod_proc.mcfunction) — иммунитет к молнии, Статика 100%, 3 заряда и рывок.
     */
    public static void onStormLightningStruck(ServerLevel level, ServerPlayer victim) {
        victim.clearFire();
        victim.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, true, false));
        victim.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, true, false));
        ElayaPlayerComponent state = ModComponents.ELAYA_PLAYER_STATE.get(victim);
        if (!state.canTriggerStormRod()) {
            return;
        }
        state.markStormRodTriggered();
        victim.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 2, true, false));
        dashForward(victim, 1.35, 0.32);
        level.playSound(null, victim.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.6f, 1.7f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + 1.0, victim.getZ(), 25, 0.7, 0.9, 0.7, 0.2);
        level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), victim.getX(), victim.getY() + 1.1, victim.getZ(), 10, 0.5, 0.6, 0.5, 0.08);
        victim.sendOverlayMessage(Component.literal("⚡ Громоотвод: Статика 100% + Рывок!").withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)));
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
    public InteractionResult useOn(UseOnContext context) {
        if (abilityKind == AbilityKind.MOLE_DRILL_HAMMER) {
            Player player = context.getPlayer();
            ItemStack stack = context.getItemInHand();
            if (player == null || player.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.PASS;
            }
            if (!context.getLevel().isClientSide()
                    && context.getLevel() instanceof ServerLevel serverLevel
                    && player instanceof ServerPlayer serverPlayer) {
                int cd = castMoleDrillAt(serverLevel, serverPlayer, stack, context.getClickedPos(), context.getClickedFace(), serverPlayer.isShiftKeyDown());
                if (cd > 0) {
                    player.getCooldowns().addCooldown(stack, cd);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (abilityKind == AbilityKind.SERAPH_WING_MANTLE) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean isTidalShift = abilityKind == AbilityKind.TIDAL_HEART && player.isShiftKeyDown();
        if (player.getCooldowns().isOnCooldown(stack)) {
            if (!isTidalShift) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer spCheck
                    && !ModComponents.ELAYA_PLAYER_STATE.get(spCheck).hasActiveTidalOrb()) {
                return InteractionResult.PASS;
            }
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
            case ARILO_SOVEREIGN -> castAriloSovereign(level, player, state, shift);
            case ARILO_SPARK_ECHO -> castSparkEcho(level, player, shift);
            case ARILO_SPARK_STORM -> castSparkStorm(level, player, state, shift);
            case ARILO_SPARK_TIDE -> castSparkTide(level, player, shift);
            case CELESTIAL_CUBE -> castCelestialCube(level, player, state, shift);
            case CRIMSON_SCYTHE -> castCrimsonScythe(level, player, state, shift);
            case ECLIPSE_LANTERN -> castEclipseLantern(level, player);
            case INK_BRUSH -> castInkBrush(level, player);
            case LIGHTNING_SPEAR -> castLightningSpear(level, player, state);
            case MOLE_DRILL_HAMMER -> castMoleDrill(level, player, stack, shift);
            case SCULK_GREATSWORD -> castSculkGreatsword(level, player, state, shift);
            case SIFT_RESONATOR -> castSiftResonator(level, player, shift);
            case TIDAL_HEART -> castTidalHeart(level, player, state, shift);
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
                // 1.2.3: Метка чернил с ЛКМ (q9z:f063)
                target.addTag("elaya_inked");
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, true, false));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false));
                level.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.35, 0.4, 0.35, 0.03);
                level.sendParticles(elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK), target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.35, 0.4, 0.35, 0.03);
                level.playSound(null, target.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.9f, 1.4f);
            }
            case ARILO_SPARK_STORM -> {
                // 1.2.3: Атака в падении — Разряд с неба (storm_on_hit.mcfunction)
                boolean canDrop = !attacker.onGround() || state.getStormAirWin() > 0;
                if (canDrop && state.getStormStatic() >= 30) {
                    state.consumeStormStatic();
                    state.suppressStormHud(30);
                    level.playSound(null, attacker.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.95f, 1.15f);
                    level.playSound(null, attacker.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.8f, 1.35f);
                    Vec3 boomPos = attacker.position().add(0, 1.0, 0).add(attacker.getLookAngle().normalize().scale(2.0));
                    level.sendParticles(ParticleTypes.SONIC_BOOM, boomPos.x, boomPos.y, boomPos.z, 1, 0.0, 0.0, 0.0, 0.0);
                    attacker.sendOverlayMessage(Component.literal("⚡ РАЗРЯД С НЕБА!").withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)));
                    triggerStormChain(level, attacker, target.position());
                }
            }
            case LIGHTNING_SPEAR -> {
                state.incrementStormCombo();
                if (!attacker.onGround() && attacker.getDeltaMovement().y < -0.1) {
                    chainLightning(level, attacker, target.position(), 8.0, 5, 7.0f);
                    level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85f, 1.35f);
                }
            }
            case TIDAL_HEART -> {
                // 1.2.3: Сердце Прилива — каждый 3-й удар (tidal_on_hit + tidal_pulse_hit)
                int charges = state.getTidalCharges() + 1;
                if (charges >= 3) {
                    state.setTidalCharges(0);
                    target.hurtServer(level, level.damageSources().magic(), 3.0f);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
                    double tx = target.getX(), ty = target.getY() + 0.9, tz = target.getZ();
                    for (int i = 0; i < 12; i++) {
                        double a = i * (Math.PI / 6.0);
                        level.sendParticles(TIDAL_CYAN_DUST, tx + Math.cos(a) * 1.15, ty, tz + Math.sin(a) * 1.15, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                    level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), tx, ty, tz, 6, 0.4, 0.4, 0.4, 0.06);
                    level.sendParticles(ParticleTypes.GLOW, tx, ty, tz, 6, 0.4, 0.4, 0.4, 0.04);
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
     * 1.2.3: Крылья Звёздного Вихря — Крылатый Отпор при получении урона (q9z:f079, КД 12с).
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
        victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
        level.sendParticles(elayaParticle("seraph_feather", ParticleTypes.CLOUD), victim.getX(), victim.getY() + 1.0, victim.getZ(), 32, 1.4, 0.6, 1.4, 0.08);
        level.sendParticles(ParticleTypes.GUST, victim.getX(), victim.getY() + 1.0, victim.getZ(), 4, 1.0, 0.4, 1.0, 0.02);
        level.playSound(null, victim.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.9f, 1.25f);
        victim.sendOverlayMessage(Component.literal("✦ Крылатый Отпор! ✦").withStyle(Style.EMPTY.withColor(0xF5E6FF).withBold(true)));
    }

    // ==================== ABILITIES ====================

    private int castAriloSovereign(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        if (shift) {
            // 1.2.3: Вознесение Арилы (q9z:f089 -> через 26 тиков подрыв)
            player.clearFire();
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.WITHER);
            player.removeEffect(MobEffects.DARKNESS);
            player.removeEffect(MobEffects.BLINDNESS);
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0, true, false));
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.85f);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.35f, 1.45f);

            Vec3 center = player.position().add(player.getLookAngle().normalize().scale(4.0));
            List<UUID> trapped = new ArrayList<>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(12.0), ent -> ent != player && ent.isAlive())) {
                Vec3 pull = center.subtract(e.position());
                if (pull.lengthSqr() > 0.09) {
                    Vec3 v = pull.normalize().scale(0.85);
                    e.setDeltaMovement(v.x, 0.45, v.z);
                } else {
                    e.setDeltaMovement(0, 0.45, 0);
                }
                e.syncVelocity = true;
                e.hurtServer(level, level.damageSources().magic(), 8.0f);
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, true, false));
                trapped.add(e.getUUID());
            }
            level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), center.x, center.y + 1.1, center.z, 55, 2.5, 1.2, 2.5, 0.06);
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), center.x, center.y + 1.1, center.z, 45, 2.5, 1.0, 2.5, 0.05);
            level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), center.x, center.y + 1.1, center.z, 45, 2.5, 1.0, 2.5, 0.05);
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), center.x, center.y + 1.1, center.z, 40, 2.4, 0.8, 2.4, 0.04);
            if (!trapped.isEmpty()) {
                state.scheduleSovereignAscension(trapped);
            }
            return shiftCooldownTicks;
        }

        // 1.2.3: Катаклизм Четырёх Искр (q9z:f088 -> через 22 тика Печать Арилы)
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Set<UUID> markedSet = new HashSet<>();
        for (int i = 1; i <= 20; i++) {
            Vec3 p = start.add(dir.scale(i * 0.9));
            level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), p.x, p.y, p.z, 6, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), p.x, p.y, p.z, 5, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(elayaParticle("celestial_slash", ParticleTypes.END_ROD), p.x, p.y, p.z, 5, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), p.x, p.y, p.z, 5, 0.3, 0.3, 0.3, 0.02);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(2.8), ent -> ent != player && ent.isAlive())) {
                if (markedSet.add(e.getUUID())) {
                    e.hurtServer(level, level.damageSources().magic(), 12.0f);
                    e.igniteForSeconds(8);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false));
                }
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7f, 1.2f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.75f);
        if (!markedSet.isEmpty()) {
            state.scheduleSovereignMark(new ArrayList<>(markedSet));
        }
        return cooldownTicks;
    }

    private int castSparkEcho(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            // 1.2.3: Теневой Шаг (f091 + f112) — рывок-телепорт сквозь тень на 10 бл. + Невидимость (4с) + Скорость II (4с)
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, true, false));
            Vec3 pos = player.position();
            Vec3 dir = player.getLookAngle().normalize();
            Vec3 safePos = pos;
            for (int step = 1; step <= 10; step++) {
                Vec3 next = pos.add(dir.scale(step));
                BlockPos feet = BlockPos.containing(next);
                BlockPos head = feet.above();
                if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        || !level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
                    break;
                }
                safePos = next;
                level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SCULK_SOUL), next.x, next.y + 0.9, next.z, 6, 0.3, 0.35, 0.3, 0.0);
                level.sendParticles(ParticleTypes.SCULK_SOUL, next.x, next.y + 0.9, next.z, 3, 0.2, 0.3, 0.2, 0.02);
            }
            player.teleportTo(safePos.x, safePos.y, safePos.z);
            player.resetFallDistance();
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SCULK_SOUL), safePos.x, safePos.y + 1.0, safePos.z, 28, 0.8, 0.8, 0.8, 0.04);
            level.sendParticles(ParticleTypes.SCULK_SOUL, safePos.x, safePos.y + 1.0, safePos.z, 12, 0.4, 0.5, 0.4, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.5f);
            player.sendOverlayMessage(Component.literal("✦ Теневой Шаг! ✦").withStyle(Style.EMPTY.withColor(0x5AF6EE).withBold(true)));
            return shiftCooldownTicks;
        }
        // 1.2.3: Эхо-Импульс (f092) — подсветка 12с в 28 бл. + 9 sonic_boom в 8 бл.
        AABB scan = player.getBoundingBox().inflate(28.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, scan, ent -> ent != player && ent.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0, true, false));
            if (e.distanceToSqr(player) <= 64.0) {
                e.hurtServer(level, level.damageSources().sonicBoom(player), 9.0f);
            }
        }
        level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), player.getX(), player.getY() + 1.1, player.getZ(), 45, 2.4, 0.7, 2.4, 0.04);
        level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.1, player.getZ(), 24, 1.8, 0.5, 1.8, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.55f, 1.3f);
        player.sendOverlayMessage(Component.literal("✦ Эхо-Импульс Арилы! ✦").withStyle(Style.EMPTY.withColor(0x48F5EC).withBold(true)));
        return cooldownTicks;
    }

    private int castSparkStorm(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        // 1.2.3: storm_spark_used.mcfunction — 3 заряда Копья молнии, КД тапа 6 тиков
        if (!state.consumeStormCharge()) {
            state.suppressStormHud(20);
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7f, 0.6f);
            player.sendOverlayMessage(Component.literal("⚡ Заряды Копья молнии восстанавливаются...").withStyle(Style.EMPTY.withColor(0x8CAEB4)));
            return 6;
        }

        // 1.2.3: Взгляд вниз (>= 60°) — взрывной подброс (storm_rocket_jump.mcfunction)
        if (player.getXRot() >= 60.0f) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20, 4, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 9, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
            Vec3 look = player.getLookAngle().normalize();
            player.setDeltaMovement(look.x * 0.9, 1.35, look.z * 0.9);
            player.resetFallDistance();
            player.syncVelocity = true;
            state.onStormRocketJump();

            spawnStormVisualBoltFx(level, player.position());
            AABB aoe = player.getBoundingBox().inflate(4.5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, aoe, ent -> ent != player && ent.isAlive())) {
                e.hurtServer(level, level.damageSources().lightningBolt(), 7.0f);
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 3, true, false));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 0.8, e.getZ(), 10, 0.3, 0.4, 0.3, 0.12);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85f, 1.4f);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0f, 0.85f);
            level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 0.4, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.ELECTRIC_SPARK), player.getX(), player.getY() + 0.3, player.getZ(), 1, 0.2, 0.05, 0.2, 0.0);
            return 6;
        }

        // 1.2.3: Копьё молнии / Грозовой фронт (storm_spear_step -> storm_spear_impact)
        boolean isFront = state.getStormStatic() >= ElayaPlayerComponent.MAX_STORM_STATIC;
        if (isFront) {
            state.consumeStormStatic();
        }
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.75f, 1.55f);
        level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.4f);

        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 impact = start.add(dir.scale(20.0));
        for (int i = 1; i <= 40; i++) {
            Vec3 p = start.add(dir.scale(i * 0.5));
            level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.ELECTRIC_SPARK), p.x, p.y, p.z, 3, 0.14, 0.14, 0.14, 0.02);
            level.sendParticles(elayaParticle("drill_spark", ParticleTypes.ELECTRIC_SPARK), p.x, p.y, p.z, 2, 0.16, 0.16, 0.16, 0.03);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.03);
            AABB stepBox = new AABB(p, p).inflate(1.4);
            if (!level.getEntitiesOfClass(LivingEntity.class, stepBox, ent -> ent != player && ent.isAlive()).isEmpty()) {
                impact = p;
                break;
            }
            BlockPos bp = BlockPos.containing(p);
            if (!level.getBlockState(bp).canBeReplaced()) {
                impact = p;
                break;
            }
        }

        spawnStormVisualBoltFx(level, impact);

        // Прямой удар в 2.6 бл. (storm_direct_hit.mcfunction)
        boolean anyWet = level.getBlockState(BlockPos.containing(impact)).is(Blocks.WATER);
        AABB directBox = new AABB(impact, impact).inflate(2.6);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, directBox, ent -> ent != player && ent.isAlive())) {
            e.hurtServer(level, level.damageSources().lightningBolt(), 9.0f);
            if (e.isInWaterOrRain()) {
                e.hurtServer(level, level.damageSources().magic(), 4.0f);
                anyWet = true;
            }
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2, true, false));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 15, 0.35, 0.5, 0.35, 0.15);
        }

        // Цепь по промокшим (storm_chain_trigger.mcfunction)
        if (!anyWet) {
            AABB wetScan = new AABB(impact, impact).inflate(3.2);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wetScan, ent -> ent != player && ent.isAlive())) {
                if (e.isInWaterOrRain()) {
                    anyWet = true;
                    break;
                }
            }
        }
        if (anyWet) {
            triggerStormChain(level, player, impact);
        }

        // При 100% Статики — Грозовой фронт (storm_front_spawn.mcfunction)
        if (isFront) {
            state.spawnStormFront(impact);
            level.playSound(null, BlockPos.containing(impact), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 0.85f);
            level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x, impact.y + 1.0, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.ELECTRIC_SPARK), impact.x, impact.y + 0.4, impact.z, 3, 1.5, 0.1, 1.5, 0.0);
        }
        return 6;
    }

    public static void spawnStormVisualBoltFx(ServerLevel level, Vec3 pos) {
        // 1.2.3: storm_visual_bolt_fx.mcfunction
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.5, pos.z, 32, 0.45, 0.6, 0.45, 0.25);
        level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), pos.x, pos.y + 0.8, pos.z, 14, 0.35, 0.4, 0.35, 0.08);
        level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.ELECTRIC_SPARK), pos.x, pos.y + 0.2, pos.z, 1, 0.1, 0.05, 0.1, 0.0);
        level.sendParticles(elayaParticle("celestial_slash", ParticleTypes.ELECTRIC_SPARK), pos.x, pos.y + 1.2, pos.z, 10, 0.4, 0.6, 0.4, 0.04);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 2.0, pos.z, 14, 0.12, 1.2, 0.12, 0.01);
        level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.2, pos.y + 5.0, pos.z - 0.15, 16, 0.15, 1.5, 0.15, 0.01);
        level.sendParticles(ParticleTypes.END_ROD, pos.x - 0.2, pos.y + 8.5, pos.z + 0.2, 16, 0.18, 1.6, 0.18, 0.01);
        level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.15, pos.y + 12.0, pos.z - 0.1, 16, 0.2, 1.6, 0.2, 0.01);
        level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.ELECTRIC_SPARK), pos.x, pos.y + 4.5, pos.z, 24, 0.25, 3.5, 0.25, 0.02);
        level.sendParticles(elayaParticle("drill_spark", ParticleTypes.ELECTRIC_SPARK), pos.x, pos.y + 6.0, pos.z, 20, 0.3, 4.0, 0.3, 0.03);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9f, 1.25f);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.55f, 1.15f);
    }

    public static void triggerStormChain(ServerLevel level, ServerPlayer player, Vec3 origin) {
        // 1.2.3: storm_chain_trigger.mcfunction + storm_chain_hit.mcfunction
        level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.ELECTRIC_SPARK), origin.x, origin.y + 0.6, origin.z, 2, 0.3, 0.1, 0.3, 0.0);
        Set<LivingEntity> hit = new HashSet<>();
        AABB nearBox = new AABB(origin, origin).inflate(8.5);
        int count = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, nearBox, ent -> ent != player && ent.isAlive())) {
            if (count >= 5) break;
            if (e.position().distanceToSqr(origin) <= 8.5 * 8.5) {
                applyStormChainHit(level, e);
                hit.add(e);
                count++;
            }
        }
        AABB farWetBox = new AABB(origin, origin).inflate(11.5);
        int wetCount = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, farWetBox, ent -> ent != player && ent.isAlive() && !hit.contains(ent) && ent.isInWaterOrRain())) {
            if (wetCount >= 3) break;
            double d2 = e.position().distanceToSqr(origin);
            if (d2 > 8.5 * 8.5 && d2 <= 11.5 * 11.5) {
                applyStormChainHit(level, e);
                wetCount++;
            }
        }
    }

    private static void applyStormChainHit(ServerLevel level, LivingEntity e) {
        e.hurtServer(level, level.damageSources().lightningBolt(), 8.0f);
        if (e.isInWaterOrRain()) {
            e.hurtServer(level, level.damageSources().magic(), 5.0f);
            level.playSound(null, e.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.55f, 1.7f);
        }
        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 4, true, false));
        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 22, 0.45, 0.6, 0.45, 0.2);
        level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.ELECTRIC_SPARK), e.getX(), e.getY() + 1.2, e.getZ(), 10, 0.3, 0.5, 0.3, 0.03);
        level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), e.getX(), e.getY() + 1.2, e.getZ(), 8, 0.3, 0.5, 0.3, 0.03);
        level.playSound(null, e.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.6f, 1.55f);
    }

    private int castSparkTide(ServerLevel level, ServerPlayer player, boolean shift) {
        player.clearFire();
        if (shift) {
            // 1.2.3: Пузырь Защиты (f096)
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 500, 0, true, false));
            AABB box = player.getBoundingBox().inflate(7.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1, true, false));
            }
            level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), player.getX(), player.getY() + 1.2, player.getZ(), 45, 2.0, 1.2, 2.0, 0.06);
            level.playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.3f);
            player.sendOverlayMessage(Component.literal("✦ Пузырь Защиты! ✦").withStyle(Style.EMPTY.withColor(0x68F2DE).withBold(true)));
            return shiftCooldownTicks;
        }
        // 1.2.3: Приливный Всплеск (f097) — АоЕ волна 8 бл. (8 drown урона), тушит огонь, хил + Грация дельфина 10с
        player.heal(4.0f);
        player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 200, 0, true, false));
        AABB splashBox = player.getBoundingBox().inflate(8.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, splashBox, ent -> ent != player && ent.isAlive())) {
            e.hurtServer(level, level.damageSources().drown(), 8.0f);
        }
        level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), player.getX(), player.getY() + 1.1, player.getZ(), 42, 2.2, 0.6, 2.2, 0.06);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.9f, 1.1f);
        player.sendOverlayMessage(Component.literal("✦ Приливный Всплеск! ✦").withStyle(Style.EMPTY.withColor(0x1BA6FF).withBold(true)));
        return cooldownTicks;
    }

    private int castCelestialCube(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        if (shift) {
            // 1.2.3: Обращение Пространства (q9z:f041..f052) — 2-й клик в течение 6с возвращает к якорю
            if (state.hasCubeAnchor()) {
                Vec3 anchor = state.consumeCubeAnchor();
                Vec3 depart = player.position();
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(depart, depart).inflate(6.0), ent -> ent != player && ent.isAlive())) {
                    e.hurtServer(level, level.damageSources().magic(), 10.0f);
                }
                level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), depart.x, depart.y + 0.6, depart.z, 1, 0.1, 0.1, 0.1, 0.0);
                level.sendParticles(elayaParticle("celestial_slash", ParticleTypes.END_ROD), depart.x, depart.y + 1.0, depart.z, 28, 1.4, 0.8, 1.4, 0.04);
                level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), depart.x, depart.y + 1.0, depart.z, 32, 1.4, 0.8, 1.4, 0.05);
                level.playSound(null, BlockPos.containing(depart), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);

                player.teleportTo(anchor.x, anchor.y, anchor.z);
                player.resetFallDistance();
                player.heal(6.0f);
                player.clearFire();
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.BLINDNESS);
                level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), anchor.x, anchor.y + 1.0, anchor.z, 26, 0.7, 0.8, 0.7, 0.05);
                level.sendParticles(elayaParticle("celestial_slash", ParticleTypes.END_ROD), anchor.x, anchor.y + 1.0, anchor.z, 14, 0.6, 0.7, 0.6, 0.04);
                level.playSound(null, BlockPos.containing(anchor), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.4f);
                return shiftCooldownTicks;
            }
            // 1-е нажатие: якорь на 6с (120 тиков) + подброс
            state.setCubeAnchor(player.position());
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 6, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 2, true, false));
            player.setDeltaMovement(player.getDeltaMovement().x, 1.15, player.getDeltaMovement().z);
            player.syncVelocity = true;
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.END_ROD), player.getX(), player.getY() + 0.5, player.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            level.sendParticles(elayaParticle("celestial_star", ParticleTypes.END_ROD), player.getX(), player.getY() + 0.8, player.getZ(), 32, 0.9, 0.6, 0.9, 0.05);
            level.sendParticles(elayaParticle("celestial_slash", ParticleTypes.END_ROD), player.getX(), player.getY() + 0.8, player.getZ(), 18, 0.8, 0.6, 0.8, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
            player.sendOverlayMessage(Component.literal("✦ Якорь пространства установлен (6с) — Shift+ПКМ для возврата").withStyle(Style.EMPTY.withColor(0x8CE8FF).withBold(true)));
            return 10;
        }

        // 1.2.3: Суд Небесных Граней (q9z:f032 -> каркас 3D-куба +-2.0, y+0.2..4.2 + казнь через 24 тика)
        Vec3 center = player.position().add(player.getLookAngle().normalize().scale(6.0));
        ParticleOptions star = elayaParticle("celestial_star", ParticleTypes.END_ROD);
        ParticleOptions slash = elayaParticle("celestial_slash", ParticleTypes.END_ROD);
        double r = 2.0;
        double yLow = center.y + 0.2;
        double yHigh = center.y + 4.2;
        // 8 углов куба
        double[] signs = {-1.0, 1.0};
        for (double sx : signs) {
            for (double sz : signs) {
                level.sendParticles(slash, center.x + sx * r, yLow, center.z + sz * r, 3, 0.05, 0.05, 0.05, 0.01);
                level.sendParticles(slash, center.x + sx * r, yHigh, center.z + sz * r, 3, 0.05, 0.05, 0.05, 0.01);
            }
        }
        // 12 рёбер 3D-куба
        for (int i = 0; i <= 8; i++) {
            double t = -r + (2.0 * r * i) / 8.0;
            double yMid = yLow + (4.0 * i) / 8.0;
            for (double s : signs) {
                level.sendParticles(star, center.x + t, yLow, center.z + s * r, 1, 0.02, 0.02, 0.02, 0.0);
                level.sendParticles(star, center.x + t, yHigh, center.z + s * r, 1, 0.02, 0.02, 0.02, 0.0);
                level.sendParticles(star, center.x + s * r, yLow, center.z + t, 1, 0.02, 0.02, 0.02, 0.0);
                level.sendParticles(star, center.x + s * r, yHigh, center.z + t, 1, 0.02, 0.02, 0.02, 0.0);
            }
            for (double sx : signs) {
                for (double sz : signs) {
                    level.sendParticles(star, center.x + sx * r, yMid, center.z + sz * r, 1, 0.02, 0.02, 0.02, 0.0);
                }
            }
        }

        List<UUID> judged = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(9.0), ent -> ent != player && ent.isAlive())) {
            e.setDeltaMovement(0.0, 0.6, 0.0);
            e.syncVelocity = true;
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1, true, false));
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 9, true, false));
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false));
            judged.add(e.getUUID());
        }
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.9f, 1.6f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8f, 1.4f);
        if (!judged.isEmpty()) {
            state.scheduleCubeJudgment(judged);
        }
        return cooldownTicks;
    }

    private int castCrimsonScythe(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        if (shift) {
            // 1.2.3: Кровавый Пакт (q9z:f038..f040)
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0, true, false));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), ent -> ent != player && ent.isAlive())) {
                e.hurtServer(level, level.damageSources().onFire(), 10.0f);
                e.igniteForSeconds(8);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, true, false));
                level.sendParticles(elayaParticle("crimson_slash", ParticleTypes.FLAME), e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.4, 0.4, 0.4, 0.04);
            }
            level.sendParticles(elayaParticle("crimson_slash", ParticleTypes.FLAME), player.getX(), player.getY() + 0.9, player.getZ(), 55, 2.8, 0.7, 2.8, 0.06);
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8, player.getZ(), 40, 2.6, 0.6, 2.6, 0.08);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.35f, 1.4f);
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.7f);
            player.sendOverlayMessage(Component.literal("✦ Кровавый Пакт: Режим Пламени (8с)! ✦").withStyle(Style.EMPTY.withColor(0xFF3B5C).withBold(true)));
            return shiftCooldownTicks;
        }

        // 1.2.3: Багровая Жатва (q9z:f033..f037) — луч 15 шагов x 0.8 бл. + детонация меток через 20 тиков
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Set<UUID> reaped = new HashSet<>();
        for (int i = 1; i <= 15; i++) {
            Vec3 p = start.add(dir.scale(i * 0.8));
            level.sendParticles(elayaParticle("crimson_slash", ParticleTypes.FLAME), p.x, p.y, p.z, 6, 0.25, 0.25, 0.25, 0.02);
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 4, 0.2, 0.2, 0.2, 0.03);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(2.2), ent -> ent != player && ent.isAlive())) {
                if (reaped.add(e.getUUID())) {
                    e.hurtServer(level, level.damageSources().onFire(), 8.0f);
                    e.igniteForSeconds(7);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false));
                    level.sendParticles(elayaParticle("crimson_slash", ParticleTypes.FLAME), e.getX(), e.getY() + 1.0, e.getZ(), 10, 0.4, 0.4, 0.4, 0.04);
                }
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.8f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 0.85f);
        if (!reaped.isEmpty()) {
            state.scheduleScytheReap(new ArrayList<>(reaped));
        }
        return cooldownTicks;
    }

    private int castEclipseLantern(ServerLevel level, ServerPlayer player) {
        // 1.2.3: Обетование Затмения (q9z:f060..f062)
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false));
        player.removeEffect(MobEffects.DARKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);

        Vec3 center = player.position().add(player.getLookAngle().normalize().scale(3.5));
        AABB pullBox = new AABB(center, center).inflate(10.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, pullBox, ent -> ent != player && ent.isAlive())) {
            e.teleportTo(center.x, center.y + 0.4, center.z);
            if (e.position().distanceToSqr(center) <= 3.5 * 3.5) {
                e.hurtServer(level, level.damageSources().magic(), 4.0f);
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, true, false));
            }
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y + 0.9, center.z, 35, 1.8, 0.8, 1.8, 0.04);
        level.sendParticles(elayaParticle("eclipse_wisp", ParticleTypes.GLOW), center.x, center.y + 1.0, center.z, 38, 2.0, 0.9, 2.0, 0.04);
        level.sendParticles(elayaParticle("eclipse_wisp", ParticleTypes.GLOW), player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.9, 0.7, 0.9, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, 1.1f);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.sendOverlayMessage(Component.literal("✦ Обетование Затмения ✦").withStyle(Style.EMPTY.withColor(0xD4A6FF).withBold(true)));
        return cooldownTicks;
    }

    private int castInkBrush(ServerLevel level, ServerPlayer player) {
        // 1.2.3: Финальный Штрих / Дальний Мазок (q9z:f064..f070)
        AABB box = player.getBoundingBox().inflate(18.0);
        int detonated = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive() && (ent.entityTags().contains("elaya_inked") || ent.hasEffect(MobEffects.GLOWING)))) {
            e.hurtServer(level, level.damageSources().magic(), 9.0f);
            e.igniteForSeconds(4);
            e.removeTag("elaya_inked");
            e.removeEffect(MobEffects.GLOWING);
            level.sendParticles(elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK), e.getX(), e.getY() + 1.0, e.getZ(), 28, 0.5, 0.5, 0.5, 0.06);
            level.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 16, 0.45, 0.5, 0.45, 0.04);
            level.sendParticles(ParticleTypes.ENCHANT, e.getX(), e.getY() + 1.0, e.getZ(), 20, 0.5, 0.6, 0.5, 0.1);
            detonated++;
        }
        if (detonated > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1, true, false));
            level.playSound(null, player.blockPosition(), vanillaSound("block.amethyst_cluster.break", SoundEvents.AMETHYST_BLOCK_CHIME), SoundSource.PLAYERS, 1.0f, 1.2f);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5f, 1.5f);
            player.sendOverlayMessage(Component.literal("✦ Финальный Штрих! ✦").withStyle(Style.EMPTY.withColor(0x5AF6EE).withBold(true)));
        } else {
            Vec3 start = player.getEyePosition();
            Vec3 dir = player.getLookAngle().normalize();
            Set<UUID> hit = new HashSet<>();
            for (int i = 1; i <= 10; i++) {
                Vec3 p = start.add(dir.scale(i));
                level.sendParticles(elayaParticle("ink_splatter", ParticleTypes.GLOW_SQUID_INK), p.x, p.y, p.z, 7, 0.2, 0.2, 0.2, 0.02);
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 4, 0.15, 0.15, 0.15, 0.02);
                level.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.01);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.6), ent -> ent != player && ent.isAlive())) {
                    if (hit.add(e.getUUID())) {
                        e.hurtServer(level, level.damageSources().magic(), 4.0f);
                        e.addTag("elaya_inked");
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, true, false));
                        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false));
                    }
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0f, 1.2f);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.3f);
            player.sendOverlayMessage(Component.literal("✦ Дальний Мазок ✦").withStyle(Style.EMPTY.withColor(0x88E8FF).withBold(true)));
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

    private int castMoleDrill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shift) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(6.0));
        BlockHitResult bhr = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (bhr.getType() != HitResult.Type.BLOCK) {
            return 0;
        }
        return castMoleDrillAt(level, player, stack, bhr.getBlockPos(), bhr.getDirection(), shift);
    }

    private int castMoleDrillAt(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos origin, Direction face, boolean shift) {
        int broken = 0;
        if (shift) {
            // 1.2.3: 3x3x4 тоннель вглубь от грани блока (q9z:f053..f059)
            Direction forward = face.getOpposite();
            for (int depth = 0; depth < 4; depth++) {
                BlockPos sliceCenter = origin.relative(forward, depth);
                broken += breakSlice(level, player, stack, sliceCenter, forward.getAxis(), 1);
            }
            if (broken > 0) {
                level.sendParticles(elayaParticle("drill_spark", ParticleTypes.CRIT), origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 32, 1.2, 1.2, 1.2, 0.08);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 14, 1.0, 1.0, 1.0, 0.03);
                level.playSound(null, origin, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9f, 0.7f);
                level.playSound(null, origin, vanillaSound("block.basalt.break", SoundEvents.ANVIL_LAND), SoundSource.BLOCKS, 1.0f, 0.8f);
                player.sendOverlayMessage(Component.literal("⚙ Тоннель 3×3×4 пробит!").withStyle(Style.EMPTY.withColor(0xFFB347).withBold(true)));
                return shiftCooldownTicks;
            }
            return 0;
        } else {
            // 1.2.3: 5x5 плоскость (q9z:f071)
            broken += breakSlice(level, player, stack, origin, face.getAxis(), 2);
            if (broken > 0) {
                level.sendParticles(elayaParticle("drill_spark", ParticleTypes.CRIT), origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 26, 1.5, 1.5, 1.5, 0.08);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 12, 1.3, 1.3, 1.3, 0.03);
                level.playSound(null, origin, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.55f, 1.15f);
                level.playSound(null, origin, vanillaSound("block.basalt.break", SoundEvents.ANVIL_LAND), SoundSource.BLOCKS, 0.95f, 0.85f);
                return cooldownTicks;
            }
            return 0;
        }
    }

    private int breakSlice(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos center, Direction.Axis axis, int radius) {
        int count = 0;
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                BlockPos p = switch (axis) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (canDrillBreak(level, p)) {
                    BlockState state = level.getBlockState(p);
                    if (!player.getAbilities().instabuild) {
                        Block.dropResources(state, level, p, null, player, stack);
                    }
                    level.destroyBlock(p, false, player);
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

    private int castSculkGreatsword(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        if (shift) {
            // 1.2.3: Рёв Глубин (q9z:f075..f078) -> Второе Эхо Глубин через 24 тика
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, true, false));
            List<UUID> echoTargets = new ArrayList<>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10.0), ent -> ent != player && ent.isAlive())) {
                e.hurtServer(level, level.damageSources().magic(), 8.0f);
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, true, false));
                level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), e.getX(), e.getY() + 1.0, e.getZ(), 14, 0.4, 0.4, 0.4, 0.04);
                echoTargets.add(e.getUUID());
            }
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), player.getX(), player.getY() + 1.0, player.getZ(), 65, 2.8, 0.7, 2.8, 0.05);
            level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 45, 2.5, 0.6, 2.5, 0.06);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 0.85f, 0.9f);
            level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.7f, 1.0f);
            player.sendOverlayMessage(Component.literal("✦ Рёв Глубин: Акустический Разлом! ✦").withStyle(Style.EMPTY.withColor(0x29F0E3).withBold(true)));
            if (!echoTargets.isEmpty()) {
                state.scheduleSculkSecondEcho(echoTargets);
            }
            return shiftCooldownTicks;
        }

        // 1.2.3: Раскол Бездны (q9z:f072..f074) — луч 17 шагов x 0.9 бл. (15.3 бл.)
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Set<UUID> hit = new HashSet<>();
        for (int i = 1; i <= 17; i++) {
            Vec3 p = start.add(dir.scale(i * 0.9));
            level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), p.x, p.y, p.z, 7, 0.28, 0.28, 0.28, 0.02);
            level.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y, p.z, 4, 0.22, 0.22, 0.22, 0.02);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(2.4), ent -> ent != player && ent.isAlive())) {
                if (hit.add(e.getUUID())) {
                    e.hurtServer(level, level.damageSources().sonicBoom(player), 15.0f);
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 2, true, false));
                    level.sendParticles(elayaParticle("sculk_cleave", ParticleTypes.SONIC_BOOM), e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.5, 0.5, 0.5, 0.04);
                }
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.0f);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.9f, 1.1f);
        player.sendOverlayMessage(Component.literal("✦ Раскол Бездны! ✦").withStyle(Style.EMPTY.withColor(0x29F0E3).withBold(true)));
        return cooldownTicks;
    }

    private int castSiftResonator(ServerLevel level, ServerPlayer player, boolean shift) {
        if (shift) {
            // 1.2.3: Завеса Сифта (q9z:f131..f132)
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1, true, false));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), ent -> ent != player && ent.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1, true, false));
            }
            level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 38, 1.8, 0.7, 1.8, 0.04);
            level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 32, 1.8, 0.6, 1.8, 0.04);
            level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.9f, 1.1f);
            level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 1.3f);
            player.sendOverlayMessage(Component.literal("✦ Завеса Сифта (6с) ✦").withStyle(Style.EMPTY.withColor(0x5AF6EE).withBold(true)));
            return shiftCooldownTicks;
        }
        // 1.2.3: Импульс Сифта (q9z:f130)
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 0, true, false));
        player.removeEffect(MobEffects.DARKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(18.0), ent -> ent != player && ent.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, true, false));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0, true, false));
        }
        level.sendParticles(elayaParticle("sift_pulse", ParticleTypes.SCULK_SOUL), player.getX(), player.getY() + 1.0, player.getZ(), 40, 2.2, 0.6, 2.2, 0.04);
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 28, 2.0, 0.6, 2.0, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0f, 1.25f);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.4f);
        player.sendOverlayMessage(Component.literal("✦ Импульс Сифта ✦").withStyle(Style.EMPTY.withColor(0x48F5EC).withBold(true)));
        return cooldownTicks;
    }

    private int castTidalHeart(ServerLevel level, ServerPlayer player, ElayaPlayerComponent state, boolean shift) {
        if (shift) {
            // Режим 1: если Водоворот в полёте — телепорт прямо в центр орбы (tidal_dive_into_orb)
            if (state.hasActiveTidalOrb()) {
                Vec3 orbPos = state.consumeTidalOrbPos();
                player.teleportTo(orbPos.x, orbPos.y, orbPos.z);
                player.resetFallDistance();
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 2, true, false));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
                player.heal(4.0f);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(orbPos, orbPos).inflate(5.0), ent -> ent != player && ent.isAlive())) {
                    e.hurtServer(level, level.damageSources().sonicBoom(player), 12.0f);
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 2, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, true, false));
                }
                spawnTidalDoubleRing(level, orbPos, 2.8);
                level.playSound(null, BlockPos.containing(orbPos), ElayaSounds.TIDE_HEART_IMPLODE, SoundSource.PLAYERS, 1.05f, 1.0f);
                return 20;
            }
            // Режим 2: Нырок в Течение (40 тиков жидкой формы + выныривание, tidal_dive_cast)
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.SLOWNESS);
            player.removeEffect(MobEffects.WEAKNESS);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 2, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 2, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            dashForward(player, 1.45, 0.28);
            state.startTidalDive();
            level.sendParticles(elayaParticle("tidal_wave", ParticleTypes.SPLASH), player.getX(), player.getY() + 0.3, player.getZ(), 16, 1.1, 0.2, 1.1, 0.04);
            level.sendParticles(elayaParticle("tidal_bubble", ParticleTypes.BUBBLE_POP), player.getX(), player.getY() + 0.8, player.getZ(), 24, 0.8, 0.7, 0.8, 0.05);
            level.playSound(null, player.blockPosition(), ElayaSounds.TIDE_CRADLE_OPEN, SoundSource.PLAYERS, 1.05f, 1.05f);
            return shiftCooldownTicks;
        }
        // 1.2.3: Водоворот — запуск летящей 3D-орбы на 44 тика (tidal_vortex_cast)
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(1.2));
        state.launchTidalOrb(start, look);
        level.playSound(null, player.blockPosition(), ElayaSounds.TIDE_HEART_CAST, SoundSource.PLAYERS, 1.05f, 0.95f);
        return cooldownTicks;
    }

    public static void detonateTidalVortex(ServerLevel level, ServerPlayer player, Vec3 pos) {
        // 1.2.3: tidal_vortex_detonate — 16 armor-piercing урона + Левитация IV 1с в 5.5 бл., хил 4 HP + Щит I 5с
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.5), ent -> ent != player && ent.isAlive())) {
            e.hurtServer(level, level.damageSources().sonicBoom(player), 16.0f);
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 3, true, false));
        }
        player.heal(4.0f);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0, true, false));
        spawnTidalDoubleRing(level, pos, 3.0);
        level.playSound(null, BlockPos.containing(pos), ElayaSounds.TIDE_HEART_IMPLODE, SoundSource.PLAYERS, 1.05f, 1.0f);
    }

    public static void spawnTidalDoubleRing(ServerLevel level, Vec3 center, double radius) {
        ParticleOptions wave = elayaParticle("tidal_wave", ParticleTypes.SPLASH);
        for (int i = 0; i < 16; i++) {
            double a = i * (Math.PI / 8.0);
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            level.sendParticles(wave, center.x + cos * radius, center.y, center.z + sin * radius, 2, 0.08, 0.08, 0.08, 0.03);
            level.sendParticles(TIDAL_CYAN_DUST, center.x + cos * (radius * 0.6), center.y + 0.25, center.z + sin * (radius * 0.6), 2, 0.06, 0.06, 0.06, 0.01);
        }
    }

    private int castWayfarerAstrolabe(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shift) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (shift) {
            // 1.2.3: Сохранение Звёздного Маяка (q9z:f028)
            int bx = player.blockPosition().getX();
            int by = player.blockPosition().getY();
            int bz = player.blockPosition().getZ();
            tag.putDouble("beacon_x", player.getX());
            tag.putDouble("beacon_y", player.getY());
            tag.putDouble("beacon_z", player.getZ());
            tag.putString("beacon_dim", level.dimension().identifier().toString());
            tag.putBoolean("beacon_set", true);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.5, 0.6, 0.5, 0.04);
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.1, player.getZ(), 30, 0.6, 0.7, 0.6, 0.12);
            level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9f, 1.3f);
            player.sendOverlayMessage(Component.literal("✦ Звёздный Маяк сохранён: " + bx + " " + by + " " + bz).withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)));
            return 20;
        }
        if (tag.getBooleanOr("beacon_set", false)
                && level.dimension().identifier().toString().equals(tag.getStringOr("beacon_dim", ""))) {
            // 1.2.3: Телепорт к Звёздному Маяку (q9z:f029)
            double bx = tag.getDoubleOr("beacon_x", player.getX());
            double by = tag.getDoubleOr("beacon_y", player.getY());
            double bz = tag.getDoubleOr("beacon_z", player.getZ());
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 35, 0.5, 0.8, 0.5, 0.1);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.15f);
            player.teleportTo(bx, by, bz);
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, true, false));
            level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), bx, by + 1.0, bz, 30, 0.5, 0.8, 0.5, 0.06);
            level.playSound(null, BlockPos.containing(bx, by, bz), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.3f);
            player.sendOverlayMessage(Component.literal("✦ Возвращение к Звёздному Маяку! ✦").withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)));
            return cooldownTicks;
        }
        // 1.2.3: Зоркий Взор (q9z:f030)
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, 600, 0, true, false));
        level.sendParticles(elayaParticle("astro_rune", ParticleTypes.PORTAL), player.getX(), player.getY() + 1.0, player.getZ(), 22, 0.5, 0.6, 0.5, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.2f);
        player.sendOverlayMessage(Component.literal("✦ Зоркий Взор! (Shift + ПКМ — поставить Маяк)").withStyle(Style.EMPTY.withColor(0x9CE8FF).withBold(true)));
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
        // 1.2.3: 12-точечное кольцо arilo_ember + flame + celestial_ring (yarilo_supernova.mcfunction)
        double px = player.getX(), py = player.getY(), pz = player.getZ();
        level.sendParticles(elayaParticle("celestial_ring", ParticleTypes.FLAME), px, py + 1.0, pz, 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 12; i++) {
            double ang = i * (Math.PI / 6.0);
            double rx = Math.cos(ang) * 2.0;
            double rz = Math.sin(ang) * 2.0;
            level.sendParticles(elayaParticle("arilo_ember", ParticleTypes.FLAME), px + rx, py + 0.9, pz + rz, 2, 0.06, 0.06, 0.06, 0.01);
            level.sendParticles(ParticleTypes.FLAME, px + rx, py + 0.4, pz + rz, 2, 0.06, 0.06, 0.06, 0.01);
        }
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
