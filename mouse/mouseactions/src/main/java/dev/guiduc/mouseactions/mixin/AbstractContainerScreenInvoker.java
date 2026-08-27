package dev.guiduc.mouseactions.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@code AbstractContainerScreen#slotClicked}, the exact method the game
 * runs when you click a slot. Driving every tweak through it means our simulated
 * clicks travel the same code path (and network packets) as manual clicks, so the
 * server never sees anything unusual and the client stays in sync.
 */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenInvoker {
    @Invoker("slotClicked")
    void mouseactions$slotClicked(Slot slot, int slotId, int mouseButton, ClickType actionType);
}
