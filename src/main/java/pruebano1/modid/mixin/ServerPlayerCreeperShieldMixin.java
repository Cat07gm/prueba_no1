package pruebano1.modid.mixin;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.CreeperShieldManager;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerCreeperShieldMixin {

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$absorbCreeperExplosionDamage(
            ServerWorld world,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (amount > 0.0F && CreeperShieldManager.tryAbsorbCreeperExplosion((ServerPlayerEntity) (Object) this, world, source)) {
            cir.setReturnValue(false);
        }
    }
}
