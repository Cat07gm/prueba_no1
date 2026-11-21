package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.ModItem;
import pruebano1.modid.item.TokenFornaitItem;
import pruebano1.modid.world.CasinoPrankManager;

/**
 * Si un jugador recoge un "Token Fornait" lanzado como trampa, detona con confeti y lo avienta
 * de forma inofensiva en vez de darle monedas reales.
 */
@Mixin(ItemEntity.class)
public abstract class TokenFornaitPickupMixin {

    @Shadow
    public abstract boolean cannotPickup();

    @Inject(method = "onPlayerCollision", at = @At("HEAD"), cancellable = true)
    private void interceptArmedTokenFornait(PlayerEntity player, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.getWorld().isClient()) {
            return;
        }
        ItemEntity itemEntity = (ItemEntity) self;
        if (this.cannotPickup() || player.isSpectator()) {
            return;
        }
        if (itemEntity.getStack().isOf(ModItem.TOKEN_FORNAIT)
                && self.getCommandTags().contains(TokenFornaitItem.ARMED_TAG)
                && player instanceof ServerPlayerEntity victim
                && self.getWorld() instanceof ServerWorld serverWorld) {
            itemEntity.discard();
            CasinoPrankManager.detonateTokenFornait(serverWorld, victim, false);
            ci.cancel();
        }
    }
}
