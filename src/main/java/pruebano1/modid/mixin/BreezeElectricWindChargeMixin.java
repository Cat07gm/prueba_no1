package pruebano1.modid.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.AbstractWindChargeEntity;
import net.minecraft.entity.projectile.BreezeWindChargeEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.ElectrificationManager;
import pruebano1.modid.world.StoryActInterludeManager;

/** Electriza a los jugadores alcanzados por descargas de viento de Breezes de Fulgurita. */
@Mixin(BreezeWindChargeEntity.class)
public abstract class BreezeElectricWindChargeMixin extends AbstractWindChargeEntity {

    protected BreezeElectricWindChargeMixin(EntityType<? extends AbstractWindChargeEntity> type, World world) {
        super(type, world);
    }

    @Inject(method = "createExplosion", at = @At("TAIL"))
    private void electrifyNearbyPlayers(Vec3d pos, CallbackInfo ci) {
        if (!(this.getWorld() instanceof ServerWorld serverWorld)
                || !StoryActInterludeManager.isElectricStormMob(this.getOwner())) {
            return;
        }
        double radius = 2.85D;
        double radiusSq = radius * radius;
        Box box = Box.of(pos, radius * 2.0D, radius * 2.0D, radius * 2.0D);
        for (ServerPlayerEntity player : serverWorld.getEntitiesByClass(ServerPlayerEntity.class, box,
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
            if (player.getBoundingBox().squaredMagnitude(pos) <= radiusSq || player.squaredDistanceTo(pos) <= radiusSq) {
                ElectrificationManager.tryElectrifyFromMobAttack(serverWorld, player);
            }
        }
    }
}
