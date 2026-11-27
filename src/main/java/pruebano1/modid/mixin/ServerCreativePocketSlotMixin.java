package pruebano1.modid.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.inventory.PocketSlotInventory;

/**
 * Permite sincronizar en modo Creativo (pestaña Supervivencia) los ítems colocados en el
 * Slot de Bolsillo (índice 46+), ya que vanilla restringe {@code onCreativeInventoryAction} a 1..45.
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerCreativePocketSlotMixin {

    @Shadow
    public ServerPlayerEntity player;

    @Inject(method = "onCreativeInventoryAction", at = @At("TAIL"))
    private void pruebaNo1$syncCreativePocketSlot(CreativeInventoryActionC2SPacket packet, CallbackInfo ci) {
        if (!this.player.isInCreativeMode()) {
            return;
        }
        int slotId = packet.slot();
        if (slotId >= 46 && slotId < this.player.playerScreenHandler.slots.size()) {
            Slot slot = this.player.playerScreenHandler.getSlot(slotId);
            if (slot.inventory instanceof PocketSlotInventory) {
                ItemStack stack = packet.stack();
                boolean valid = stack.isEmpty() || (stack.isItemEnabled(this.player.getWorld().getEnabledFeatures())
                        && stack.getCount() <= stack.getMaxCount());
                if (valid) {
                    slot.setStack(stack);
                    slot.markDirty();
                    this.player.playerScreenHandler.sendContentUpdates();
                }
            }
        }
    }
}
