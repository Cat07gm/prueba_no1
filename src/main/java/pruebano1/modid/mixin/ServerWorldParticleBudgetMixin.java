package pruebano1.modid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import pruebano1.modid.world.ServerParticleBudgetManager;

@Mixin(ServerWorld.class)
public abstract class ServerWorldParticleBudgetMixin {

    @WrapMethod(method = "spawnParticles(Lnet/minecraft/particle/ParticleEffect;ZZDDDIDDDD)I")
    private <T extends ParticleEffect> int pruebaNo1$limitServerParticles(
            T effect,
            boolean force,
            boolean important,
            double x,
            double y,
            double z,
            int count,
            double dx,
            double dy,
            double dz,
            double speed,
            Operation<Integer> original
    ) {
        int clamped = ServerParticleBudgetManager.clampSpawnCount(
                (ServerWorld) (Object) this,
                effect,
                count,
                force || important
        );
        if (clamped <= 0) {
            return 0;
        }
        return original.call(effect, force, important, x, y, z, clamped, dx, dy, dz, speed);
    }
}
