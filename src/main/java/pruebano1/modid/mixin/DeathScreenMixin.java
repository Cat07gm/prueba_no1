package pruebano1.modid.mixin;

import net.minecraft.client.gui.screen.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.PlayerDeathKoOverlay;

/**
 * Mantiene desactivados los botones de la pantalla de muerte y bloquea los clics
 * hasta que termine el GIF de Terry Papeado.
 */
@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin {

    @Shadow
    private int ticksSinceDeath;

    @Shadow
    private void setButtonsActive(boolean active) {
    }

    @Unique
    private boolean pruebaNo1$initializedLock = false;

    @Unique
    private boolean pruebaNo1$unlockedAfterKo = false;

    @Inject(method = "init", at = @At("TAIL"))
    private void pruebaNo1$lockButtonsOnDeathInit(CallbackInfo ci) {
        if (!this.pruebaNo1$initializedLock) {
            this.pruebaNo1$initializedLock = true;
            PlayerDeathKoOverlay.onDeathScreenInit();
        }
        this.pruebaNo1$unlockedAfterKo = false;
        if (PlayerDeathKoOverlay.isRespawnLocked()) {
            this.setButtonsActive(false);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void pruebaNo1$keepButtonsLockedDuringKoGif(CallbackInfo ci) {
        if (PlayerDeathKoOverlay.isRespawnLocked()) {
            this.pruebaNo1$unlockedAfterKo = false;
            this.setButtonsActive(false);
        } else if (!this.pruebaNo1$unlockedAfterKo && this.ticksSinceDeath >= 20) {
            this.pruebaNo1$unlockedAfterKo = true;
            this.setButtonsActive(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$blockMouseClicksDuringKoGif(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (PlayerDeathKoOverlay.isRespawnLocked()) {
            cir.setReturnValue(false);
        }
    }
}
