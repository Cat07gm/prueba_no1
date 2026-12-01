package pruebano1.modid.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.AllyProgressionManager;

/** Mixin de integración con el motor base. */
@Mixin(PlayerEntity.class)
public abstract class PlayerDeathGraceAndRescueMixin {

    @Inject(method = "dropInventory", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$interceptDropInventory(ServerWorld world, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity serverPlayer) {
            if (AllyProgressionManager.handlePlayerDeathDropInventory(serverPlayer)) {
                ci.cancel();
            }
        }
    }
}
