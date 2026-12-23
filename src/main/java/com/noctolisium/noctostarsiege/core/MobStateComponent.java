package com.noctolisium.noctostarsiege.core;


import com.noctolisium.noctostarsiege.entity.UpgradedMobsHandler;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

/**
 * Persistent per-mob state managed by Cardinal Components API (8.2.0).
 * Replaces in-memory IdentityHashMap tracking and entity-tag flags.
 */
@SuppressWarnings("deprecation")
public final class MobStateComponent implements ServerTickingComponent {
    private final Mob mob;

    private int clock = 0;
    private boolean siegeInit = false;
    private boolean upgraded = false;
    private boolean iceCreeper = false;
    private boolean desertSkeleton = false;
    private boolean summonedGuardian = false;

    public MobStateComponent(Mob mob) {
        this.mob = mob;
    }

    public int getClock() {
        return this.clock;
    }

    public void setClock(int clock) {
        this.clock = clock;
    }

    public boolean isSiegeInit() {
        return this.siegeInit;
    }

    public void setSiegeInit(boolean siegeInit) {
        this.siegeInit = siegeInit;
    }

    public boolean isUpgraded() {
        return this.upgraded;
    }

    public void setUpgraded(boolean upgraded) {
        this.upgraded = upgraded;
    }

    public boolean isIceCreeper() {
        return this.iceCreeper;
    }

    public void setIceCreeper(boolean iceCreeper) {
        this.iceCreeper = iceCreeper;
    }

    public boolean isDesertSkeleton() {
        return this.desertSkeleton;
    }

    public void setDesertSkeleton(boolean desertSkeleton) {
        this.desertSkeleton = desertSkeleton;
    }

    public boolean isSummonedGuardian() {
        return this.summonedGuardian;
    }

    public void setSummonedGuardian(boolean summonedGuardian) {
        this.summonedGuardian = summonedGuardian;
    }

    @Override
    public void serverTick() {
        UpgradedMobsHandler.tickMobComponent(this.mob, this);
    }

    @Override
    public void readData(ValueInput readView) {
        this.clock = readView.getIntOr("clock", 0);
        this.siegeInit = readView.getBooleanOr("siege_init", false);
        this.upgraded = readView.getBooleanOr("upgraded", false);
        this.iceCreeper = readView.getBooleanOr("ice_creeper", false);
        this.desertSkeleton = readView.getBooleanOr("desert_skeleton", false);
        this.summonedGuardian = readView.getBooleanOr("summoned_guardian", false);
    }

    @Override
    public void writeData(ValueOutput writeView) {
        if (this.clock != 0) writeView.putInt("clock", this.clock);
        if (this.siegeInit) writeView.putBoolean("siege_init", true);
        if (this.upgraded) writeView.putBoolean("upgraded", true);
        if (this.iceCreeper) writeView.putBoolean("ice_creeper", true);
        if (this.desertSkeleton) writeView.putBoolean("desert_skeleton", true);
        if (this.summonedGuardian) writeView.putBoolean("summoned_guardian", true);
    }
}
