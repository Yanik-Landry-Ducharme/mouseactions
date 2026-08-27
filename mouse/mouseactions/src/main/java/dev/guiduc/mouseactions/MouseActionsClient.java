package dev.guiduc.mouseactions;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MouseActionsClient implements ClientModInitializer {

    public static final String MOD_ID = "mouseactions";
    public static final Logger LOGGER = LoggerFactory.getLogger("Mouse Actions");

    @Override
    public void onInitializeClient() {
        MouseActionsConfig.load();

        // Click / drag / release are handled by the mixin. Scroll is handled here through
        // Fabric API so we don't depend on which class overrides mouseScrolled.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractContainerScreen<?> containerScreen) {
                ScreenMouseEvents.allowMouseScroll(screen).register(
                        (scr, mouseX, mouseY, horizontalAmount, verticalAmount) ->
                                // returning false cancels vanilla; do that only when we handled it
                                !InventoryHandler.onMouseScrolled(containerScreen, verticalAmount));
            }
        });

        LOGGER.info("[Mouse Actions] Loaded - inventory mouse tweaks active.");
    }
}
