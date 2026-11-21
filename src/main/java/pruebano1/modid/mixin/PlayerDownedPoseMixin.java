package pruebano1.modid.mixin;

import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.DownedStateManager;

/**
 * Mantiene la pose de arrastre (SWIMMING) mientras el jugador está caído esperando reanimación.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerDownedPoseMixin {

    @Inject(method = "updatePose", at = @At("HEAD"), cancellable = true)
    private void forceDownedCrawlPose(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (DownedStateManager.isDowned(self)) {
            self.setPose(EntityPose.SWIMMING);
            ci.cancel();
        }
    }
}
