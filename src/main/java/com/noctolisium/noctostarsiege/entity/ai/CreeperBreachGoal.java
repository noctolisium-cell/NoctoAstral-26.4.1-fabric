package com.noctolisium.noctostarsiege.entity.ai;

import com.noctolisium.noctostarsiege.core.ModConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;

public final class CreeperBreachGoal extends Goal {
    private final Creeper a;
    private int b;

    public CreeperBreachGoal(Creeper a) {
        this.a = a;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = a.getTarget();
        if (t == null || !t.isAlive()) return false;
        double d = ModConfig.i.p4;
        if (a.distanceToSqr(t) > d * d) return false;
        return !a.hasLineOfSight(t) && a.getNavigation().isDone();
    }

    @Override
    public void start() {
        b = 0;
    }

    @Override
    public void tick() {
        if (++b >= 40) a.ignite();
    }

    @Override
    public void stop() {
        b = 0;
    }
}
