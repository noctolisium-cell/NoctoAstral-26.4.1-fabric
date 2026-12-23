package com.noctolisium.noctostarsiege.entity;


import com.noctolisium.noctostarsiege.core.MobStateComponent;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.ModConfig;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.entity.ai.CreeperBreachGoal;
import com.noctolisium.noctostarsiege.entity.ai.ZombieDigGoal;
import com.noctolisium.noctostarsiege.mixin.MobGoalSelectorAccessor;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class SiegeMobHandler {
    private static final String K = NoctoStarSiegeMod.d(new byte[]{5, 49, 106, 5, 44, 107});

    public static void a(Entity e, ServerLevel l) {
        if (!(e instanceof Monster m)) return;
        ModConfig c = ModConfig.i;
        MobStateComponent state = ModComponents.MOB_STATE.get(m);
        boolean fresh = !state.isSiegeInit() && !m.entityTags().contains(K);
        if (!fresh && !state.isSiegeInit()) {
            state.setSiegeInit(true);
        }

        if (fresh && m instanceof AbstractSkeleton sk && c.p9 > 0) {
            int cx = sk.getBlockX() & ~15;
            int cz = sk.getBlockZ() & ~15;
            AABB box = new AABB(cx, -128.0, cz, cx + 16.0, 384.0, cz + 16.0);
            if (l.getEntitiesOfClass(AbstractSkeleton.class, box, s -> s != sk && s.isAlive()).size() >= c.p9) {
                sk.discard();
                return;
            }
        }

        if (fresh && c.p10 < 1.0 && !(m instanceof Creeper) && !(m instanceof AbstractSkeleton)
                && !m.isPersistenceRequired() && !m.isPassenger()) {
            if (l.getRandom().nextDouble() > c.p10) {
                m.discard();
                return;
            }
        }

        AttributeInstance f = m.getAttribute(Attributes.FOLLOW_RANGE);
        if (f != null && f.getBaseValue() < c.p0) {
            f.setBaseValue(c.p0);
        }
        if (m instanceof Zombie z && c.p1) {
            GoalSelector gs = ((MobGoalSelectorAccessor) z).x$gs();
            if (gs.getAvailableGoals().stream().noneMatch(w -> w.getGoal() instanceof ZombieDigGoal)) {
                gs.addGoal(3, new ZombieDigGoal(z));
            }
        }
        if (m instanceof Creeper cr && c.p3) {
            GoalSelector gs = ((MobGoalSelectorAccessor) cr).x$gs();
            if (gs.getAvailableGoals().stream().noneMatch(w -> w.getGoal() instanceof CreeperBreachGoal)) {
                gs.addGoal(2, new CreeperBreachGoal(cr));
            }
        }

        if (fresh) {
            state.setSiegeInit(true);
            if (m instanceof Creeper cr && !cr.isPowered() && c.p15 > 0.0 && l.getRandom().nextDouble() < c.p15) {
                d(l, cr);
            }
            applyHardModeMobEffect(m, l);
            if (l.dimension() == Level.OVERWORLD && b(m)) {
                c(l, m);
            }
        }
    }

    /**
     * Grants all hostile mobs (except bosses and vanilla spiders which already do this)
     * a spider-style chance to spawn with a random infinite status effect on Hard difficulty.
     */
    private static void applyHardModeMobEffect(Monster m, ServerLevel l) {
        if (l.getDifficulty() != Difficulty.HARD || ModConfig.i.p12 <= 0.0) return;
        if (m instanceof Spider) return;
        if (m.getType() == EntityTypes.WITHER
                || m.getType() == EntityTypes.WARDEN
                || m.getType() == EntityTypes.ELDER_GUARDIAN) {
            return;
        }
        float mult = Math.max(0.5f, l.getCurrentDifficultyAt(m.blockPosition()).getSpecialMultiplier());
        if (l.getRandom().nextDouble() >= ModConfig.i.p12 * mult) return;

        int roll = l.getRandom().nextInt(100);
        Holder<MobEffect> effect;
        if (roll < 25) {
            effect = MobEffects.SPEED;
        } else if (roll < 45) {
            effect = MobEffects.STRENGTH;
        } else if (roll < 60) {
            effect = MobEffects.REGENERATION;
        } else if (roll < 75) {
            effect = MobEffects.RESISTANCE;
        } else if (roll < 85) {
            effect = MobEffects.ABSORPTION;
        } else if (roll < 95) {
            // Avoid unfair invisible creepers; give them Resistance instead
            effect = (m instanceof Creeper) ? MobEffects.RESISTANCE : MobEffects.INVISIBILITY;
        } else {
            effect = MobEffects.FIRE_RESISTANCE;
        }
        m.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, false, true));
    }

    private static boolean b(Monster m) {
        return !(m instanceof Creeper) && !m.isVehicle() && !m.isPassenger();
    }

    private static void c(ServerLevel l, Monster h) {
        ModConfig c = ModConfig.i;
        double r = l.getRandom().nextDouble();
        boolean q = r < c.p6;
        boolean n = !q && r < (c.p6 + c.p5);
        if (!q && !n) return;
        Creeper x = EntityTypes.CREEPER.create(l, EntitySpawnReason.MOB_SUMMONED);
        if (x == null) return;
        x.snapTo(h.getX(), h.getY(), h.getZ(), h.getYRot(), h.getXRot());
        ModComponents.MOB_STATE.get(x).setSiegeInit(true);
        if (q) d(l, x);
        if (l.addFreshEntity(x)) {
            if (x.startRiding(h, true, true)) {
                AttributeInstance hp = h.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) {
                    hp.setBaseValue(Math.max(2.0, hp.getBaseValue() * 0.5));
                    h.setHealth(h.getMaxHealth());
                }
            }
        }
    }

    private static void d(ServerLevel l, Creeper x) {
        LightningBolt b = EntityTypes.LIGHTNING_BOLT.create(l, EntitySpawnReason.TRIGGERED);
        if (b != null) {
            x.thunderHit(l, b);
            x.clearFire();
            x.setHealth(x.getMaxHealth());
        }
    }
}
