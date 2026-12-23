package com.noctolisium.noctostarsiege.entity.ai;

import com.noctolisium.noctostarsiege.core.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public final class ZombieDigGoal extends Goal {
    private final Zombie a;
    private BlockPos b;
    private int c;
    private int d;

    public ZombieDigGoal(Zombie a) {
        this.a = a;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = a.getTarget();
        if (t == null || !t.isAlive()) return false;
        if (!a.getNavigation().isDone() && a.distanceToSqr(t) > 4.0) return false;
        BlockPos p = f(t);
        if (p != null) {
            this.b = p;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        this.c = 0;
        BlockState s = a.level().getBlockState(b);
        float h = Math.max(0.5f, s.getDestroySpeed(a.level(), b));
        this.d = Math.round(ModConfig.i.p2 * h);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity t = a.getTarget();
        if (t == null || !t.isAlive() || b == null) return false;
        BlockState s = a.level().getBlockState(b);
        return !s.isAir() && s.getDestroySpeed(a.level(), b) >= 0.0f && a.distanceToSqr(Vec3.atCenterOf(b)) <= 9.0;
    }

    @Override
    public void tick() {
        if (b == null) return;
        a.getLookControl().setLookAt(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
        c++;
        if (c % 6 == 0) a.swingForAttack(InteractionHand.MAIN_HAND);
        int pr = (int) ((c / (float) Math.max(1, d)) * 10.0f);
        a.level().destroyBlockProgress(a.getId(), b, Math.min(pr, 9));
        if (c >= d) {
            a.level().destroyBlock(b, true, a);
            a.level().destroyBlockProgress(a.getId(), b, -1);
            b = null;
        }
    }

    @Override
    public void stop() {
        if (b != null) {
            a.level().destroyBlockProgress(a.getId(), b, -1);
            b = null;
        }
        c = 0;
    }

    private BlockPos f(LivingEntity t) {
        Level l = a.level();
        Direction dir = Direction.getApproximateNearest(t.getX() - a.getX(), 0.0, t.getZ() - a.getZ());
        BlockPos p1 = a.blockPosition().above().relative(dir);
        if (g(l, p1)) return p1;
        BlockPos p2 = a.blockPosition().relative(dir);
        return g(l, p2) ? p2 : null;
    }

    private boolean g(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        if (s.isAir() || s.getCollisionShape(l, p).isEmpty()) return false;
        float sp = s.getDestroySpeed(l, p);
        return sp >= 0.0f && sp < 50.0f;
    }
}
