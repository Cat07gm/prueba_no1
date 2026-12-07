package pruebano1.modid.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.ElectrificationClientState;

/** Anula el movimiento, salto, agacharse y esprintar mientras el jugador está electrificado. */
@Mixin(KeyboardInput.class)
public abstract class ElectrifiedKeyboardInputMixin extends Input {

    @Inject(method = "tick", at = @At("TAIL"))
    private void cancelMovementWhileElectrified(CallbackInfo ci) {
        if (ElectrificationClientState.isLocalPlayerElectrified()) {
            this.playerInput = PlayerInput.DEFAULT;
            this.movementForward = 0.0F;
            this.movementSideways = 0.0F;
        }
    }
}
