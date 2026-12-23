package com.noctolisium.noctostarsiege.elaya.component;

import com.noctolisium.noctostarsiege.core.ModComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * Хранит и синхронизирует состояние глобальных событий мира ElayaPlus.
 */
public class ElayaWorldComponent implements AutoSyncedComponent {
    private final Level level;
    private boolean borderLocked = false;
    private boolean openingStarted = false;
    private int completedRituals = 0;

    public ElayaWorldComponent(Level level) {
        this.level = level;
    }

    public boolean isBorderLocked() { return borderLocked; }
    public boolean isOpeningStarted() { return openingStarted; }
    public int getCompletedRituals() { return completedRituals; }

    public void setBorderLocked(boolean locked) {
        this.borderLocked = locked;
        ModComponents.ELAYA_WORLD_STATE.sync(this.level);
    }

    public void setOpeningStarted(boolean started) {
        this.openingStarted = started;
        ModComponents.ELAYA_WORLD_STATE.sync(this.level);
    }

    public void incrementRituals() {
        this.completedRituals++;
        ModComponents.ELAYA_WORLD_STATE.sync(this.level);
    }

    @Override
    public void readData(ValueInput input) {
        this.borderLocked = input.getBooleanOr("border_locked", false);
        this.openingStarted = input.getBooleanOr("opening_started", false);
        this.completedRituals = input.getIntOr("completed_rituals", 0);
    }

    @Override
    public void writeData(ValueOutput output) {
        output.putBoolean("border_locked", this.borderLocked);
        output.putBoolean("opening_started", this.openingStarted);
        output.putInt("completed_rituals", this.completedRituals);
    }

    @Override
    public void writeSyncPacket(RegistryFriendlyByteBuf buf, ServerPlayer recipient) {
        buf.writeBoolean(this.borderLocked);
        buf.writeBoolean(this.openingStarted);
        buf.writeVarInt(this.completedRituals);
    }

    @Override
    public void applySyncPacket(RegistryFriendlyByteBuf buf) {
        this.borderLocked = buf.readBoolean();
        this.openingStarted = buf.readBoolean();
        this.completedRituals = buf.readVarInt();
    }
}
