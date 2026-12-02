package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PibbleDialogueOverlay;

/** Oculta el chat mientras un diálogo interactivo de historia o NPC está en pantalla. */
@Mixin(ChatHud.class)
public abstract class ChatHudDialogueHideMixin {

    @Inject(
            method = "render(Lnet/minecraft/client/gui/DrawContext;IIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebano1$hideChatDuringDialogue(
            DrawContext context,
            int currentTick,
            int mouseX,
            int mouseY,
            boolean focused,
            CallbackInfo ci
    ) {
        if (!focused && PibbleDialogueOverlay.shouldHideChat()) {
            ci.cancel();
        }
    }
}
