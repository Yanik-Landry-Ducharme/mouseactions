package dev.guiduc.mouseactions.mixin;

import dev.guiduc.mouseactions.InventoryHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks the container screen's mouse handlers. We only ever <em>cancel</em> vanilla
 * on {@code mouseDragged}, and only when we actually take over the gesture, so
 * normal clicking, vanilla drag-splitting (when a tweak is disabled), scrollbars,
 * etc. all keep working untouched.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void mouseactions$onMouseClicked(double mouseX, double mouseY, int button,
                                             CallbackInfoReturnable<Boolean> cir) {
        InventoryHandler.onMouseClicked((AbstractContainerScreen<?>) (Object) this, button);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void mouseactions$onMouseDragged(double mouseX, double mouseY, int button,
                                             double dragX, double dragY,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (InventoryHandler.onMouseDragged((AbstractContainerScreen<?>) (Object) this, button)) {
            cir.setReturnValue(true); // we handled it: skip vanilla quick-craft for this gesture
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void mouseactions$onMouseReleased(double mouseX, double mouseY, int button,
                                              CallbackInfoReturnable<Boolean> cir) {
        InventoryHandler.onMouseReleased();
    }
}
