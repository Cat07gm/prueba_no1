package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Proyectil gigante "Despensa del DIF" lanzado por AMLO en dos entregas seguidas:
 * - Caja 3D monumental más grande que la Bola de Hielo gigante de José Torres y el bloque de billetes de Pi Didi.
 * - Al impactar detona una gran explosión sin romper bloques, con alto daño en área y empuje radial.
 */
public class DespensaDifProjectileEntity extends ProjectileEntity implements GeoEntity {

    private static final DustParticleEffect DIF_MAGENTA_DUST = new DustParticleEffect(0xA21CAF, 1.8F);
    private static final DustParticleEffect DIF_WHITE_DUST = new DustParticleEffect(0xF8FAFC, 1.6F);
    private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private float explosionDamage = 30.0F;

    public DespensaDifProjectileEntity(EntityType<? extends ProjectileEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
    }

    public DespensaDifProjectileEntity(World world, LivingEntity owner, float explosionDamage) {
        this(ModEntities.DESPENSA_DIF_PROJECTILE, world);
        this.setOwner(owner);
        this.explosionDamage = explosionDamage;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("ExplosionDamage", this.explosionDamage);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("ExplosionDamage")) {
            this.explosionDamage = nbt.getFloat("ExplosionDamage");
        }
    }

    @Override
    protected boolean canHit(Entity entity) {
        Entity owner = this.getOwner();
        if (entity == owner || entity instanceof AmloEntity || entity instanceof ClaudiaSheinbaumEntity) {
            return false;
        }
        return super.canHit(entity);
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        if (hit.getType() != HitResult.Type.MISS) {
            this.onCollision(hit);
        }

        Vec3d vel = this.getVelocity();
        this.setPosition(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(DIF_MAGENTA_DUST, this.getX(), this.getY() + 0.7D, this.getZ(), 5, 0.55D, 0.55D, 0.55D, 0.03D);
            serverWorld.spawnParticles(DIF_WHITE_DUST, this.getX(), this.getY() + 0.7D, this.getZ(), 4, 0.55D, 0.55D, 0.55D, 0.02D);
            serverWorld.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.7D, this.getZ(), 2, 0.45D, 0.45D, 0.45D, 0.02D);
            if (this.age > 120) {
                detonate(serverWorld, this.getPos());
                this.discard();
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            detonate(serverWorld, entityHitResult.getEntity().getPos());
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            detonate(serverWorld, blockHitResult.getPos());
            this.discard();
        }
    }

    private void detonate(ServerWorld world, Vec3d center) {
        Entity owner = this.getOwner();
        world.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.5F, 0.72F
        );
        world.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 2.2F, 0.85F
        );

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.8D, center.z, 2, 0.5D, 0.4D, 0.5D, 0.0D);
        world.spawnParticles(DIF_MAGENTA_DUST, center.x, center.y + 1.0D, center.z, 75, 2.4D, 1.5D, 2.4D, 0.14D);
        world.spawnParticles(DIF_WHITE_DUST, center.x, center.y + 1.0D, center.z, 60, 2.2D, 1.4D, 2.2D, 0.12D);
        world.spawnParticles(ParticleTypes.FIREWORK, center.x, center.y + 1.1D, center.z, 35, 1.6D, 1.2D, 1.6D, 0.16D);

        double radius = 8.5D;
        Box area = new Box(
                center.x - radius, center.y - 4.0D, center.z - radius,
                center.x + radius, center.y + 6.0D, center.z + radius
        );
        List<LivingEntity> victims = world.getEntitiesByClass(
                LivingEntity.class,
                area,
                e -> e != owner
                        && !(e instanceof AmloEntity)
                        && !(e instanceof ClaudiaSheinbaumEntity)
                        && !(e instanceof PibbleEntity)
                        && e.isAlive()
                        && !e.isSpectator()
        );
        for (LivingEntity victim : victims) {
            double dist = Math.sqrt(victim.squaredDistanceTo(center));
            if (dist > radius) {
                continue;
            }
            float falloff = (float) Math.max(0.50D, 1.0D - (dist / (radius * 1.45D)));
            float dmg = this.explosionDamage * falloff;
            victim.damage(world, this.getDamageSources().thrown(this, owner != null ? owner : this), dmg);

            Vec3d diff = victim.getPos().subtract(center);
            Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
            if (horiz.lengthSquared() < 0.001D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            victim.setVelocity(horiz.x * 2.25D * falloff, 0.78D, horiz.z * 2.25D * falloff);
            victim.velocityModified = true;
            if (victim instanceof ServerPlayerEntity sp) {
                sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(SPIN_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
