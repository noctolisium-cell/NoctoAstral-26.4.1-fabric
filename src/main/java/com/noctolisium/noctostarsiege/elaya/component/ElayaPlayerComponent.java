package com.noctolisium.noctostarsiege.elaya.component;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.sound.ElayaSounds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

/**
 * Синхронизируемый CCA-компонент состояния артефактов ElayaPlus для игрока.
 * Использует нативный ServerTickingComponent (как MobStateComponent), без ручного цикла по игрокам.
 */
public class ElayaPlayerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final int MAX_FLAME_HEAT = 5;
    public static final int FLAME_HEAT_DECAY_TICKS = 120; // 6 секунд

    private final Player player;
    private int yariloHeat = 0;
    private int tidalCharges = 3;
    private int stormCombo = 0;
    private int anchorCooldownTicks = 0;

    // Искра Арилы: Пламя (CCA 8.2.0)
    private int flameHeatStacks = 0;
    private int flameHeatDecayTicks = 0;
    private int flameDashCd = 0;
    private int flameNovaCd = 0;
    private int flameTickCounter = 0;
    private ResourceKey<Level> lastDimension = null;

    public ElayaPlayerComponent(Player player) {
        this.player = player;
    }

    public int getYariloHeat() { return yariloHeat; }
    public int getTidalCharges() { return tidalCharges; }
    public int getStormCombo() { return stormCombo; }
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

        // Сброс временных стаков Жара при смене измерения
        ResourceKey<Level> currentDim = this.player.level().dimension();
        if (this.lastDimension != null && !this.lastDimension.equals(currentDim)) {
            this.lastDimension = currentDim;
            resetFlameTransientState();
        } else if (this.lastDimension == null) {
            this.lastDimension = currentDim;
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
                // Орбита багрово-янтарных углей при максимальных стаках (5/5)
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

    @Override
    public void readData(ValueInput input) {
        this.yariloHeat = input.getIntOr("yarilo_heat", 0);
        this.tidalCharges = input.getIntOr("tidal_charges", 3);
        this.stormCombo = input.getIntOr("storm_combo", 0);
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
        this.anchorCooldownTicks = buf.readVarInt();
        this.flameHeatStacks = buf.readVarInt();
        this.flameDashCd = buf.readVarInt();
        this.flameNovaCd = buf.readVarInt();
    }
}
