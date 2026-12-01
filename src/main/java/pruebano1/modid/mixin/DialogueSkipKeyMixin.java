package pruebano1.modid.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PibbleDialogueOverlay;

/** Mixin de integración con el motor base. */
@Mixin(Keyboard.class)
public class DialogueSkipKeyMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void pruebano1$handleDialogueDismissKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (this.client == null
                || this.client.getWindow() == null
                || window != this.client.getWindow().getHandle()
                || action != GLFW.GLFW_PRESS
                || this.client.currentScreen != null) {
            return;
        }
        if (PibbleDialogueOverlay.isSkippableActive() && (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_X)) {
            PibbleDialogueOverlay.dismissByPlayer();
            ci.cancel();
        }
    }
}
