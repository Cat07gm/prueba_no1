package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.CisternaClientState;
import pruebano1.modid.client.NocheRedsClient;

/** Hace que la noche sea considerablemente más clara durante el evento Noche reds. */
@Mixin(ClientWorld.class)
public abstract class ClientWorldNocheRedsMixin {

    @Inject(method = "getSkyBrightness", at = @At("RETURN"), cancellable = true)
    private void pruebaNo1$brightenSkyDuringNocheReds(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (!NocheRedsClient.isActive()) {
            return;
        }
        ClientWorld self = (ClientWorld) (Object) this;
        if (self.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && CisternaClientState.isPhase2BlackoutAffecting(mc.player)) {
            return;
        }
        float vanilla = cir.getReturnValue();
        if (vanilla < 0.62F) {
            cir.setReturnValue(0.62F);
        }
    }
}
