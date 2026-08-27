package dev.guiduc.mouseactions;

import dev.guiduc.mouseactions.mixin.AbstractContainerScreenInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * All of the actual behavior. Every mutation goes through {@link #click}, which calls
 * the screen's own {@code slotClicked} - i.e. exactly what the game does for a real
 * click - so nothing here can desync from the server. Everything runs on the client
 * render thread, so the small amount of static state below is safe.
 */
public final class InventoryHandler {

    private InventoryHandler() {}

    private static final int LEFT = 0;
    private static final int RIGHT = 1;

    /**
     * The creative inventory uses synthetic slots and its own scroll behavior, where
     * simulating clicks can duplicate or delete items. Leave it entirely to vanilla.
     */
    private static boolean unsupported(AbstractContainerScreen<?> screen) {
        return screen instanceof CreativeModeInventoryScreen;
    }

    // Per-gesture state, reset on every press/release.
    private static int lastRmbSlot = -1;               // last slot an RMB item was dropped into
    private static final Set<Integer> handledSlots = new HashSet<>(); // slots already acted on this drag

    // ------------------------------------------------------------------ press

    public static void onMouseClicked(AbstractContainerScreen<?> screen, int button) {
        handledSlots.clear();
        lastRmbSlot = -1;

        MouseActionsConfig cfg = MouseActionsConfig.get();
        if (!cfg.enabled || unsupported(screen)) return;

        try {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) return;
            Slot hovered = screen.getSlotUnderMouse();
            if (hovered == null) return;
            ItemStack carried = screen.getMenu().getCarried();

            // Vanilla's own press already acts on the hovered slot, so pre-mark it to keep
            // the drag from acting on the same slot a second time.
            if (button == RIGHT && cfg.rmbTweak && !carried.isEmpty()) {
                lastRmbSlot = hovered.index;
            } else if (button == LEFT && carried.isEmpty()
                    && Screen.hasShiftDown() && cfg.lmbTweakWithoutItem) {
                handledSlots.add(hovered.index);
            }
        } catch (Throwable t) {
            MouseActionsClient.LOGGER.error("[Mouse Actions] error in onMouseClicked", t);
        }
    }

    public static void onMouseReleased() {
        handledSlots.clear();
        lastRmbSlot = -1;
    }

    // ------------------------------------------------------------------- drag

    /** @return true if we took over this drag (vanilla handling should be cancelled). */
    public static boolean onMouseDragged(AbstractContainerScreen<?> screen, int button) {
        MouseActionsConfig cfg = MouseActionsConfig.get();
        if (!cfg.enabled || unsupported(screen)) return false;

        try {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.gameMode == null) return false;
            Slot hovered = screen.getSlotUnderMouse();
            if (hovered == null) return false;

            ItemStack carried = screen.getMenu().getCarried();
            boolean shift = Screen.hasShiftDown();

            if (button == RIGHT) {
                if (!cfg.rmbTweak || carried.isEmpty()) return false;
                // Drop one item per newly-entered slot; re-entering a slot drops another.
                if (hovered.index != lastRmbSlot && canPlaceOne(hovered, carried)) {
                    click(screen, hovered, RIGHT, ClickType.PICKUP);
                    lastRmbSlot = hovered.index;
                }
                return true; // we own right-drag while holding an item
            }

            if (button == LEFT) {
                if (!carried.isEmpty()) {
                    if (!cfg.lmbTweakWithItem) return false;
                    if (shift) {
                        // Shift + item: quick-move every matching stack we pass over.
                        if (hovered.hasItem()
                                && ItemStack.isSameItemSameComponents(hovered.getItem(), carried)
                                && hovered.mayPickup(player)
                                && handledSlots.add(hovered.index)) {
                            click(screen, hovered, LEFT, ClickType.QUICK_MOVE);
                        }
                    } else {
                        // Item, no modifier: gather all matching items onto the cursor.
                        if (carried.getCount() < carried.getMaxStackSize()
                                && handledSlots.add(hovered.index)) {
                            click(screen, hovered, LEFT, ClickType.PICKUP_ALL);
                        }
                    }
                    return true;
                } else if (shift && cfg.lmbTweakWithoutItem) {
                    // Empty cursor + Shift: quick-move every stack we touch.
                    if (hovered.hasItem()
                            && hovered.mayPickup(player)
                            && handledSlots.add(hovered.index)) {
                        click(screen, hovered, LEFT, ClickType.QUICK_MOVE);
                    }
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            MouseActionsClient.LOGGER.error("[Mouse Actions] error in onMouseDragged", t);
            return false;
        }
    }

    // ----------------------------------------------------------------- scroll

    /** @return true if we handled the scroll (vanilla scrolling should be cancelled). */
    public static boolean onMouseScrolled(AbstractContainerScreen<?> screen, double verticalAmount) {
        MouseActionsConfig cfg = MouseActionsConfig.get();
        if (!cfg.enabled || !cfg.wheelTweak || verticalAmount == 0 || unsupported(screen)) return false;

        try {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.gameMode == null) return false;
            AbstractContainerMenu menu = screen.getMenu();
            Slot hovered = screen.getSlotUnderMouse();
            if (hovered == null) return false;
            if (!menu.getCarried().isEmpty()) return false; // don't fight an item on the cursor

            boolean up = verticalAmount > 0;
            // direction 0: down = push OUT of hovered, up = pull IN to hovered. direction 1: inverted.
            boolean pushOut = (cfg.wheelScrollDirection == 1) == up;

            boolean hoveredIsPlayer = isPlayerSlot(hovered, player);

            if (pushOut) {
                if (!hovered.hasItem() || !hovered.mayPickup(player)) return true;
                if (cfg.wheelStackMode) {
                    click(screen, hovered, LEFT, ClickType.QUICK_MOVE);
                } else {
                    Slot target = findTarget(menu, hovered.getItem(), !hoveredIsPlayer, player, cfg.wheelSearchOrder);
                    if (target != null) moveOne(screen, hovered, target, player);
                }
            } else {
                if (!hovered.hasItem()) return true; // need a stack to know what to pull
                if (hovered.getItem().getCount() >= hovered.getMaxStackSize(hovered.getItem())) return true;
                Slot source = findSource(menu, hovered.getItem(), !hoveredIsPlayer, player, cfg.wheelSearchOrder);
                if (source != null) {
                    if (cfg.wheelStackMode) {
                        click(screen, source, LEFT, ClickType.QUICK_MOVE);
                    } else {
                        moveOne(screen, source, hovered, player);
                    }
                }
            }
            return true;
        } catch (Throwable t) {
            MouseActionsClient.LOGGER.error("[Mouse Actions] error in onMouseScrolled", t);
            return false;
        }
    }

    // ---------------------------------------------------------------- helpers

    private static boolean canPlaceOne(Slot slot, ItemStack carried) {
        if (!slot.mayPlace(carried)) return false;
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(inSlot, carried)
                && inSlot.getCount() < slot.getMaxStackSize(inSlot);
    }

    private static boolean isPlayerSlot(Slot slot, LocalPlayer player) {
        Container c = slot.container;
        return c == player.getInventory();
    }

    /**
     * Move exactly one item from {@code from} to {@code to}, leaving the cursor empty.
     * Uses pick-up-whole / drop-one / put-back, all through real slot clicks. Guarded so
     * it can never strand items on the cursor.
     */
    private static void moveOne(AbstractContainerScreen<?> screen, Slot from, Slot to, LocalPlayer player) {
        if (!from.hasItem() || !from.mayPickup(player)) return;
        ItemStack fromStack = from.getItem();
        if (!from.mayPlace(fromStack)) return; // must be able to return the remainder to 'from'

        ItemStack toStack = to.getItem();
        boolean toOk = to.mayPlace(fromStack)
                && (toStack.isEmpty()
                    || (ItemStack.isSameItemSameComponents(toStack, fromStack)
                        && toStack.getCount() < to.getMaxStackSize(toStack)));
        if (!toOk) return;

        click(screen, from, LEFT, ClickType.PICKUP);  // pick up the whole 'from' stack
        click(screen, to, RIGHT, ClickType.PICKUP);    // drop one into 'to'
        click(screen, from, LEFT, ClickType.PICKUP);   // return the remainder to 'from'
    }

    /** Find a slot on the wanted side that can accept {@code type} (prefer stacking, then empty). */
    private static Slot findTarget(AbstractContainerMenu menu, ItemStack type, boolean wantPlayerSide,
                                   LocalPlayer player, int searchOrder) {
        Slot s = scanTarget(menu.slots, type, wantPlayerSide, player, searchOrder, true);
        return s != null ? s : scanTarget(menu.slots, type, wantPlayerSide, player, searchOrder, false);
    }

    private static Slot scanTarget(List<Slot> slots, ItemStack type, boolean wantPlayerSide,
                                   LocalPlayer player, int searchOrder, boolean matchingOnly) {
        int n = slots.size();
        for (int k = 0; k < n; k++) {
            Slot slot = slots.get(searchOrder == 1 ? n - 1 - k : k);
            if (isPlayerSlot(slot, player) != wantPlayerSide) continue;
            if (!slot.mayPlace(type)) continue;
            ItemStack st = slot.getItem();
            if (matchingOnly) {
                if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, type)
                        && st.getCount() < slot.getMaxStackSize(st)) return slot;
            } else if (st.isEmpty()) {
                return slot;
            }
        }
        return null;
    }

    /** Find a stack of {@code type} on the wanted side that we can take items from. */
    private static Slot findSource(AbstractContainerMenu menu, ItemStack type, boolean fromPlayerSide,
                                   LocalPlayer player, int searchOrder) {
        List<Slot> slots = menu.slots;
        int n = slots.size();
        for (int k = 0; k < n; k++) {
            Slot slot = slots.get(searchOrder == 1 ? n - 1 - k : k);
            if (isPlayerSlot(slot, player) != fromPlayerSide) continue;
            if (!slot.hasItem() || !slot.mayPickup(player)) continue;
            if (ItemStack.isSameItemSameComponents(slot.getItem(), type)) return slot;
        }
        return null;
    }

    private static void click(AbstractContainerScreen<?> screen, Slot slot, int button, ClickType type) {
        ((AbstractContainerScreenInvoker) screen).mouseactions$slotClicked(slot, slot.index, button, type);
    }
}
