package com.noctolisium.noctostarsiege.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SoulboundManager {
    private static final Map<UUID, List<ItemStack>> SAVED = new ConcurrentHashMap<>();

    public static void save(UUID playerId, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        SAVED.computeIfAbsent(playerId, k -> new ArrayList<>()).add(stack.copy());
    }

    public static void restore(ServerPlayer player) {
        List<ItemStack> items = SAVED.remove(player.getUUID());
        if (items == null || items.isEmpty()) {
            return;
        }
        for (ItemStack stack : items) {
            if (!player.getInventory().add(stack)) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    player.spawnAtLocation(serverLevel, stack);
                }
            }
        }
    }
}
