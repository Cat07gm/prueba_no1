package pruebano1.modid.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.PlayerDeathKoOverlay;

/** Mixin de integración con el motor base. */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientDeathRespawnMixin {

    @Inject(method = "showsDeathScreen", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$alwaysShowDeathScreen(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }

    @Inject(method = "requestRespawn", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$blockEarlyRespawnRequest(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        if (!self.isAlive() && PlayerDeathKoOverlay.isRespawnLocked()) {
            ci.cancel();
        }
    }
}
