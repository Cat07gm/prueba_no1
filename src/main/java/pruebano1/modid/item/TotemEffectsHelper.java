package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import pruebano1.modid.ModItem;

import java.util.List;

/** Aplica bonificaciones post-consumo escaladas para cada tótem personalizado. */
public final class TotemEffectsHelper {

    private TotemEffectsHelper() {
    }

    public static void applyCustomTotemBonuses(LivingEntity entity, ItemStack totemStack) {
        if (entity == null || totemStack == null || totemStack.isEmpty()) {
            return;
        }

        float maxHp = Math.max(2.0F, entity.getMaxHealth());
        float hp = entity.getHealth();

        if (totemStack.isOf(ModItem.NAZITOTEM)) {
            entity.setHealth(Math.min(maxHp, Math.max(4.0F, hp)));
            entity.setAbsorptionAmount(8.0F);
        } else if (totemStack.isOf(ModItem.ISRATOTEM)) {
            entity.setHealth(Math.min(maxHp, Math.max(6.0F, hp)));
            entity.setAbsorptionAmount(12.0F);
        } else if (totemStack.isOf(ModItem.CUACKTOTEM)) {
            entity.setHealth(Math.min(maxHp, Math.max(8.0F, hp)));
            entity.setAbsorptionAmount(16.0F);
        } else if (totemStack.isOf(ModItem.TECLATOTEM)) {
            entity.setHealth(Math.min(maxHp, Math.max(10.0F, maxHp * 0.35F)));
            entity.setAbsorptionAmount(20.0F);
        } else if (totemStack.isOf(ModItem.SIXTOTEM)) {
            entity.setHealth(Math.min(maxHp, Math.max(12.0F, maxHp * 0.50F)));
            entity.setAbsorptionAmount(24.0F);
        } else if (totemStack.isOf(ModItem.LONTOTEM)) {
            entity.setHealth(maxHp);
            entity.setAbsorptionAmount(32.0F);
            entity.extinguish();
            entity.setAir(entity.getMaxAir());
            entity.timeUntilRegen = Math.max(entity.timeUntilRegen, 50);
            if (entity.getWorld() instanceof ServerWorld serverWorld) {
                triggerLonTotemShockwave(serverWorld, entity);
            }
        }
    }

    private static void triggerLonTotemShockwave(ServerWorld serverWorld, LivingEntity entity) {
        List<LivingEntity> nearby = serverWorld.getEntitiesByClass(
                LivingEntity.class,
                entity.getBoundingBox().expand(6.0D, 3.0D, 6.0D),
                other -> other != entity
                        && other.isAlive()
                        && (other instanceof HostileEntity || (other instanceof MobEntity mob && mob.getTarget() == entity))
        );

        for (LivingEntity target : nearby) {
            Vec3d diff = target.getPos().subtract(entity.getPos());
            double horizSq = diff.x * diff.x + diff.z * diff.z;
            Vec3d dir = horizSq > 1.0E-4D
                    ? new Vec3d(diff.x, 0.0D, diff.z).normalize()
                    : new Vec3d(0.0D, 0.0D, 1.0D);
            target.addVelocity(dir.x * 1.35D, 0.42D, dir.z * 1.35D);
            target.velocityModified = true;
        }

        serverWorld.spawnParticles(
                ParticleTypes.TOTEM_OF_UNDYING,
                entity.getX(), entity.getBodyY(0.5D), entity.getZ(),
                28, 0.9D, 0.8D, 0.9D, 0.35D
        );
        serverWorld.spawnParticles(
                ParticleTypes.END_ROD,
                entity.getX(), entity.getBodyY(0.5D), entity.getZ(),
                18, 1.2D, 0.6D, 1.2D, 0.18D
        );
    }
}
