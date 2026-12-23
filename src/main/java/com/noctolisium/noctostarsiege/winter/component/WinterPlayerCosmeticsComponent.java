package com.noctolisium.noctostarsiege.winter.component;

import com.noctolisium.noctostarsiege.core.ModComponents;

import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * Синхронизируемый Cardinal Components компонент косметики игрока.
 * Автоматически сохраняется в данных игрока (ValueInput/ValueOutput) и синхронизируется с клиентами.
 */
public class WinterPlayerCosmeticsComponent implements AutoSyncedComponent {
    private static final String KEY_AURA = "aura_id";
    private static final String KEY_TRAIL = "trail_id";
    private static final String KEY_FROST_BREATH = "frost_breath";
    private static final String KEY_FROST_VIGNETTE = "frost_vignette";

    private final Player player;
    private String auraId = "none";
    private String trailId = "none";
    private boolean frostBreath = true;
    private boolean frostVignette = true;

    public WinterPlayerCosmeticsComponent(Player player) {
        this.player = player;
    }

    public String getAuraId() {
        return auraId;
    }

    public String getTrailId() {
        return trailId;
    }

    public boolean isFrostBreath() {
        return frostBreath;
    }

    public boolean isFrostVignette() {
        return frostVignette;
    }

    public WinterSeasonState.PlayerCosmetics toRecord() {
        return new WinterSeasonState.PlayerCosmetics(auraId, trailId, frostBreath, frostVignette);
    }

    public void applyRecord(WinterSeasonState.PlayerCosmetics cosmetics) {
        if (cosmetics == null) {
            return;
        }
        this.auraId = cosmetics.auraId();
        this.trailId = cosmetics.trailId();
        this.frostBreath = cosmetics.frostBreath();
        this.frostVignette = cosmetics.frostVignette();
        ModComponents.WINTER_PLAYER_COSMETICS.sync(this.player);
    }

    @Override
    public void readData(ValueInput input) {
        this.auraId = input.getStringOr(KEY_AURA, "none");
        this.trailId = input.getStringOr(KEY_TRAIL, "none");
        this.frostBreath = input.getBooleanOr(KEY_FROST_BREATH, true);
        this.frostVignette = input.getBooleanOr(KEY_FROST_VIGNETTE, true);
    }

    @Override
    public void writeData(ValueOutput output) {
        output.putString(KEY_AURA, this.auraId);
        output.putString(KEY_TRAIL, this.trailId);
        output.putBoolean(KEY_FROST_BREATH, this.frostBreath);
        output.putBoolean(KEY_FROST_VIGNETTE, this.frostVignette);
    }

    @Override
    public void writeSyncPacket(RegistryFriendlyByteBuf buf, ServerPlayer recipient) {
        buf.writeUtf(this.auraId, 64);
        buf.writeUtf(this.trailId, 64);
        buf.writeBoolean(this.frostBreath);
        buf.writeBoolean(this.frostVignette);
    }

    @Override
    public void applySyncPacket(RegistryFriendlyByteBuf buf) {
        this.auraId = buf.readUtf(64);
        this.trailId = buf.readUtf(64);
        this.frostBreath = buf.readBoolean();
        this.frostVignette = buf.readBoolean();
    }
}
