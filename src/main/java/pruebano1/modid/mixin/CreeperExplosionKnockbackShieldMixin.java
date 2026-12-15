package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.explosion.ExplosionImpl;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.CreeperShieldManager;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Mixin(ExplosionImpl.class)
public abstract class CreeperExplosionKnockbackShieldMixin {

    @Shadow
    public abstract ServerWorld getWorld();

    @Shadow
    @Nullable
    public abstract Entity getEntity();

    @Shadow
    @Nullable
    public abstract LivingEntity getCausingEntity();

    @Shadow
    public abstract Map<PlayerEntity, Vec3d> getKnockbackByPlayer();

    @Inject(method = "getBlocksToDestroy", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$preventCreeperBlockDestruction(CallbackInfoReturnable<List<BlockPos>> cir) {
        if (this.getEntity() instanceof CreeperEntity || this.getCausingEntity() instanceof CreeperEntity) {
            cir.setReturnValue(List.of());
        }
    }

    @Inject(method = "explode", at = @At("TAIL"))
    private void pruebaNo1$cancelShieldedCreeperKnockback(CallbackInfo ci) {
        if (!(this.getEntity() instanceof CreeperEntity) && !(this.getCausingEntity() instanceof CreeperEntity)) {
            return;
        }
        long now = this.getWorld().getTime();
        Iterator<Map.Entry<PlayerEntity, Vec3d>> it = this.getKnockbackByPlayer().entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<PlayerEntity, Vec3d> entry = it.next();
            if (entry.getKey() instanceof ServerPlayerEntity sp && CreeperShieldManager.wasAbsorbedOnTick(sp, now)) {
                Vec3d kb = entry.getValue();
                if (kb != null && kb.lengthSquared() > 0.0D) {
                    sp.setVelocity(sp.getVelocity().subtract(kb));
                }
                it.remove();
            }
        }
    }
}
