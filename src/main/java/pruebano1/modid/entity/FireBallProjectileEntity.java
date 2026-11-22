package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DrafteaCasinoManager;

import java.util.List;

/**
 * Proyectil arrojadizo "FireBall":
 * - Se obtiene matando Ghasts o Blazes.
 * - Causa muy poco daño directo (2.0F = 1 corazón) y una explosión mínima no destructiva (1.65 bloques, 1.5F daño),
 *   prendiendo fuego a los objetivos alcanzados.
 */
public class FireBallProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private static final DustParticleEffect HEAT_EMBER_DUST = new DustParticleEffect(0xFF6A00, 0.9F);
    private static final float DIRECT_DAMAGE = 2.0F;
    private static final float SPLASH_DAMAGE = 1.5F;
    private static final double MINI_BLAST_RADIUS = 1.65D;

    public FireBallProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public FireBallProjectileEntity(World world, LivingEntity owner, ItemStack stack) {
        super(ModEntities.FIRE_BALL_PROJECTILE, owner, world, stack);
    }

    public FireBallProjectileEntity(World world, double x, double y, double z, ItemStack stack) {
        super(ModEntities.FIRE_BALL_PROJECTILE, x, y, z, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.FIRE_BALL;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.isTouchingWater()) {
                serverWorld.playSound(
                        null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.65F, 1.4F
                );
                serverWorld.spawnParticles(
                        ParticleTypes.SMOKE,
                        this.getX(), this.getY(), this.getZ(),
                        4, 0.1D, 0.1D, 0.1D, 0.02D
                );
                this.discard();
                return;
            }

            if (this.age % 2 == 0) {
                serverWorld.spawnParticles(
                        ParticleTypes.FLAME,
                        this.getX(), this.getY(), this.getZ(),
                        1, 0.06D, 0.06D, 0.06D, 0.01D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.SMOKE,
                        this.getX(), this.getY(), this.getZ(),
                        1, 0.05D, 0.05D, 0.05D, 0.01D
                );
                serverWorld.spawnParticles(
                        HEAT_EMBER_DUST,
                        this.getX(), this.getY(), this.getZ(),
                        1, 0.05D, 0.05D, 0.05D, 0.01D
                );
            }

            if (this.age > 160) {
                this.discard();
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hitEntity = entityHitResult.getEntity();
        Entity owner = this.getOwner();

        if (hitEntity == owner) {
            return;
        }

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (!DrafteaCasinoManager.isInSafeZone(serverWorld, hitEntity.getBlockPos())) {
                hitEntity.damage(
                        serverWorld,
                        this.getDamageSources().thrown(this, owner != null ? owner : this),
                        DIRECT_DAMAGE
                );
                hitEntity.setOnFireFor(5.0F);
            }
            detonateMiniExplosion(serverWorld, hitEntity.getPos(), hitEntity);
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            detonateMiniExplosion(serverWorld, blockHitResult.getPos(), null);
            this.discard();
        }
    }

    private void detonateMiniExplosion(ServerWorld world, Vec3d center, @Nullable Entity directHit) {
        Entity owner = this.getOwner();

        world.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5F, 1.45F
        );
        world.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.75F, 1.15F
        );

        world.spawnParticles(
                ParticleTypes.EXPLOSION,
                center.x, center.y + 0.15D, center.z,
                1, 0.05D, 0.05D, 0.05D, 0.0D
        );
        world.spawnParticles(
                ParticleTypes.FLAME,
                center.x, center.y + 0.25D, center.z,
                14, 0.35D, 0.35D, 0.35D, 0.06D
        );
        world.spawnParticles(
                ParticleTypes.LAVA,
                center.x, center.y + 0.25D, center.z,
                6, 0.30D, 0.25D, 0.30D, 0.04D
        );
        world.spawnParticles(
                ParticleTypes.SMOKE,
                center.x, center.y + 0.25D, center.z,
                8, 0.30D, 0.30D, 0.30D, 0.03D
        );

        Box area = new Box(
                center.x - MINI_BLAST_RADIUS, center.y - MINI_BLAST_RADIUS, center.z - MINI_BLAST_RADIUS,
                center.x + MINI_BLAST_RADIUS, center.y + MINI_BLAST_RADIUS, center.z + MINI_BLAST_RADIUS
        );
        List<LivingEntity> victims = world.getEntitiesByClass(
                LivingEntity.class,
                area,
                e -> e != owner && e != directHit && e.isAlive() && !e.isSpectator()
        );

        for (LivingEntity victim : victims) {
            if (DrafteaCasinoManager.isInSafeZone(world, victim.getBlockPos())) {
                continue;
            }
            if (victim.squaredDistanceTo(center) > MINI_BLAST_RADIUS * MINI_BLAST_RADIUS) {
                continue;
            }

            victim.damage(
                    world,
                    this.getDamageSources().thrown(this, owner != null ? owner : this),
                    SPLASH_DAMAGE
            );
            victim.setOnFireFor(4.0F);

            Vec3d diff = victim.getPos().subtract(center);
            Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
            if (horiz.lengthSquared() < 0.001D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            victim.addVelocity(horiz.x * 0.25D, 0.14D, horiz.z * 0.25D);
            victim.velocityModified = true;
            if (victim instanceof ServerPlayerEntity serverPlayer) {
                serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
            }
        }
    }
}
