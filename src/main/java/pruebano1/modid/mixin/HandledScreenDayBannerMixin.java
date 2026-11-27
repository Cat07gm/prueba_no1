package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.DayCounterOverlay;

/**
 * Evita resaltar ranuras o mostrar tooltips de objetos ocultos detrás del estandarte desplegado.
 */
@Mixin(HandledScreen.class)
public abstract class HandledScreenDayBannerMixin {

    @Inject(method = "isPointOverSlot", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$ignoreSlotUnderDayBanner(Slot slot, double pointX, double pointY, CallbackInfoReturnable<Boolean> cir) {
        if (DayCounterOverlay.isPointOverOpenBanner((Screen) (Object) this, pointX, pointY)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "drawMouseoverTooltip", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$suppressItemTooltipUnderDayBanner(DrawContext context, int x, int y, CallbackInfo ci) {
        if (DayCounterOverlay.isPointOverOpenBanner((Screen) (Object) this, x, y)) {
            ci.cancel();
        }
    }
}
