package com.noctolisium.noctoastral.elaya.component;

import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.elaya.entity.ElayaParticles;
import com.noctolisium.noctoastral.elaya.item.ElayaArtifactItem;
import com.noctolisium.noctoastral.elaya.sound.ElayaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Синхронизируемый CCA-компонент состояния артефактов ElayaPlus для игрока.
 * 1-в-1 порт серверных тиков Искры Грозы и Искры Пламени из оригинального ElayaPlus 1.2.3.
 */
public class ElayaPlayerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final int MAX_FLAME_HEAT = 5;
    public static final int FLAME_HEAT_DECAY_TICKS = 120; // 6 секунд

    // Искра Арилы: Гроза (1-в-1 с storm_*.mcfunction из ElayaPlus 1.2.3)
    public static final int MAX_STORM_STATIC = 100;
    public static final int MAX_STORM_CHARGES = 3;
    public static final int STORM_REGEN_THRESHOLD = 40;
    public static final int MAX_STORM_AIR_STEPS = 2;

    private final Player player;
    private int yariloHeat = 0;
    private int tidalCharges = 3;
    private int stormCombo = 0;
    private int anchorCooldownTicks = 0;

    // Искра Грозы — персистентные и синхронизируемые поля
    private int stormStatic = 0;
    private int stormCharges = MAX_STORM_CHARGES;
    private int stormRegen = 0;
    private int stormJumps = MAX_STORM_AIR_STEPS;
    private boolean stormFreeUsed = false;

    // Искра Грозы — таймеры и транзиентное состояние
    private int stormTickCounter = 0;
    private int stormAng = 0;
    private int stormStepCd = 0;
    private int stormGlideDelay = 0;
    private int stormAirWin = 0;
    private int stormRodCd = 0;
    private int stormHudSuppressTicks = 0;
    private boolean stormWasMax = false;
    private boolean stormWasAir = false;
    private int stormPrevX10 = 0;
    private int stormPrevZ10 = 0;
    private boolean stormHasPrevPos = false;

    // Активный Грозовой фронт (100% Статики -> каскад молний на 30 тиков)
    private Vec3 stormFrontPos = null;
    private int stormFrontAge = 0;

    // Искра Арилы: Пламя (CCA 8.2.0)
    private int flameHeatStacks = 0;
    private int flameHeatDecayTicks = 0;
    private int flameDashCd = 0;
    private int flameNovaCd = 0;
    private int flameTickCounter = 0;
    private int yariloOrbitAng = 0;
    private ResourceKey<Level> lastDimension = null;

    // Отложенные таймеры артефактов 1.2.3 (1-в-1 с .mcfunction)
    private static final DustParticleOptions TIDAL_CYAN_DUST = new DustParticleOptions(0x5CE1E6, 1.05f);
    private final List<UUID> sovMarkedTargets = new ArrayList<>();
    private int sovMarkTicks = 0;
    private final List<UUID> sovAscTargets = new ArrayList<>();
    private int sovAscTicks = 0;
    private final List<UUID> cubeJudgedTargets = new ArrayList<>();
    private int cubeJudgeTicks = 0;
    private Vec3 cubeAnchorPos = null;
    private int cubeAnchorTicks = 0;
    private final List<UUID> scytheReapedTargets = new ArrayList<>();
    private int scytheReapTicks = 0;
    private final List<UUID> sculkEchoTargets = new ArrayList<>();
    private int sculkEchoTicks = 0;
    private Vec3 tidalOrbPos = null;
    private Vec3 tidalOrbDir = null;
    private int tidalOrbTicks = 0;
    private int tidalDiveTicks = 0;

    public ElayaPlayerComponent(Player player) {
        this.player = player;
    }

    public int getYariloHeat() { return yariloHeat; }
    public int getTidalCharges() { return tidalCharges; }
    public int getStormCombo() { return stormCombo; }
    public int getStormStatic() { return stormStatic; }
    public int getStormCharges() { return stormCharges; }
    public int getStormAirWin() { return stormAirWin; }
    public int getAnchorCooldownTicks() { return anchorCooldownTicks; }

    public int getFlameHeatStacks() { return flameHeatStacks; }
    public int getFlameDashCd() { return flameDashCd; }
    public int getFlameNovaCd() { return flameNovaCd; }

    public void addYariloHeat(int delta) {
        this.yariloHeat = Math.max(0, Math.min(100, this.yariloHeat + delta));
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void setTidalCharges(int charges) {
        this.tidalCharges = Math.max(0, Math.min(5, charges));
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void incrementStormCombo() {
        this.stormCombo = Math.min(5, this.stormCombo + 1);
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void resetStormCombo() {
        if (this.stormCombo != 0) {
            this.stormCombo = 0;
            ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        }
    }

    public void setStormStatic(int value) {
        this.stormStatic = Math.max(0, Math.min(MAX_STORM_STATIC, value));
        this.stormWasMax = this.stormStatic >= MAX_STORM_STATIC;
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void addStormStatic(int delta) {
        setStormStatic(this.stormStatic + delta);
    }

    public int consumeStormStatic() {
        int val = this.stormStatic;
        if (val > 0) {
            this.stormStatic = 0;
            this.stormWasMax = false;
            ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        }
        return val;
    }

    public boolean consumeStormCharge() {
        if (this.stormCharges <= 0) {
            return false;
        }
        this.stormCharges--;
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        return true;
    }

    public void refillStormCharges() {
        this.stormCharges = MAX_STORM_CHARGES;
        this.stormRegen = 0;
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void onStormRocketJump() {
        this.stormAirWin = 60;
        this.stormGlideDelay = 10;
        this.stormWasAir = true;
    }

    public void suppressStormHud(int ticks) {
        this.stormHudSuppressTicks = Math.max(this.stormHudSuppressTicks, ticks);
    }

    public boolean canTriggerStormRod() {
        return this.stormRodCd <= 0;
    }

    public void markStormRodTriggered() {
        this.stormRodCd = 40;
        this.stormStatic = MAX_STORM_STATIC;
        this.stormWasMax = true;
        this.stormCharges = MAX_STORM_CHARGES;
        this.stormRegen = 0;
        this.stormHudSuppressTicks = 30;
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void spawnStormFront(Vec3 pos) {
        this.stormFrontPos = pos;
        this.stormFrontAge = 0;
    }

    public void scheduleSovereignMark(List<UUID> targets) {
        this.sovMarkedTargets.clear();
        this.sovMarkedTargets.addAll(targets);
        this.sovMarkTicks = 22;
    }

    public void scheduleSovereignAscension(List<UUID> targets) {
        this.sovAscTargets.clear();
        this.sovAscTargets.addAll(targets);
        this.sovAscTicks = 26;
    }

    public void scheduleCubeJudgment(List<UUID> targets) {
        this.cubeJudgedTargets.clear();
        this.cubeJudgedTargets.addAll(targets);
        this.cubeJudgeTicks = 24;
    }

    public boolean hasCubeAnchor() {
        return this.cubeAnchorPos != null && this.cubeAnchorTicks > 0;
    }

    public void setCubeAnchor(Vec3 pos) {
        this.cubeAnchorPos = pos;
        this.cubeAnchorTicks = 120;
    }

    public Vec3 consumeCubeAnchor() {
        Vec3 pos = this.cubeAnchorPos;
        this.cubeAnchorPos = null;
        this.cubeAnchorTicks = 0;
        return pos;
    }

    public void scheduleScytheReap(List<UUID> targets) {
        this.scytheReapedTargets.clear();
        this.scytheReapedTargets.addAll(targets);
        this.scytheReapTicks = 20;
    }

    public void scheduleSculkSecondEcho(List<UUID> targets) {
        this.sculkEchoTargets.clear();
        this.sculkEchoTargets.addAll(targets);
        this.sculkEchoTicks = 24;
    }

    public boolean hasActiveTidalOrb() {
        return this.tidalOrbPos != null;
    }

    public void launchTidalOrb(Vec3 start, Vec3 dir) {
        this.tidalOrbPos = start;
        this.tidalOrbDir = dir.normalize();
        this.tidalOrbTicks = 0;
    }

    public Vec3 consumeTidalOrbPos() {
        Vec3 pos = this.tidalOrbPos;
        this.tidalOrbPos = null;
        this.tidalOrbDir = null;
        this.tidalOrbTicks = 0;
        return pos;
    }

    public void startTidalDive() {
        this.tidalDiveTicks = 40;
    }

    public void resetStormTransientState() {
        this.stormJumps = MAX_STORM_AIR_STEPS;
        this.stormFreeUsed = false;
        this.stormStepCd = 0;
        this.stormGlideDelay = 0;
        this.stormAirWin = 0;
        this.stormRodCd = 0;
        this.stormWasAir = false;
        this.stormHasPrevPos = false;
        this.stormFrontPos = null;
        this.stormFrontAge = 0;
        this.sovMarkedTargets.clear();
        this.sovMarkTicks = 0;
        this.sovAscTargets.clear();
        this.sovAscTicks = 0;
        this.cubeJudgedTargets.clear();
        this.cubeJudgeTicks = 0;
        this.cubeAnchorPos = null;
        this.cubeAnchorTicks = 0;
        this.scytheReapedTargets.clear();
        this.scytheReapTicks = 0;
        this.sculkEchoTargets.clear();
        this.sculkEchoTicks = 0;
        this.tidalOrbPos = null;
        this.tidalOrbDir = null;
        this.tidalOrbTicks = 0;
        this.tidalDiveTicks = 0;
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void setAnchorCooldownTicks(int ticks) {
        this.anchorCooldownTicks = Math.max(0, ticks);
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void addFlameHeat(int delta) {
        int prev = this.flameHeatStacks;
        this.flameHeatStacks = Math.max(0, Math.min(MAX_FLAME_HEAT, this.flameHeatStacks + delta));
        if (this.flameHeatStacks > 0) {
            this.flameHeatDecayTicks = FLAME_HEAT_DECAY_TICKS;
        } else {
            this.flameHeatDecayTicks = 0;
        }
        if (prev < MAX_FLAME_HEAT && this.flameHeatStacks == MAX_FLAME_HEAT && this.player.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.player.blockPosition(), ElayaSounds.SPARK_FLAME_MAX_HEAT, SoundSource.PLAYERS, 0.9f, 1.15f);
        }
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public int consumeAllFlameHeat() {
        int stacks = this.flameHeatStacks;
        if (stacks > 0) {
            this.flameHeatStacks = 0;
            this.flameHeatDecayTicks = 0;
            ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        }
        return stacks;
    }

    public void setFlameDashCd(int ticks) {
        this.flameDashCd = Math.max(0, ticks);
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void setFlameNovaCd(int ticks) {
        this.flameNovaCd = Math.max(0, ticks);
        ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
    }

    public void resetFlameTransientState() {
        if (this.flameHeatStacks != 0 || this.flameHeatDecayTicks != 0) {
            this.flameHeatStacks = 0;
            this.flameHeatDecayTicks = 0;
            ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        }
    }

    private static ParticleOptions ep(String name, ParticleOptions fallback) {
        ParticleOptions p = ElayaParticles.ALL.get(name);
        return p != null ? p : fallback;
    }

    @Override
    public void serverTick() {
        boolean dirty = false;
        if (yariloHeat > 0) {
            yariloHeat--;
            dirty = true;
        }
        if (anchorCooldownTicks > 0) {
            anchorCooldownTicks--;
            dirty = true;
        }

        // Сброс временных состояний при смене измерения
        ResourceKey<Level> currentDim = this.player.level().dimension();
        if (this.lastDimension != null && !this.lastDimension.equals(currentDim)) {
            this.lastDimension = currentDim;
            resetFlameTransientState();
            resetStormTransientState();
        } else if (this.lastDimension == null) {
            this.lastDimension = currentDim;
        }

        // Пошаговые отложенные механики артефактов 1.2.3 (каждый тик)
        if (this.player instanceof ServerPlayer sp1 && this.player.level() instanceof ServerLevel sl1) {
            tickArtifactDelayedEffects(sl1, sp1);
        }

        // Тик Искры Грозы и активного Грозового фронта (раз в 2 тика — 1-в-1 с storm_tick.mcfunction)
        stormTickCounter++;
        if (stormStepCd > 0) stormStepCd--;
        if (stormGlideDelay > 0) stormGlideDelay--;
        if (stormAirWin > 0) stormAirWin--;
        if (stormRodCd > 0) stormRodCd--;
        if (stormHudSuppressTicks > 0) stormHudSuppressTicks--;

        if ((stormTickCounter % 2) == 0 && this.player instanceof ServerPlayer sp && this.player.level() instanceof ServerLevel sl) {
            stormAng = (stormAng + 1) % 8;

            // Активный Грозовой фронт (100% Статики -> каскад молний на 30 тиков)
            if (stormFrontPos != null) {
                tickStormFront(sl, sp);
            }

            // Пассивный тик Искры Грозы, если она в основной или левой руке
            if (ElayaArtifactItem.isHoldingStormSpark(sp)) {
                if (tickStormSpark(sl, sp)) {
                    dirty = true;
                }
            } else {
                stormHasPrevPos = false;
            }

            // Орбита углей Искры Пламени (yarilo_passive_tick.mcfunction)
            if (yariloHeat > 0 && ElayaArtifactItem.isHoldingYariloEmber(sp)) {
                yariloOrbitAng = (yariloOrbitAng + 1) % 8;
                tickYariloOrbitFx(sl, sp);
            }
        }

        // Редкий тик Искры Пламени (раз в 5 тиков)
        flameTickCounter++;
        if ((flameTickCounter % 5) == 0) {
            if (flameDashCd > 0) {
                flameDashCd = Math.max(0, flameDashCd - 5);
                dirty = true;
            }
            if (flameNovaCd > 0) {
                flameNovaCd = Math.max(0, flameNovaCd - 5);
                dirty = true;
            }
            if (flameHeatStacks > 0) {
                flameHeatDecayTicks -= 5;
                if (flameHeatDecayTicks <= 0) {
                    flameHeatStacks--;
                    flameHeatDecayTicks = flameHeatStacks > 0 ? FLAME_HEAT_DECAY_TICKS : 0;
                    dirty = true;
                }
                if (flameHeatStacks == MAX_FLAME_HEAT
                        && this.player.level() instanceof ServerLevel sl
                        && ElayaParticles.FLAME_EMBER_ORBIT != null) {
                    double baseAngle = (flameTickCounter * 0.18);
                    double cx = this.player.getX();
                    double cy = this.player.getY() + 1.15;
                    double cz = this.player.getZ();
                    for (int i = 0; i < MAX_FLAME_HEAT; i++) {
                        double a = baseAngle + i * (Math.PI * 2.0 / MAX_FLAME_HEAT);
                        sl.sendParticles(
                                ElayaParticles.FLAME_EMBER_ORBIT,
                                cx + Math.cos(a) * 1.15,
                                cy + Math.sin(baseAngle * 0.7 + i) * 0.25,
                                cz + Math.sin(a) * 1.15,
                                1, 0.02, 0.02, 0.02, 0.0
                        );
                    }
                }
            }
        }

        if (dirty) {
            ModComponents.ELAYA_PLAYER_STATE.sync(this.player);
        }
    }

    private boolean tickStormSpark(ServerLevel sl, ServerPlayer sp) {
        boolean dirty = false;
        boolean onGround = sp.onGround();
        boolean airborne = !onGround && !sp.isInWater() && !sp.onClimbable();

        if (onGround) {
            if (stormWasAir && stormAirWin > 0) {
                // storm_land_fx.mcfunction
                sl.sendParticles(ep("celestial_ring", ParticleTypes.CLOUD), sp.getX(), sp.getY() + 0.1, sp.getZ(), 1, 0.1, 0.02, 0.1, 0.0);
                sl.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.15, sp.getZ(), 10, 0.6, 0.05, 0.6, 0.06);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.getX(), sp.getY() + 0.2, sp.getZ(), 12, 0.55, 0.1, 0.55, 0.12);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BREEZE_LAND, SoundSource.PLAYERS, 0.5f, 1.3f);
            }
            stormWasAir = false;
            stormJumps = MAX_STORM_AIR_STEPS;
            stormFreeUsed = false;
        } else if (airborne) {
            stormWasAir = true;
        }

        // Отслеживание движения и высоты (1-в-1 с storm_passive_tick.mcfunction)
        int curX10 = (int) Math.floor(sp.getX() * 10.0);
        int curZ10 = (int) Math.floor(sp.getZ() * 10.0);
        boolean moved = stormHasPrevPos && (curX10 != stormPrevX10 || curZ10 != stormPrevZ10);
        stormPrevX10 = curX10;
        stormPrevZ10 = curZ10;
        stormHasPrevPos = true;

        int prevStatic = stormStatic;
        if (moved) {
            stormStatic += 1;
            if (sp.isSprinting()) stormStatic += 1;
            if (sp.getY() >= 95.0) stormStatic += 1;
        }
        if (airborne) {
            stormStatic += 2;
        }
        if (stormStatic > MAX_STORM_STATIC) {
            stormStatic = MAX_STORM_STATIC;
        }
        if (!moved && onGround && stormAng == 0 && stormStatic > 0) {
            stormStatic -= 1;
        }

        if (stormStatic >= MAX_STORM_STATIC && !stormWasMax) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.65f, 1.85f);
            sl.sendParticles(ep("celestial_ring", ParticleTypes.ELECTRIC_SPARK), sp.getX(), sp.getY() + 1.0, sp.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            stormWasMax = true;
        } else if (stormStatic < MAX_STORM_STATIC) {
            stormWasMax = false;
        }
        if (stormStatic != prevStatic) {
            dirty = true;
        }

        // Регенерация 3 зарядов Копья молнии (storm_regen_charge.mcfunction)
        if (stormCharges < MAX_STORM_CHARGES) {
            stormRegen += 1;
            if (moved) stormRegen += 1;
            if (airborne) stormRegen += 2;
            if (stormRegen >= STORM_REGEN_THRESHOLD) {
                stormRegen = 0;
                stormCharges = Math.min(MAX_STORM_CHARGES, stormCharges + 1);
                sl.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35f, 1.8f);
                dirty = true;
            }
        }

        // Громоотвод: близость молнии в 12 бл. (storm_lightning_rod_proc.mcfunction)
        AABB rodBox = sp.getBoundingBox().inflate(12.0);
        if (!sl.getEntitiesOfClass(LightningBolt.class, rodBox).isEmpty()) {
            sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, true, false));
            sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            if (stormRodCd <= 0) {
                ElayaArtifactItem.onStormLightningStruck(sl, sp);
                dirty = true;
            }
        }

        // Shift в воздухе — Воздушный шаг (до 2 раз, на 100% Статики 1-й бесплатен) + Штормовое парение
        if (airborne && sp.isShiftKeyDown()) {
            if (stormStepCd <= 0 && stormJumps > 0) {
                performStormAirStep(sl, sp);
                dirty = true;
            } else if (stormGlideDelay <= 0) {
                performStormGlideTick(sl, sp);
            }
        }

        // Аура статики (storm_aura_fx.mcfunction)
        tickStormAuraFx(sl, sp);

        // Actionbar HUD (storm_hud.mcfunction)
        if (stormHudSuppressTicks <= 0) {
            sendStormHud(sp);
        }

        return dirty;
    }

    private void performStormAirStep(ServerLevel sl, ServerPlayer sp) {
        stormStepCd = 10;
        stormGlideDelay = 8;
        stormAirWin = 60;

        boolean usedFree = false;
        if (stormStatic >= MAX_STORM_STATIC && !stormFreeUsed) {
            usedFree = true;
            stormFreeUsed = true;
            sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.85f);
        } else {
            stormJumps = Math.max(0, stormJumps - 1);
        }

        stormStatic = Math.min(MAX_STORM_STATIC, stormStatic + 10);

        // Направленный рывок вверх и вперёд по взгляду (storm_air_step.mcfunction)
        sp.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 8, 5, true, false));
        sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
        Vec3 look = sp.getLookAngle().normalize();
        sp.setDeltaMovement(look.x * 1.15, Math.max(0.78, look.y * 0.6 + 0.65), look.z * 1.15);
        sp.resetFallDistance();
        sp.syncVelocity = true;

        // Вихревое кольцо и крылья ветра под ногами
        double px = sp.getX(), py = sp.getY(), pz = sp.getZ();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        sl.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, px, py + 0.1, pz, 1, 0.2, 0.05, 0.2, 0.0);
        sl.sendParticles(ep("celestial_ring", ParticleTypes.CLOUD), px, py + 0.15, pz, 1, 0.1, 0.02, 0.1, 0.0);
        sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), px, py + 0.2, pz, 10, 0.55, 0.08, 0.55, 0.03);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py + 0.25, pz, 22, 0.7, 0.15, 0.7, 0.18);
        Vec3 leftWing = sp.position().add(right.scale(-0.9)).add(0, 0.7, 0).add(look.scale(-0.3));
        Vec3 rightWing = sp.position().add(right.scale(0.9)).add(0, 0.7, 0).add(look.scale(-0.3));
        sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), leftWing.x, leftWing.y, leftWing.z, 6, 0.12, 0.18, 0.12, 0.04);
        sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), rightWing.x, rightWing.y, rightWing.z, 6, 0.12, 0.18, 0.12, 0.04);
        sl.sendParticles(ParticleTypes.CLOUD, px - right.x * 0.7, py + 0.2, pz - right.z * 0.7, 5, 0.15, 0.08, 0.15, 0.03);
        sl.sendParticles(ParticleTypes.CLOUD, px + right.x * 0.7, py + 0.2, pz + right.z * 0.7, 5, 0.15, 0.08, 0.15, 0.03);

        sl.playSound(null, sp.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.95f, 1.35f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.65f, 1.5f);
        if (usedFree) {
            suppressStormHud(16);
            sp.sendOverlayMessage(Component.literal("⚡ Бесплатный Воздушный шаг (100% Статики)!").withStyle(Style.EMPTY.withColor(0x68E8FF).withBold(true)));
        }
    }

    private void performStormGlideTick(ServerLevel sl, ServerPlayer sp) {
        // storm_glide_tick.mcfunction: плавное парение на потоках ветра при удержании Shift в воздухе
        sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, true, false));
        sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 20, 1, true, false));
        if (stormAng == 0) {
            stormStatic = Math.min(MAX_STORM_STATIC, stormStatic + 1);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.35f, 1.4f);
        }
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        Vec3 back = sp.position().add(look.scale(-0.45));

        sl.sendParticles(ParticleTypes.CLOUD, back.x - right.x * 0.95, back.y + 0.9, back.z - right.z * 0.95, 2, 0.08, 0.1, 0.08, 0.01);
        sl.sendParticles(ParticleTypes.CLOUD, back.x + right.x * 0.95, back.y + 0.9, back.z + right.z * 0.95, 2, 0.08, 0.1, 0.08, 0.01);
        sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), back.x - right.x * 0.75, back.y + 0.75, back.z - right.z * 0.75, 2, 0.06, 0.08, 0.06, 0.01);
        sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), back.x + right.x * 0.75, back.y + 0.75, back.z + right.z * 0.75, 2, 0.06, 0.08, 0.06, 0.01);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y + 0.4, back.z, 4, 0.45, 0.2, 0.45, 0.05);
        if (stormAng == 2) {
            sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), back.x - right.x * 1.1, back.y + 1.0, back.z - right.z * 1.1, 2, 0.05, 0.05, 0.05, 0.02);
        } else if (stormAng == 6) {
            sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), back.x + right.x * 1.1, back.y + 1.0, back.z + right.z * 1.1, 2, 0.05, 0.05, 0.05, 0.02);
        }
    }

    private void tickStormAuraFx(ServerLevel sl, ServerPlayer sp) {
        double px = sp.getX(), py = sp.getY(), pz = sp.getZ();
        if (stormStatic >= 30) {
            if (stormAng == 0) sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), px + 0.85, py + 1.1, pz, 2, 0.03, 0.03, 0.03, 0.0);
            else if (stormAng == 2) sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), px, py + 1.1, pz + 0.85, 2, 0.03, 0.03, 0.03, 0.0);
            else if (stormAng == 4) sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), px - 0.85, py + 1.1, pz, 2, 0.03, 0.03, 0.03, 0.0);
            else if (stormAng == 6) sl.sendParticles(ep("sift_pulse", ParticleTypes.ELECTRIC_SPARK), px, py + 1.1, pz - 0.85, 2, 0.03, 0.03, 0.03, 0.0);
        }
        if (stormStatic >= 65) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py + 1.0, pz, 2, 0.45, 0.55, 0.45, 0.04);
        }
        if (stormStatic >= MAX_STORM_STATIC) {
            if (stormAng == 1) sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), px + 0.65, py + 1.35, pz + 0.65, 2, 0.04, 0.04, 0.04, 0.0);
            else if (stormAng == 3) sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), px - 0.65, py + 1.35, pz + 0.65, 2, 0.04, 0.04, 0.04, 0.0);
            else if (stormAng == 5) sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), px - 0.65, py + 1.35, pz - 0.65, 2, 0.04, 0.04, 0.04, 0.0);
            else if (stormAng == 7) sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), px + 0.65, py + 1.35, pz - 0.65, 2, 0.04, 0.04, 0.04, 0.0);
        }
    }

    private void sendStormHud(ServerPlayer sp) {
        MutableComponent hud;
        int filledColor = stormStatic >= MAX_STORM_STATIC ? 0x48F5EC : 0x60D5FF;
        if (stormStatic >= MAX_STORM_STATIC) {
            hud = Component.literal("⚡ 100% [ШТОРМ!] ").withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true))
                    .append(Component.literal("| Копьё: ").withStyle(Style.EMPTY.withColor(0x8CAEB4)));
        } else {
            hud = Component.literal("⚡ Статика: ").withStyle(Style.EMPTY.withColor(0x60D5FF).withBold(true))
                    .append(Component.literal(String.valueOf(stormStatic)).withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)))
                    .append(Component.literal("%  |  Копьё: ").withStyle(Style.EMPTY.withColor(0x8CAEB4)));
        }
        StringBuilder filled = new StringBuilder();
        StringBuilder empty = new StringBuilder();
        for (int i = 0; i < MAX_STORM_CHARGES; i++) {
            if (i < stormCharges) {
                if (!filled.isEmpty()) filled.append(" ");
                filled.append("◈");
            } else {
                if (!empty.isEmpty() || !filled.isEmpty()) empty.append(" ");
                empty.append("◇");
            }
        }
        if (!filled.isEmpty()) {
            hud.append(Component.literal(filled.toString()).withStyle(Style.EMPTY.withColor(filledColor).withBold(true)));
        }
        if (!empty.isEmpty()) {
            hud.append(Component.literal(empty.toString()).withStyle(Style.EMPTY.withColor(0x4E5D66)));
        }
        sp.sendOverlayMessage(hud);
    }

    private void tickStormFront(ServerLevel sl, ServerPlayer sp) {
        stormFrontAge += 2;
        Vec3 c = stormFrontPos;
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 0.4, c.z, 14, 3.2, 0.2, 3.2, 0.05);
        sl.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 3.8, c.z, 6, 3.0, 0.3, 3.0, 0.02);
        if (stormFrontAge == 14) {
            sl.sendParticles(ep("celestial_ring", ParticleTypes.ELECTRIC_SPARK), c.x, c.y + 0.4, c.z, 3, 1.8, 0.1, 1.8, 0.0);
        } else if (stormFrontAge == 24) {
            sl.sendParticles(ep("celestial_ring", ParticleTypes.ELECTRIC_SPARK), c.x, c.y + 0.5, c.z, 4, 2.2, 0.1, 2.2, 0.0);
        }

        if (stormFrontAge == 8) {
            strikeStormFrontPoint(sl, sp, c.add(3.2, 0, 1.8));
            strikeStormFrontPoint(sl, sp, c.add(-3.2, 0, -1.8));
        } else if (stormFrontAge == 18) {
            strikeStormFrontPoint(sl, sp, c.add(-1.5, 0, 5.2));
            strikeStormFrontPoint(sl, sp, c.add(4.8, 0, -2.5));
            strikeStormFrontPoint(sl, sp, c.add(-4.2, 0, -3.6));
        } else if (stormFrontAge == 28) {
            // storm_front_finale.mcfunction
            ElayaArtifactItem.spawnStormVisualBoltFx(sl, c);
            sl.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1.2, c.z, 1, 0.0, 0.0, 0.0, 0.0);
            sl.sendParticles(ep("celestial_ring", ParticleTypes.ELECTRIC_SPARK), c.x, c.y + 0.5, c.z, 4, 1.2, 0.1, 1.2, 0.0);
            sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
            AABB finaleBox = new AABB(c, c).inflate(7.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finaleBox, ent -> ent != sp && ent.isAlive())) {
                e.hurtServer(sl, sl.damageSources().lightningBolt(), 10.0f);
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 5, true, false));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, true, false));
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.4, 0.5, 0.4, 0.18);
            }
        }
        if (stormFrontAge >= 30) {
            stormFrontPos = null;
            stormFrontAge = 0;
        }
    }

    private void strikeStormFrontPoint(ServerLevel sl, ServerPlayer sp, Vec3 pos) {
        ElayaArtifactItem.spawnStormVisualBoltFx(sl, pos);
        AABB box = new AABB(pos, pos).inflate(3.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent != sp && ent.isAlive())) {
            e.hurtServer(sl, sl.damageSources().lightningBolt(), 8.0f);
            if (e.isInWaterOrRain()) {
                e.hurtServer(sl, sl.damageSources().magic(), 4.0f);
            }
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 2, true, false));
        }
    }

    private void tickYariloOrbitFx(ServerLevel sl, ServerPlayer sp) {
        int stacks = Math.min(4, (yariloHeat + 24) / 25);
        double a = yariloOrbitAng * (Math.PI / 4.0);
        double cx = sp.getX(), cy = sp.getY() + 1.15, cz = sp.getZ();
        if (stacks >= 1) {
            sl.sendParticles(ep("arilo_ember", ParticleTypes.FLAME), cx + Math.cos(a) * 0.95, cy, cz + Math.sin(a) * 0.95, 2, 0.03, 0.03, 0.03, 0.0);
        }
        if (stacks >= 2) {
            sl.sendParticles(ep("eclipse_wisp", ParticleTypes.FLAME), cx - Math.cos(a) * 0.95, cy, cz - Math.sin(a) * 0.95, 2, 0.03, 0.03, 0.03, 0.0);
        }
        if (stacks >= 3) {
            sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), cx - Math.sin(a) * 0.95, cy, cz + Math.cos(a) * 0.95, 2, 0.03, 0.03, 0.03, 0.0);
        }
        if (stacks >= 4) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + Math.sin(a) * 0.95, cy, cz - Math.cos(a) * 0.95, 2, 0.03, 0.03, 0.03, 0.0);
        }
    }

    private void tickArtifactDelayedEffects(ServerLevel sl, ServerPlayer sp) {
        // 1. Владыка Арилы — подрыв меток Катаклизма через 22 тика
        if (sovMarkTicks > 0 && --sovMarkTicks == 0) {
            int hit = 0;
            for (UUID id : sovMarkedTargets) {
                Entity ent = sl.getEntity(id);
                if (ent instanceof LivingEntity target && target.isAlive()) {
                    spawnVisualBolt(sl, target.position());
                    target.hurtServer(sl, sl.damageSources().sonicBoom(sp), 18.0f);
                    sl.sendParticles(ep("celestial_ring", ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0, target.getZ(), 32, 0.8, 0.6, 0.8, 0.04);
                    sl.sendParticles(ep("arilo_ember", ParticleTypes.FLAME), target.getX(), target.getY() + 1.0, target.getZ(), 35, 0.7, 0.7, 0.7, 0.06);
                    sl.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.25f);
                    hit++;
                }
            }
            sovMarkedTargets.clear();
            if (hit > 0) {
                sp.heal(6.0f);
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 2, true, false));
                sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, true, false));
                sp.sendOverlayMessage(Component.literal("✦ Печать Арилы свершилась! (+3 сердца, Щит III) ✦").withStyle(Style.EMPTY.withColor(0xFFD858).withBold(true)));
            }
        }

        // 2. Владыка Арилы — обрушение Вознесения через 26 тиков
        if (sovAscTicks > 0 && --sovAscTicks == 0) {
            int hit = 0;
            for (UUID id : sovAscTargets) {
                Entity ent = sl.getEntity(id);
                if (ent instanceof LivingEntity target && target.isAlive()) {
                    spawnVisualBolt(sl, target.position());
                    target.hurtServer(sl, sl.damageSources().sonicBoom(sp), 16.0f);
                    sl.sendParticles(ep("celestial_ring", ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0, target.getZ(), 38, 0.9, 0.7, 0.9, 0.05);
                    sl.sendParticles(ep("arilo_ember", ParticleTypes.FLAME), target.getX(), target.getY() + 1.0, target.getZ(), 42, 0.8, 0.8, 0.8, 0.07);
                    sl.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.65f, 1.35f);
                    hit++;
                }
            }
            sovAscTargets.clear();
            if (hit > 0) {
                sp.sendOverlayMessage(Component.literal("✦ Пламя Четырёх Искр обрушилось! ✦").withStyle(Style.EMPTY.withColor(0xFF9F43).withBold(true)));
            }
        }

        // 3. Небесный Куб — исполнение Суда Небесных Граней через 24 тика
        if (cubeJudgeTicks > 0 && --cubeJudgeTicks == 0) {
            int hit = 0;
            for (UUID id : cubeJudgedTargets) {
                Entity ent = sl.getEntity(id);
                if (ent instanceof LivingEntity target && target.isAlive()) {
                    target.hurtServer(sl, sl.damageSources().sonicBoom(sp), 16.0f);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, true, false));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, true, false));
                    sl.sendParticles(ep("celestial_ring", ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
                    sl.sendParticles(ep("celestial_slash", ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0, target.getZ(), 26, 0.7, 0.7, 0.7, 0.04);
                    sl.sendParticles(ep("celestial_star", ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.7, 0.7, 0.7, 0.05);
                    sl.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.65f, 1.75f);
                    hit++;
                }
            }
            cubeJudgedTargets.clear();
            if (hit > 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
                sp.sendOverlayMessage(Component.literal("✦ Суд Небесных Граней исполнен! ✦").withStyle(Style.EMPTY.withColor(0x8CE8FF).withBold(true)));
            }
        }

        // 4. Небесный Куб — истечение 6-секундного якоря Обращения Пространства
        if (cubeAnchorTicks > 0 && --cubeAnchorTicks == 0 && cubeAnchorPos != null) {
            cubeAnchorPos = null;
            ItemStack main = sp.getMainHandItem();
            ItemStack off = sp.getOffhandItem();
            if (main.getItem() instanceof ElayaArtifactItem a && a.getAbilityKind() == ElayaArtifactItem.AbilityKind.CELESTIAL_CUBE) {
                sp.getCooldowns().addCooldown(main, 360);
            } else if (off.getItem() instanceof ElayaArtifactItem a && a.getAbilityKind() == ElayaArtifactItem.AbilityKind.CELESTIAL_CUBE) {
                sp.getCooldowns().addCooldown(off, 360);
            }
            sp.sendOverlayMessage(Component.literal("✦ Якорь пространства рассеялся").withStyle(Style.EMPTY.withColor(0x8CAEB4)));
        }

        // 5. Багровая Коса — детонация Багровой Жатвы через 20 тиков
        if (scytheReapTicks > 0 && --scytheReapTicks == 0) {
            int hit = 0;
            for (UUID id : scytheReapedTargets) {
                Entity ent = sl.getEntity(id);
                if (ent instanceof LivingEntity target && target.isAlive()) {
                    target.hurtServer(sl, sl.damageSources().sonicBoom(sp), 14.0f);
                    target.igniteForSeconds(8);
                    sl.sendParticles(ep("crimson_slash", ParticleTypes.FLAME), target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.65, 0.65, 0.65, 0.05);
                    sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 24, 0.6, 0.6, 0.6, 0.08);
                    sl.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.35f);
                    hit++;
                }
            }
            scytheReapedTargets.clear();
            if (hit > 0) {
                sp.heal(4.0f);
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false));
                sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, true, false));
                sp.sendOverlayMessage(Component.literal("✦ Жатва свершилась! (+2 сердца, Сила I) ✦").withStyle(Style.EMPTY.withColor(0xFF3B5C).withBold(true)));
            }
        }

        // 6. Скалк-Двуручник — Второе Эхо Глубин через 24 тика
        if (sculkEchoTicks > 0 && --sculkEchoTicks == 0) {
            int hit = 0;
            for (UUID id : sculkEchoTargets) {
                Entity ent = sl.getEntity(id);
                if (ent instanceof LivingEntity target && target.isAlive()) {
                    target.hurtServer(sl, sl.damageSources().sonicBoom(sp), 12.0f);
                    sl.sendParticles(ep("sculk_cleave", ParticleTypes.SONIC_BOOM), target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.7, 0.7, 0.7, 0.05);
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.6, 0.6, 0.6, 0.06);
                    sl.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6f, 1.2f);
                    hit++;
                }
            }
            sculkEchoTargets.clear();
            if (hit > 0) {
                sp.sendOverlayMessage(Component.literal("✦ Второе Эхо Глубин! ✦").withStyle(Style.EMPTY.withColor(0x29F0E3).withBold(true)));
            }
        }

        // 7. Сердце Прилива — полёт 3D-Водоворота (44 тика, 0.72 бл/тик)
        if (tidalOrbPos != null && tidalOrbDir != null) {
            tidalOrbTicks++;
            Vec3 next = tidalOrbPos.add(tidalOrbDir.scale(0.72));
            BlockPos nextBp = BlockPos.containing(next);
            boolean hitWall = !sl.getBlockState(nextBp).getCollisionShape(sl, nextBp).isEmpty();
            tidalOrbPos = next;

            for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, new AABB(tidalOrbPos, tidalOrbPos).inflate(2.8), p -> p.getOwner() != sp)) {
                proj.discard();
            }
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(tidalOrbPos, tidalOrbPos).inflate(5.0), ent -> ent != sp && ent.isAlive())) {
                Vec3 pull = tidalOrbPos.subtract(e.position());
                if (pull.lengthSqr() > 0.04) {
                    Vec3 v = pull.normalize().scale(0.32);
                    e.setDeltaMovement(v.x, Math.max(0.08, v.y * 0.4), v.z);
                    e.syncVelocity = true;
                }
                if (tidalOrbTicks % 6 == 0 && e.position().distanceToSqr(tidalOrbPos) <= 4.2 * 4.2) {
                    e.hurtServer(sl, sl.damageSources().magic(), 2.0f);
                }
            }
            sl.sendParticles(ep("tidal_bubble", ParticleTypes.BUBBLE_POP), tidalOrbPos.x, tidalOrbPos.y, tidalOrbPos.z, 4, 0.6, 0.6, 0.6, 0.03);
            sl.sendParticles(ep("tidal_wave", ParticleTypes.SPLASH), tidalOrbPos.x, tidalOrbPos.y, tidalOrbPos.z, 3, 0.7, 0.5, 0.7, 0.04);
            sl.sendParticles(ParticleTypes.GLOW, tidalOrbPos.x, tidalOrbPos.y, tidalOrbPos.z, 3, 0.5, 0.5, 0.5, 0.02);
            sl.sendParticles(TIDAL_CYAN_DUST, tidalOrbPos.x, tidalOrbPos.y, tidalOrbPos.z, 6, 0.65, 0.65, 0.65, 0.02);

            if (hitWall || tidalOrbTicks >= 44) {
                Vec3 detonateAt = tidalOrbPos;
                tidalOrbPos = null;
                tidalOrbDir = null;
                tidalOrbTicks = 0;
                ElayaArtifactItem.detonateTidalVortex(sl, sp, detonateAt);
            }
        }

        // 8. Сердце Прилива — Нырок в Течение (40 тиков жидкой формы + выныривание)
        if (tidalDiveTicks > 0) {
            tidalDiveTicks--;
            for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(2.2), p -> p.getOwner() != sp)) {
                proj.discard();
            }
            sl.sendParticles(ep("tidal_bubble", ParticleTypes.BUBBLE_POP), sp.getX(), sp.getY() + 0.6, sp.getZ(), 4, 0.45, 0.4, 0.45, 0.03);
            sl.sendParticles(ep("tidal_wave", ParticleTypes.SPLASH), sp.getX(), sp.getY() + 0.4, sp.getZ(), 2, 0.5, 0.25, 0.5, 0.03);
            sl.sendParticles(ParticleTypes.GLOW, sp.getX(), sp.getY() + 0.6, sp.getZ(), 2, 0.4, 0.4, 0.4, 0.02);
            sl.sendParticles(TIDAL_CYAN_DUST, sp.getX(), sp.getY() + 0.5, sp.getZ(), 5, 0.4, 0.35, 0.4, 0.01);

            if (tidalDiveTicks == 0) {
                AABB burstBox = sp.getBoundingBox().inflate(4.2);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, burstBox, ent -> ent != sp && ent.isAlive())) {
                    e.hurtServer(sl, sl.damageSources().magic(), 8.0f);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, true, false));
                    Vec3 push = e.position().subtract(sp.position());
                    if (push.lengthSqr() > 1e-4) {
                        Vec3 v = push.normalize().scale(0.85);
                        e.setDeltaMovement(v.x, 0.35, v.z);
                        e.syncVelocity = true;
                    }
                }
                ElayaArtifactItem.spawnTidalDoubleRing(sl, sp.position().add(0, 0.4, 0), 2.4);
                sl.playSound(null, sp.blockPosition(), ElayaSounds.TIDE_CRADLE_CLOSE, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    private static void spawnVisualBolt(ServerLevel sl, Vec3 pos) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
        }
    }

    @Override
    public void readData(ValueInput input) {
        this.yariloHeat = input.getIntOr("yarilo_heat", 0);
        this.tidalCharges = input.getIntOr("tidal_charges", 3);
        this.stormCombo = input.getIntOr("storm_combo", 0);
        this.stormStatic = input.getIntOr("storm_static", 0);
        this.stormCharges = input.getIntOr("storm_charges", MAX_STORM_CHARGES);
        this.stormRegen = input.getIntOr("storm_regen", 0);
        this.anchorCooldownTicks = input.getIntOr("anchor_cd", 0);
        this.flameHeatStacks = input.getIntOr("flame_heat_stacks", 0);
        this.flameHeatDecayTicks = input.getIntOr("flame_heat_decay", 0);
        this.flameDashCd = input.getIntOr("flame_dash_cd", 0);
        this.flameNovaCd = input.getIntOr("flame_nova_cd", 0);
    }

    @Override
    public void writeData(ValueOutput output) {
        output.putInt("yarilo_heat", this.yariloHeat);
        output.putInt("tidal_charges", this.tidalCharges);
        output.putInt("storm_combo", this.stormCombo);
        output.putInt("storm_static", this.stormStatic);
        output.putInt("storm_charges", this.stormCharges);
        output.putInt("storm_regen", this.stormRegen);
        output.putInt("anchor_cd", this.anchorCooldownTicks);
        output.putInt("flame_heat_stacks", this.flameHeatStacks);
        output.putInt("flame_heat_decay", this.flameHeatDecayTicks);
        output.putInt("flame_dash_cd", this.flameDashCd);
        output.putInt("flame_nova_cd", this.flameNovaCd);
    }

    @Override
    public void writeSyncPacket(RegistryFriendlyByteBuf buf, ServerPlayer recipient) {
        buf.writeVarInt(this.yariloHeat);
        buf.writeVarInt(this.tidalCharges);
        buf.writeVarInt(this.stormCombo);
        buf.writeVarInt(this.stormStatic);
        buf.writeVarInt(this.stormCharges);
        buf.writeVarInt(this.anchorCooldownTicks);
        buf.writeVarInt(this.flameHeatStacks);
        buf.writeVarInt(this.flameDashCd);
        buf.writeVarInt(this.flameNovaCd);
    }

    @Override
    public void applySyncPacket(RegistryFriendlyByteBuf buf) {
        this.yariloHeat = buf.readVarInt();
        this.tidalCharges = buf.readVarInt();
        this.stormCombo = buf.readVarInt();
        this.stormStatic = buf.readVarInt();
        this.stormCharges = buf.readVarInt();
        this.anchorCooldownTicks = buf.readVarInt();
        this.flameHeatStacks = buf.readVarInt();
        this.flameDashCd = buf.readVarInt();
        this.flameNovaCd = buf.readVarInt();
    }
}
