package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.network.BossAttackVfxPayload;

public class AbyssalWaterBoltEntity extends ThrownItemEntity implements FlyingItemEntity {

    private float damage = 13.0F;
    private Vec3d fixedVelocity = Vec3d.ZERO;

    public AbyssalWaterBoltEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
    }

    public AbyssalWaterBoltEntity(World world, LivingEntity owner, float damage) {
        super(ModEntities.ABYSSAL_WATER_BOLT_PROJECTILE, owner, world, new ItemStack(ModItem.ABYSSAL_WATER_BOLT));
        this.damage = damage;
        this.setNoGravity(true);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    private boolean isCisternaMobOwner() {
        Entity owner = this.getOwner();
        return owner instanceof DamaDelAbismoEntity
                || owner instanceof CisternaHoodedEntity
                || owner instanceof BetitoEntity;
    }

    public void launchVelocity(Vec3d vel) {
        this.fixedVelocity = vel;
        this.setVelocity(vel);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.ABYSSAL_WATER_BOLT;
    }

    @Override
    protected double getGravity() {
        return 0.0D;
    }

    @Override
    public void tick() {
        if (this.fixedVelocity.lengthSquared() <= 1.0E-4D && this.getVelocity().lengthSquared() > 1.0E-4D) {
            this.fixedVelocity = this.getVelocity();
        }
        super.tick();
        if (this.isTouchingWater() && this.fixedVelocity.lengthSquared() > 1.0E-4D) {
            this.setVelocity(this.fixedVelocity);
        }
        if (this.getWorld().isClient) {
            this.getWorld().addParticle(ParticleTypes.BUBBLE, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
            this.getWorld().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
            if ((this.age & 1) == 0) {
                this.getWorld().addParticle(ParticleTypes.GLOW, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
            }
        } else if (this.age > 90) {
            this.discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hit = entityHitResult.getEntity();
        Entity owner = this.getOwner();
        if (hit == owner || (isCisternaMobOwner()
                && (hit instanceof DamaDelAbismoEntity || hit instanceof CisternaHoodedEntity || hit instanceof BetitoEntity))) {
            return;
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            boolean playerShot = owner instanceof net.minecraft.entity.player.PlayerEntity;
            hit.damage(
                    serverWorld,
                    playerShot ? this.getDamageSources().thrown(this, owner)
                            : this.getDamageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null),
                    this.damage
            );
            if (hit instanceof LivingEntity living) {
                living.setAir(Math.max(0, living.getAir() - 45));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 1));
            }
            if (this.fixedVelocity.lengthSquared() > 1.0E-4D) {
                Vec3d push = this.fixedVelocity.normalize().multiply(0.65D);
                hit.addVelocity(push.x, 0.18D, push.z);
                if (hit instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                }
            }
            serverWorld.playSound(
                    null, hit.getX(), hit.getY(), hit.getZ(),
                    SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED,
                    playerShot ? SoundCategory.PLAYERS : SoundCategory.HOSTILE,
                    1.0F, 1.3F
            );
            serverWorld.spawnParticles(ParticleTypes.SPLASH, this.getX(), this.getY(), this.getZ(), 18, 0.3D, 0.3D, 0.3D, 0.15D);
            serverWorld.spawnParticles(ParticleTypes.GLOW_SQUID_INK, this.getX(), this.getY(), this.getZ(), 6, 0.25D, 0.25D, 0.25D, 0.05D);
            emitImpactRing(serverWorld, this.getPos());
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY(), this.getZ(), 12, 0.25D, 0.25D, 0.25D, 0.05D);
            serverWorld.spawnParticles(ParticleTypes.GLOW_SQUID_INK, this.getX(), this.getY(), this.getZ(), 5, 0.22D, 0.22D, 0.22D, 0.04D);
            emitImpactRing(serverWorld, blockHitResult.getPos());
            this.discard();
        }
    }

    private void emitImpactRing(ServerWorld world, Vec3d pos) {
        int theme = BossAttackVfxPayload.THEME_DEBANI_ABYSS_CYAN;
        if (this.getOwner() instanceof DamaDelAbismoEntity debani) {
            theme = debani.isAntiClone()
                    ? BossAttackVfxPayload.THEME_ANTI_GLITCH
                    : (debani.isPhase2() ? BossAttackVfxPayload.THEME_DEBANI_PHASE2_VIOLET : BossAttackVfxPayload.THEME_DEBANI_ABYSS_CYAN);
        }
        BossAttackVfxPayload.sendToNearby(world, pos, 72.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SHOCK_RING,
                pos.x, pos.y + 0.1D, pos.z,
                0.35D, 0.0D, 0.0D,
                2.2F, 10, theme
        ));
    }
}
