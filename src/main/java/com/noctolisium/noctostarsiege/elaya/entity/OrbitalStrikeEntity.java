package com.noctolisium.noctostarsiege.elaya.entity;

import com.noctolisium.noctostarsiege.elaya.sound.ElayaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.UUID;
import java.util.function.DoubleConsumer;

/**
 * Нативная Java-реализация «Божественной Кары / Орбитальной Коррекции» (elayaplus:judgment/start),
 * объединённая с визуалом и физикой Orbital Railgun (флешка, грави-притяжение, вакуумный вдох, луч до бедрока):
 * - 0..99t   (0.0–5.0с)   Фаза 1: Тревога, чат/тайтлы «72:00:00 — ОРБИТАЛЬНАЯ КОРРЕКЦИЯ», раскрытие апертуры и техно-разметки.
 * - 100..223t (5.0–11.2с) Фаза 2: Заряд, 8 молний по периметру, левитация + гравитационное притяжение к эпицентру.
 * - 224..235t (11.2–11.8с) Фаза 2.5: «Вакуумный вдох» — резкое сжатие луча и усиленная тяга перед выстрелом.
 * - 236..369t (11.8–18.5с) Фаза 3: Флешка-вспышка на весь экран, многослойный орбитальный луч и бурение кратера до бедрока.
 * - 370..460t (18.5–23.0с) Фаза 4: Плавное схлопывание луча/апертуры, голограмма шрама (elaya_judgment_scar) и тег elaya_watched.
 */
public class OrbitalStrikeEntity extends Entity {
    public static final float DEFAULT_RADIUS = 50.0f;
    public static final int PHASE2_CHARGE_TICK = 100;  // 5.0s
    public static final int PHASE2_PINCH_TICK = 224;   // 11.2s («вакуумный вдох»)
    public static final int PHASE3_STRIKE_TICK = 236;  // 11.8s (залп + флешка)
    public static final int PHASE4_SCAR_TICK = 370;    // 18.5s (схлопывание + голограмма)
    public static final int TOTAL_DURATION_TICKS = 460; // 23.0s (финал)

    public static final String SCAR_TAG = "elaya_judgment_scar";
    public static final String WATCHED_TAG = "elaya_watched";

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(OrbitalStrikeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CHARGE_TICKS = SynchedEntityData.defineId(OrbitalStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FIRE_DURATION = SynchedEntityData.defineId(OrbitalStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(OrbitalStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DESTRUCTIVE = SynchedEntityData.defineId(OrbitalStrikeEntity.class, EntityDataSerializers.BOOLEAN);

    /** Клиентский коллбэк для запуска вспышки-флешки без прямой зависимости серверного кода от клиентских классов. */
    public static volatile DoubleConsumer CLIENT_FLASH_TRIGGER = null;

    private boolean clientFlashFired = false;
    private int craterTopY = 0;
    private int craterCurrentY = 0;
    private boolean craterActive = false;
    private UUID scarEntityId = null;

    public OrbitalStrikeEntity(EntityType<? extends OrbitalStrikeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static OrbitalStrikeEntity spawn(ServerLevel level, double x, double y, double z, float radius, boolean destructive) {
        OrbitalStrikeEntity entity = new OrbitalStrikeEntity(ElayaEntities.ORBITAL_STRIKE, level);
        entity.setPos(x, y, z);
        entity.setRadius(Math.max(4.0f, Math.min(50.0f, radius)));
        entity.setChargeTicks(PHASE3_STRIKE_TICK);
        entity.setFireDuration(TOTAL_DURATION_TICKS - PHASE3_STRIKE_TICK);
        entity.setDestructive(destructive);
        level.addFreshEntity(entity);
        return entity;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, DEFAULT_RADIUS);
        builder.define(CHARGE_TICKS, PHASE3_STRIKE_TICK);
        builder.define(FIRE_DURATION, TOTAL_DURATION_TICKS - PHASE3_STRIKE_TICK);
        builder.define(AGE_TICKS, 0);
        builder.define(DESTRUCTIVE, true);
    }

    public float getRadius() {
        Float v = this.entityData.get(RADIUS);
        return v == null ? DEFAULT_RADIUS : v;
    }

    public void setRadius(float radius) {
        this.entityData.set(RADIUS, radius);
    }

    public int getChargeTicks() {
        Integer v = this.entityData.get(CHARGE_TICKS);
        return v == null ? PHASE3_STRIKE_TICK : v;
    }

    public void setChargeTicks(int ticks) {
        this.entityData.set(CHARGE_TICKS, ticks);
    }

    public int getFireDuration() {
        Integer v = this.entityData.get(FIRE_DURATION);
        return v == null ? (TOTAL_DURATION_TICKS - PHASE3_STRIKE_TICK) : v;
    }

    public void setFireDuration(int ticks) {
        this.entityData.set(FIRE_DURATION, ticks);
    }

    public int getAgeTicks() {
        Integer v = this.entityData.get(AGE_TICKS);
        return v == null ? 0 : v;
    }

    public boolean isDestructive() {
        Boolean v = this.entityData.get(DESTRUCTIVE);
        return v == null || v;
    }

    public void setDestructive(boolean destructive) {
        this.entityData.set(DESTRUCTIVE, destructive);
    }

    @Override
    public void tick() {
        super.tick();
        int age = this.getAgeTicks();

        if (this.level().isClientSide()) {
            if (!this.clientFlashFired && age >= PHASE3_STRIKE_TICK) {
                this.clientFlashFired = true;
                DoubleConsumer trigger = CLIENT_FLASH_TRIGGER;
                if (trigger != null) {
                    trigger.accept(this.getRadius());
                }
            }
            if (age >= PHASE3_STRIKE_TICK && age < PHASE4_SCAR_TICK + 18) {
                spawnClientImpactParticles();
            }
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();
        int nextAge = age + 1;
        this.entityData.set(AGE_TICKS, nextAge);

        // ===== ТОЧНЫЙ ТАЙМЛАЙН ELAYAPLUS 1.2.3 (460 ТИКОВ / 23 СЕКУНДЫ) =====
        if (nextAge == 1) {
            onPhase1Warning(serverLevel);
        } else if (nextAge == PHASE2_CHARGE_TICK) {
            onPhase2Charge(serverLevel);
        } else if (nextAge == PHASE3_STRIKE_TICK) {
            onPhase3Strike(serverLevel);
        } else if (nextAge == PHASE4_SCAR_TICK) {
            onPhase4Scar(serverLevel);
        }

        // Постоянные фазовые эффекты (частицы ElayaPlus + гравитация Orbital Railgun + бурение)
        if (nextAge < PHASE2_CHARGE_TICK) {
            if (nextAge % 5 == 0) {
                spawnPhase1Particles(serverLevel);
            }
        } else if (nextAge < PHASE3_STRIKE_TICK) {
            boolean pinch = nextAge >= PHASE2_PINCH_TICK;
            pullNearbyEntities(serverLevel, pinch);
            if (nextAge % 4 == 0) {
                spawnPhase2Particles(serverLevel, pinch);
            }
        } else if (nextAge < PHASE4_SCAR_TICK) {
            if (nextAge % 3 == 0) {
                spawnPhase3Particles(serverLevel);
            }
            // Постоянный смертельный урон внутри столба луча
            if (nextAge % 10 == 0) {
                damageEntitiesInBeam(serverLevel, 30.0f);
            }
        }

        if (this.craterActive) {
            carveCraterSlice(serverLevel);
        }

        if (nextAge >= TOTAL_DURATION_TICKS) {
            // В режиме preview убираем голограмму шрама автоматически, в боевом — остаётся как задумано в 1.2.3 до /noctocomand judgment cleanup
            if (!this.isDestructive()) {
                removeScarDisplay(serverLevel);
            }
            this.discard();
        }
    }

    // ==================== ФАЗА 1 (0t): ТРЕВОГА И РАСКРЫТИЕ АПЕРТУРЫ ====================

    private void onPhase1Warning(ServerLevel level) {
        playGlobalSound(level, ElayaSounds.JUDGMENT_ORBITAL_FULL, 0.65f, 1.0f);
        playGlobalSound(level, ElayaSounds.JUDGMENT_APERTURE_OPEN, 1.0f, 1.0f);

        Component msg1 = Component.literal("[ 72:00:00 — СРОК ИСТЁК ]").withStyle(s -> s.withColor(0xE05252).withBold(true));
        Component msg2 = Component.literal("УСЛОВИЕ НАРУШЕНО. ЗАФИКСИРОВАНО ДОБАВЛЕНИЕ.").withStyle(s -> s.withColor(0x39E67A));
        Component msg3 = Component.literal("ОРБИТАЛЬНАЯ КОРРЕКЦИЯ: ЗАПУЩЕНА.").withStyle(s -> s.withColor(0x1E7A44));

        Component title = Component.literal("72:00:00").withStyle(s -> s.withColor(0xE05252).withBold(true));
        Component subtitle = Component.literal("ОРБИТАЛЬНАЯ КОРРЕКЦИЯ").withStyle(s -> s.withColor(0x39E67A));

        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(msg1);
            player.sendSystemMessage(msg2);
            player.sendSystemMessage(msg3);

            if (player.level() == level && player.distanceToSqr(this) <= 160.0 * 160.0) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 55, 15));
                player.connection.send(new ClientboundSetTitleTextPacket(title));
                player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false, false));
            }
        }
    }

    // ==================== ФАЗА 2 (100t): ЗАРЯД, МОЛНИИ И ГРАВИТАЦИЯ ====================

    private void onPhase2Charge(ServerLevel level) {
        playGlobalSound(level, ElayaSounds.JUDGMENT_CHARGE_BUILDUP, 1.0f, 1.0f);

        // Эффекты левитации и плавного падения игрокам в выживании/приключении в радиусе 64 блоков
        double effectRangeSqr = 64.0 * 64.0;
        for (ServerPlayer player : level.players()) {
            if (!player.isCreative() && !player.isSpectator() && player.distanceToSqr(this) <= effectRangeSqr) {
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, false, false, true));
            }
        }

        // 8 молний по периметру (оригинал: ±46 при R=50 -> масштабируем как 0.92 * R)
        double ringDist = this.getRadius() * 0.92;
        double diagDist = ringDist * 0.7071;
        double[][] offsets = {
                { ringDist, 0 }, { -ringDist, 0 }, { 0, ringDist }, { 0, -ringDist },
                { diagDist, diagDist }, { -diagDist, diagDist }, { diagDist, -diagDist }, { -diagDist, -diagDist }
        };
        for (double[] off : offsets) {
            LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
            bolt.setPos(this.getX() + off[0], this.getY(), this.getZ() + off[1]);
            bolt.setVisualOnly(!this.isDestructive());
            level.addFreshEntity(bolt);
        }
    }

    private void pullNearbyEntities(ServerLevel level, boolean pinch) {
        float r = this.getRadius();
        double pullRadius = Math.max(24.0, r * 1.25);
        double strength = pinch ? 0.28 : 0.085;

        AABB box = new AABB(
                this.getX() - pullRadius, this.getY() - 12.0, this.getZ() - pullRadius,
                this.getX() + pullRadius, this.getY() + 42.0, this.getZ() + pullRadius
        );
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !e.isSpectator())) {
            if (entity instanceof Player p && p.isCreative()) continue;
            double dx = this.getX() - entity.getX();
            double dy = (this.getY() + 1.8) - entity.getY();
            double dz = this.getZ() - entity.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > 0.8 && dist <= pullRadius) {
                double scale = strength * (1.0 - (dist / (pullRadius * 1.35)));
                entity.push((dx / dist) * scale, Math.max(0.015, (dy / dist) * scale * 0.45), (dz / dist) * scale);
                entity.syncVelocity = true;
            }
        }
    }

    // ==================== ФАЗА 3 (236t): ЗАЛП, ФЛЕШКА И МЕГА-КРАТЕР ====================

    private void onPhase3Strike(ServerLevel level) {
        playGlobalSound(level, ElayaSounds.JUDGMENT_LASER_FIRE, 1.0f, 1.0f);
        playGlobalSound(level, ElayaSounds.JUDGMENT_EXPLOSION_GLOBAL, 1.0f, 1.0f);

        // Реалистичное длительное ослепление и оглушение/контузия (сильнее в радиусе 80 блоков, мягче до 150)
        double nearRangeSqr = 80.0 * 80.0;
        double farRangeSqr = 150.0 * 150.0;
        for (ServerPlayer player : level.players()) {
            double distSqr = player.distanceToSqr(this);
            if (distSqr <= nearRangeSqr) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 110, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 1, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, 2, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 140, 1, false, false, true));
            } else if (distSqr <= farRangeSqr) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 140, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1, false, false, true));
            }
        }

        damageEntitiesInBeam(level, 120.0f);

        float r = this.getRadius();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 2.0, this.getZ(), 10, r * 0.3, 2.5, r * 0.3, 0.0);
        level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFE8FDFF), this.getX(), this.getY() + 3.0, this.getZ(), 6, 2.0, 3.0, 2.0, 0.0);
        sendElayaParticle(level, "celestial_ring", this.getX(), this.getY() + 1.0, this.getZ(), 12, r * 0.35, 1.0, r * 0.35, 0.05);
        sendElayaParticle(level, "sift_pulse", this.getX(), this.getY() + 2.0, this.getZ(), 20, r * 0.4, 3.0, r * 0.4, 0.08);
        sendElayaParticle(level, "celestial_slash", this.getX(), this.getY() + 4.0, this.getZ(), 16, r * 0.35, 4.0, r * 0.35, 0.12);

        if (this.isDestructive()) {
            this.craterTopY = Math.min(level.getMaxY() - 2, this.getBlockY() + 36);
            this.craterCurrentY = this.craterTopY;
            this.craterActive = true;
        }
    }

    private void damageEntitiesInBeam(ServerLevel level, float damage) {
        float r = this.getRadius();
        double hitRadius = r + 2.5;
        AABB cylBox = new AABB(
                this.getX() - hitRadius, level.getMinY(), this.getZ() - hitRadius,
                this.getX() + hitRadius, level.getMaxY(), this.getZ() + hitRadius
        );
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, cylBox, Entity::isAlive)) {
            if (target instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            if (dx * dx + dz * dz <= hitRadius * hitRadius) {
                target.hurtServer(level, level.damageSources().magic(), damage);
                target.igniteForSeconds(5.0f);
            }
        }
    }

    /**
     * Послойное бурение кратера до самого бедрока (с защитой бедрока и неразрушимых блоков).
     * При R=50 бурит по 2 слоя/тик выше -57 и по 1 слою/тик у дна, как в оригинальном ElayaPlus 1.2.3, но без лагов команд.
     */
    private void carveCraterSlice(ServerLevel level) {
        int minY = level.getMinY() + 1;
        if (this.craterCurrentY < minY) {
            this.craterActive = false;
            return;
        }
        float r = this.getRadius();
        int rInt = (int) Math.ceil(r);
        double rSqr = r * r;
        int cx = this.getBlockX();
        int cz = this.getBlockZ();

        int layersThisTick;
        if (this.craterCurrentY <= -58) {
            layersThisTick = 1;
        } else if (r > 28.0f) {
            layersThisTick = 2;
        } else if (r > 16.0f) {
            layersThisTick = 5;
        } else {
            layersThisTick = 12;
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int step = 0; step < layersThisTick && this.craterCurrentY >= minY; step++, this.craterCurrentY--) {
            int y = this.craterCurrentY;
            for (int dx = -rInt; dx <= rInt; dx++) {
                int dx2 = dx * dx;
                for (int dz = -rInt; dz <= rInt; dz++) {
                    if (dx2 + dz * dz > rSqr) continue;
                    pos.set(cx + dx, y, cz + dz);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;
                    if (st.getDestroySpeed(level, pos) < 0.0f) continue; // строго сохраняем бедрок
                    level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                }
            }
            if (step == 0 && (y % 4 == 0)) {
                sendElayaParticle(level, "drill_spark", this.getX(), y + 1.0, this.getZ(), 10, r * 0.45, 0.5, r * 0.45, 0.08);
            }
        }
    }

    // ==================== ФАЗА 4 (370t): ШРАМ-ГОЛОГРАММА И ТЕГ ELAYA_WATCHED ====================

    private void onPhase4Scar(ServerLevel level) {
        Display.TextDisplay scar = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
        scar.setPos(this.getX(), this.getY() + 3.0, this.getZ());
        scar.addTag(SCAR_TAG);
        scar.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        scar.setBackgroundColor(0x60000000);
        scar.setLineWidth(260);
        scar.setBrightnessOverride(Brightness.FULL_BRIGHT);

        MutableComponent text = Component.empty()
                .append(Component.literal("72:00:00 — ИСТЕКЛО\n").withStyle(s -> s.withColor(0xE05252).withBold(true)))
                .append(Component.literal("ИЗЪЯТИЕ ВЫПОЛНЕНО.\n").withStyle(s -> s.withColor(0x39E67A)))
                .append(Component.literal("СЛЕДУЮЩЕЕ ДОБАВЛЕНИЕ — БЕЗ СРОКА.").withStyle(s -> s.withColor(0xB9FFFA).withItalic(true)));
        scar.setText(text);
        level.addFreshEntity(scar);
        this.scarEntityId = scar.getUUID();

        // Тег elaya_watched игрокам в радиусе 80 блоков
        double watchedRangeSqr = 80.0 * 80.0;
        for (ServerPlayer player : level.players()) {
            if (!player.isCreative() && !player.isSpectator() && player.distanceToSqr(this) <= watchedRangeSqr) {
                player.addTag(WATCHED_TAG);
            }
        }
    }

    private void removeScarDisplay(ServerLevel level) {
        if (this.scarEntityId != null) {
            Entity scar = level.getEntity(this.scarEntityId);
            if (scar != null) {
                scar.discard();
            }
            this.scarEntityId = null;
        }
    }

    // ==================== ЧАСТИЦЫ И ЗВУКИ ====================

    private void spawnPhase1Particles(ServerLevel level) {
        float r = this.getRadius();
        sendElayaParticle(level, "sift_pulse", this.getX(), this.getY() + 76.0, this.getZ(), 4, r * 0.35, 1.5, r * 0.35, 0.02);
        sendElayaParticle(level, "astro_rune", this.getX(), this.getY() + 2.0, this.getZ(), 4, r * 0.45, 2.0, r * 0.45, 0.01);
        sendElayaParticle(level, "celestial_star", this.getX(), this.getY() + 32.0, this.getZ(), 5, r * 0.4, 16.0, r * 0.4, 0.02);
    }

    private void spawnPhase2Particles(ServerLevel level, boolean pinch) {
        float r = this.getRadius();
        int count = pinch ? 8 : 4;
        sendElayaParticle(level, "sculk_cleave", this.getX(), this.getY() + 3.0, this.getZ(), count, r * 0.35, 4.0, r * 0.35, 0.04);
        sendElayaParticle(level, "celestial_slash", this.getX(), this.getY() + 36.0, this.getZ(), count, r * 0.3, 24.0, r * 0.3, 0.06);
        sendElayaParticle(level, "hex_rain", this.getX(), this.getY() + 24.0, this.getZ(), count, r * 0.5, 16.0, r * 0.5, 0.02);
    }

    private void spawnPhase3Particles(ServerLevel level) {
        float r = this.getRadius();
        sendElayaParticle(level, "sift_pulse", this.getX(), this.getY() + 2.0, this.getZ(), 6, r * 0.45, 3.0, r * 0.45, 0.06);
        sendElayaParticle(level, "drill_spark", this.getX(), this.getY() + 1.5, this.getZ(), 8, r * 0.4, 2.0, r * 0.4, 0.1);
    }

    private void spawnClientImpactParticles() {
        float r = this.getRadius();
        for (int i = 0; i < 7; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double dist = this.random.nextDouble() * r * 0.85;
            double px = this.getX() + Math.cos(angle) * dist;
            double pz = this.getZ() + Math.sin(angle) * dist;
            double py = this.getY() + this.random.nextDouble() * 48.0;
            this.level().addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.4 + this.random.nextDouble() * 0.45, 0.0);
        }
    }

    private static void sendElayaParticle(ServerLevel level, String name, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        SimpleParticleType type = ElayaParticles.ALL.get(name);
        if (type != null) {
            level.sendParticles((ParticleOptions) type, x, y, z, count, dx, dy, dz, speed);
        }
    }

    private static void playGlobalSound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        if (sound == null || level.getServer() == null) return;
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.level() instanceof ServerLevel pLevel) {
                pLevel.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.MASTER, volume, pitch);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(RADIUS, input.getFloatOr("Radius", DEFAULT_RADIUS));
        this.entityData.set(CHARGE_TICKS, input.getIntOr("ChargeTicks", PHASE3_STRIKE_TICK));
        this.entityData.set(FIRE_DURATION, input.getIntOr("FireDuration", TOTAL_DURATION_TICKS - PHASE3_STRIKE_TICK));
        this.entityData.set(AGE_TICKS, input.getIntOr("AgeTicks", 0));
        this.entityData.set(DESTRUCTIVE, input.getBooleanOr("Destructive", true));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("Radius", this.getRadius());
        output.putInt("ChargeTicks", this.getChargeTicks());
        output.putInt("FireDuration", this.getFireDuration());
        output.putInt("AgeTicks", this.getAgeTicks());
        output.putBoolean("Destructive", this.isDestructive());
    }
}
