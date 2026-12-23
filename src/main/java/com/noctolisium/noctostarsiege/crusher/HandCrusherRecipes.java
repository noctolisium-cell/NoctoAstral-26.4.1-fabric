package com.noctolisium.noctostarsiege.crusher;

import com.noctolisium.noctostarsiege.item.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Рецепты ручного дробителя (Hand Crusher):
 * - 1 любой серный блок (SULFUR, POTENT_SULFUR, POLISHED_SULFUR, SULFUR_BRICKS, CHISELED_SULFUR и др.) -> 9 серной пыли
 * - 1 любой угольный блок (COAL_BLOCK, COAL_ORE, DEEPSLATE_COAL_ORE и модовые блоки угля/древесного угля) -> 9 угольной пыли
 * - 1 обычный или древесный уголь (COAL, CHARCOAL) -> 1 угольной пыли
 */
public final class HandCrusherRecipes {
    private HandCrusherRecipes() {}

    public static ItemStack getResult(ItemStack input) {
        if (input == null || input.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Item item = input.getItem();

        // 1. Любой серный блок -> 9 серной пыли
        if (item == Items.SULFUR
                || item == Items.POTENT_SULFUR
                || item == Items.POLISHED_SULFUR
                || item == Items.SULFUR_BRICKS
                || item == Items.CHISELED_SULFUR) {
            return new ItemStack(ModItems.SULFUR_DUST, 9);
        }

        // 2. Любой угольный блок -> 9 угольной пыли
        if (item == Items.COAL_BLOCK
                || item == Items.COAL_ORE
                || item == Items.DEEPSLATE_COAL_ORE) {
            return new ItemStack(ModItems.COAL_DUST, 9);
        }

        // 3. Обычный уголь и древесный уголь -> 1 угольной пыли
        if (item == Items.COAL || item == Items.CHARCOAL) {
            return new ItemStack(ModItems.COAL_DUST, 1);
        }

        // Поддержка модовых угольных/серных блоков по ID (например charcoal_block, sulfur_block и т.п.)
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (id != null) {
            String path = id.getPath().toLowerCase(Locale.ROOT);
            if (path.contains("coal_block") || path.contains("block_of_coal") || path.contains("charcoal_block")) {
                return new ItemStack(ModItems.COAL_DUST, 9);
            }
            if (path.contains("sulfur_block") || path.contains("block_of_sulfur")) {
                return new ItemStack(ModItems.SULFUR_DUST, 9);
            }
        }

        return ItemStack.EMPTY;
    }

    public static boolean isValidInput(ItemStack stack) {
        return !getResult(stack).isEmpty();
    }
}
