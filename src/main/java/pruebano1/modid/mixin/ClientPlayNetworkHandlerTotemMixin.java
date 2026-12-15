package pruebano1.modid.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.PocketTotemClientCache;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerTotemMixin {

    @Inject(method = "getActiveDeathProtector", at = @At("RETURN"), cancellable = true)
    private static void pruebaNo1$usePocketTotemForAnimation(PlayerEntity player, CallbackInfoReturnable<ItemStack> cir) {
        if (player == null) {
            return;
        }
        ItemStack stoneHeart = PocketTotemClientCache.consumeRecentIfStoneHeart();
        if (!stoneHeart.isEmpty()) {
            cir.setReturnValue(stoneHeart);
            return;
        }
        for (Hand hand : Hand.values()) {
            if (player.getStackInHand(hand).contains(DataComponentTypes.DEATH_PROTECTION)) {
                return;
            }
        }
        ItemStack cached = PocketTotemClientCache.consumeRecent();
        if (!cached.isEmpty() && cached.contains(DataComponentTypes.DEATH_PROTECTION)) {
            cir.setReturnValue(cached);
            return;
        }
        if (player instanceof PlayerPocketSlotAccess pocketAccess) {
            ItemStack pocket = pocketAccess.pruebaNo1$getPocketStack();
            if (!pocket.isEmpty() && pocket.contains(DataComponentTypes.DEATH_PROTECTION)) {
                cir.setReturnValue(pocket.copy());
            }
        }
    }
}
