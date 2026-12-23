package com.noctolisium.noctostarsiege.winter.component;

import com.noctolisium.noctostarsiege.core.ModComponents;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * Синхронизируемый Cardinal Components компонент сезонного состояния мира.
 * Дублирует и автоматически доставляет клиентам флаги зимы и оттепели без ручных костылей.
 */
public class WinterLevelSeasonComponent implements AutoSyncedComponent {
    private static final String KEY_SNOW_EVERYWHERE = "snow_everywhere";
    private static final String KEY_THAW_ACTIVE = "thaw_active";
    private static final String KEY_AURORA_ENABLED = "aurora_enabled";
    private static final String KEY_STARFALL_ACTIVE = "starfall_active";

    private final Level level;
    private boolean snowEverywhere = true;
    private boolean thawActive = false;
    private boolean auroraEnabled = true;
    private boolean starfallActive = false;

    public WinterLevelSeasonComponent(Level level) {
        this.level = level;
    }

    public boolean isSnowEverywhere() {
        return snowEverywhere;
    }

    public boolean isThawActive() {
        return thawActive;
    }

    public boolean isAuroraEnabled() {
        return auroraEnabled;
    }

    public boolean isStarfallActive() {
        return starfallActive;
    }

    public void updateState(boolean snowEverywhere, boolean thawActive, boolean auroraEnabled, boolean starfallActive) {
        this.snowEverywhere = snowEverywhere;
        this.thawActive = thawActive;
        this.auroraEnabled = auroraEnabled;
        this.starfallActive = starfallActive;
        ModComponents.WINTER_LEVEL_SEASON.sync(this.level);
    }

    @Override
    public void readData(ValueInput input) {
        this.snowEverywhere = input.getBooleanOr(KEY_SNOW_EVERYWHERE, true);
        this.thawActive = input.getBooleanOr(KEY_THAW_ACTIVE, false);
        this.auroraEnabled = input.getBooleanOr(KEY_AURORA_ENABLED, true);
        this.starfallActive = input.getBooleanOr(KEY_STARFALL_ACTIVE, false);
    }

    @Override
    public void writeData(ValueOutput output) {
        output.putBoolean(KEY_SNOW_EVERYWHERE, this.snowEverywhere);
        output.putBoolean(KEY_THAW_ACTIVE, this.thawActive);
        output.putBoolean(KEY_AURORA_ENABLED, this.auroraEnabled);
        output.putBoolean(KEY_STARFALL_ACTIVE, this.starfallActive);
    }

    @Override
    public void writeSyncPacket(RegistryFriendlyByteBuf buf, ServerPlayer recipient) {
        buf.writeBoolean(this.snowEverywhere);
        buf.writeBoolean(this.thawActive);
        buf.writeBoolean(this.auroraEnabled);
        buf.writeBoolean(this.starfallActive);
    }

    @Override
    public void applySyncPacket(RegistryFriendlyByteBuf buf) {
        this.snowEverywhere = buf.readBoolean();
        this.thawActive = buf.readBoolean();
        this.auroraEnabled = buf.readBoolean();
        this.starfallActive = buf.readBoolean();
    }
}
