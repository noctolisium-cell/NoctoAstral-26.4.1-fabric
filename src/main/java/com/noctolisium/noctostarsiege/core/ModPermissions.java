package com.noctolisium.noctostarsiege.core;

import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionLevel;

import java.util.function.Predicate;

/**
 * Гранулярные права команд через встроенный в Fabric API 26.4.1 модуль fabric-permission-api-v1.
 * Использует официальный PermissionPredicates.require (требуется Fabric API 0.169+ / 26.4.1 для Brigadier).
 * При наличии LuckPerms проверяется узел разрешения, иначе ванильный уровень OP (GAMEMASTERS = уровень 2).
 */
public final class ModPermissions {
    public static final PermissionNode<Boolean> DONATE = node("command/donate");
    public static final PermissionNode<Boolean> PROMO = node("command/promo");
    public static final PermissionNode<Boolean> RELOAD = node("command/reload");
    public static final PermissionNode<Boolean> WARDROBE_ADMIN = node("command/wardrobe_admin");
    public static final PermissionNode<Boolean> ELAYAPLUS_ADMIN = node("command/elayaplus_admin");
    public static final PermissionNode<Boolean> WINTER_ADMIN = node("command/winter_admin");

    private ModPermissions() {}

    public static Predicate<CommandSourceStack> require(PermissionNode<Boolean> node) {
        return require(node, PermissionLevel.GAMEMASTERS);
    }

    public static Predicate<CommandSourceStack> require(PermissionNode<Boolean> node, PermissionLevel fallbackLevel) {
        return PermissionPredicates.require(node, fallbackLevel);
    }

    private static PermissionNode<Boolean> node(String path) {
        return PermissionNode.of(NoctoStarSiegeMod.I, path);
    }
}
