package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.AllyProgressionManager;

/** Mixin de integración con el motor base. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityGraceXpMixin {

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$suppressXpDuringGrace(ServerWorld world, @Nullable Entity attacker, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity serverPlayer
                && AllyProgressionManager.shouldSuppressXpDrop(serverPlayer)) {
            ci.cancel();
        }
    }
}
