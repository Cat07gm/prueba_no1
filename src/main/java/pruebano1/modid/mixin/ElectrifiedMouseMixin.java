package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.ElectrificationClientState;

/** Impide cambiar el ítem seleccionado con la rueda del ratón mientras el jugador está electrificado. */
@Mixin(Mouse.class)
public abstract class ElectrifiedMouseMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void cancelHotbarScrollWhileElectrified(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (this.client != null
                && this.client.currentScreen == null
                && ElectrificationClientState.isLocalPlayerElectrified()) {
            ci.cancel();
        }
    }
}
