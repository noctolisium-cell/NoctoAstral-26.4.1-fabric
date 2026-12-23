package com.noctolisium.noctostarsiege.crusher;

import com.noctolisium.noctostarsiege.blocks.ModBlocks;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Контейнерное меню ручного дробителя (Hand Crusher):
 * - Слот 0: входное сырьё (серный блок / угольный блок / уголь)
 * - Слот 1: готовая пыль
 * - Кнопка 0: 1 оборот рукоятки (4 оборота = 1 цикл дробления)
 * - Кнопка 1: быстрый полный цикл (Shift + клик)
 */
public class HandCrusherMenu extends AbstractContainerMenu {
    public static final int MAX_PROGRESS = 4;
    public static final int BUTTON_CRANK_STEP = 0;
    public static final int BUTTON_CRANK_FULL = 1;

    public static final MenuType<HandCrusherMenu> TYPE = Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "hand_crusher"),
            new MenuType<>(HandCrusherMenu::new, FeatureFlags.VANILLA_SET)
    );

    private final ContainerLevelAccess access;
    private final Container inputContainer = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            HandCrusherMenu.this.slotsChanged(this);
        }
    };
    private final Container outputContainer = new SimpleContainer(1);
    private final ContainerData data = new SimpleContainerData(2);

    public HandCrusherMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL);
    }

    public HandCrusherMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(TYPE, containerId);
        this.access = access;
        this.data.set(0, 0);
        this.data.set(1, MAX_PROGRESS);
        this.addDataSlots(this.data);

        // Слот 0: Вход (сырьё)
        this.addSlot(new Slot(this.inputContainer, 0, 44, 35, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return HandCrusherRecipes.isValidInput(stack);
            }
        });

        // Слот 1: Выход (пыль)
        this.addSlot(new Slot(this.outputContainer, 0, 116, 35, Slot.Section.RESULT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        // Стандартный инвентарь игрока (3x9 + хотбар)
        this.addStandardInventorySlots(playerInventory, 8, 84);
    }

    public static void register() {
        // Триггерит статическую регистрацию TYPE
    }

    public int getProgress() {
        return this.data.get(0);
    }

    public int getMaxProgress() {
        int max = this.data.get(1);
        return max <= 0 ? MAX_PROGRESS : max;
    }

    public boolean canCrushNow() {
        ItemStack in = this.inputContainer.getItem(0);
        ItemStack result = HandCrusherRecipes.getResult(in);
        if (result.isEmpty()) return false;
        ItemStack out = this.outputContainer.getItem(0);
        if (out.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.inputContainer && !canCrushNow()) {
            this.data.set(0, 0);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId != BUTTON_CRANK_STEP && buttonId != BUTTON_CRANK_FULL) {
            return false;
        }
        if (!canCrushNow()) {
            this.data.set(0, 0);
            return false;
        }

        int step = (buttonId == BUTTON_CRANK_FULL) ? MAX_PROGRESS : 1;
        int nextProgress = this.data.get(0) + step;

        if (nextProgress >= MAX_PROGRESS) {
            performCrush(player);
            this.data.set(0, 0);
        } else {
            this.data.set(0, nextProgress);
            float pitch = 0.85f + 0.12f * nextProgress;
            this.access.execute((level, pos) ->
                    level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.75f, pitch));
        }
        return true;
    }

    private void performCrush(Player player) {
        ItemStack in = this.inputContainer.getItem(0);
        ItemStack result = HandCrusherRecipes.getResult(in);
        if (result.isEmpty()) return;

        ItemStack out = this.outputContainer.getItem(0);
        if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, result)
                || out.getCount() + result.getCount() > out.getMaxStackSize())) {
            return;
        }

        in.shrink(1);
        if (in.isEmpty()) {
            this.inputContainer.setItem(0, ItemStack.EMPTY);
        }
        if (out.isEmpty()) {
            this.outputContainer.setItem(0, result.copy());
        } else {
            out.grow(result.getCount());
            this.outputContainer.setItem(0, out);
        }

        this.inputContainer.setChanged();
        this.outputContainer.setChanged();
        this.access.execute((level, pos) ->
                level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0f, 1.25f));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack resultCopy = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            resultCopy = stack.copy();

            if (slotIndex == 1) {
                // Из выхода -> в инвентарь игрока
                if (!this.moveItemStackTo(stack, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, resultCopy);
            } else if (slotIndex == 0) {
                // Из входа -> в инвентарь игрока
                if (!this.moveItemStackTo(stack, 2, 38, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Из инвентаря игрока -> во вход, если рецепт существует
                if (HandCrusherRecipes.isValidInput(stack)) {
                    if (!this.moveItemStackTo(stack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotIndex < 29) {
                    if (!this.moveItemStackTo(stack, 29, 38, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, 2, 29, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == resultCopy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return resultCopy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> {
            this.clearContainer(player, this.inputContainer);
            this.clearContainer(player, this.outputContainer);
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.HAND_CRUSHER);
    }
}
