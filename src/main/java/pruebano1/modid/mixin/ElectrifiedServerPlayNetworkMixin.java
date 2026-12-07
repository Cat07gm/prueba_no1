package pruebano1.modid.mixin;

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.ElectrificationManager;

/** Bloquea en servidor el cambio de slot, intercambio de mano, soltar objetos y acciones durante electrificación. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ElectrifiedServerPlayNetworkMixin {

    @Shadow
    public ServerPlayerEntity player;

    @Inject(method = "onUpdateSelectedSlot", at = @At("HEAD"), cancellable = true)
    private void preventSlotChangeWhileElectrified(UpdateSelectedSlotC2SPacket packet, CallbackInfo ci) {
        if (!ElectrificationManager.isElectrified(this.player)) {
            return;
        }
        int locked = ElectrificationManager.getLockedSlot(this.player);
        this.player.getInventory().selectedSlot = locked;
        ((ServerPlayNetworkHandler) (Object) this).sendPacket(new UpdateSelectedSlotS2CPacket(locked));
        ci.cancel();
    }

    @Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
    private void preventActionsWhileElectrified(PlayerActionC2SPacket packet, CallbackInfo ci) {
        if (!ElectrificationManager.isElectrified(this.player)) {
            return;
        }
        PlayerActionC2SPacket.Action action = packet.getAction();
        if (action == PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND
                || action == PlayerActionC2SPacket.Action.DROP_ITEM
                || action == PlayerActionC2SPacket.Action.DROP_ALL_ITEMS
                || action == PlayerActionC2SPacket.Action.START_DESTROY_BLOCK
                || action == PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK
                || action == PlayerActionC2SPacket.Action.RELEASE_USE_ITEM) {
            this.player.playerScreenHandler.syncState();
            ci.cancel();
        }
    }
}
