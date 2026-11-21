package pruebano1.modid.mixin;

import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.DeathRespawnLockManager;

/**
 * Bloquea en servidor los paquetes anticipados de reaparición mientras siga activo
 * el bloqueo del GIF de Terry Papeado para el jugador caído.
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerRespawnLockMixin {

    @Shadow
    public ServerPlayerEntity player;

    @Inject(
            method = "onClientStatus",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerPlayerEntity;updateLastActionTime()V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void pruebaNo1$blockRespawnDuringKoGif(ClientStatusC2SPacket packet, CallbackInfo ci) {
        if (packet.getMode() == ClientStatusC2SPacket.Mode.PERFORM_RESPAWN
                && !this.player.notInAnyWorld
                && this.player.getHealth() <= 0.0F
                && DeathRespawnLockManager.isLocked(this.player.getUuid())) {
            DeathRespawnLockManager.deferRespawn(this.player.getUuid());
            ci.cancel();
        }
    }
}
