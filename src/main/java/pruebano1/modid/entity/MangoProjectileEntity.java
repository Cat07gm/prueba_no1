package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;

/**
 * Proyectil de Mango lanzado por Carlita a media distancia en La Casa de José Torres.
 */
public class MangoProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    public static final float DEFAULT_DAMAGE = 7.5F;
    private static final DustParticleEffect MANGO_DUST = new DustParticleEffect(0xFFA000, 1.0F);
    private static final ItemStack MANGO_PARTICLE_STACK = new ItemStack(ModItem.MANGO);

    private float hitDamage = DEFAULT_DAMAGE;

    public MangoProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public MangoProjectileEntity(World world, LivingEntity owner, float hitDamage) {
        super(ModEntities.MANGO_PROJECTILE, owner, world, new ItemStack(ModItem.MANGO));
        this.hitDamage = hitDamage;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.MANGO;
    }

    @Override
    protected double getGravity() {
        return 0.03D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.age % 2 == 0) {
                serverWorld.spawnParticles(MANGO_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.03D, 0.03D, 0.03D, 0.0D);
            }
            if (this.age > 90) {
                this.discard();
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hitEntity = entityHitResult.getEntity();
        Entity owner = this.getOwner();

        if (hitEntity == owner
                || hitEntity instanceof CasaJoseTorresMobEntity
                || hitEntity instanceof JoseTorresEntity
                || CharlieEpsteinSummonHelper.isEpsteinSummon(hitEntity)) {
            return;
        }
        if (!(hitEntity instanceof LivingEntity)) {
            return;
        }

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            hitEntity.damage(serverWorld, this.getDamageSources().thrown(this, owner), this.hitDamage);
            serverWorld.playSound(
                    null, hitEntity.getX(), hitEntity.getY(), hitEntity.getZ(),
                    SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.HOSTILE,
                    0.95F, 1.15F
            );
            serverWorld.playSound(
                    null, hitEntity.getX(), hitEntity.getY(), hitEntity.getZ(),
                    SoundEvents.ENTITY_GENERIC_EAT.value(), SoundCategory.HOSTILE,
                    0.8F, 1.05F
            );
            spawnSplashParticles(serverWorld, hitEntity.getX(), hitEntity.getBodyY(0.55D), hitEntity.getZ());
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            Vec3d p = blockHitResult.getPos();
            serverWorld.playSound(
                    null, p.x, p.y, p.z,
                    SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.HOSTILE,
                    0.75F, 1.25F
            );
            spawnSplashParticles(serverWorld, p.x, p.y, p.z);
            this.discard();
        }
    }

    private static void spawnSplashParticles(ServerWorld world, double x, double y, double z) {
        world.spawnParticles(MANGO_DUST, x, y, z, 8, 0.22D, 0.22D, 0.22D, 0.04D);
        world.spawnParticles(
                new ItemStackParticleEffect(ParticleTypes.ITEM, MANGO_PARTICLE_STACK),
                x, y, z, 6, 0.18D, 0.18D, 0.18D, 0.08D
        );
    }
}
