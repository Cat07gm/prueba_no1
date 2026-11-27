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
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;

/**
 * Proyectil de vómito tóxico lanzado a larga distancia por "Betito" en La Cisterna.
 * Mantiene impulso bajo el agua y aplica náusea, veneno y lentitud al impactar.
 */
public class BetitoVomitEntity extends ThrownItemEntity implements FlyingItemEntity {

    private static final DustParticleEffect LIME_BILE_DUST = new DustParticleEffect(0x84CC16, 1.25F);
    private static final DustParticleEffect OLIVE_BILE_DUST = new DustParticleEffect(0x4D7C0F, 1.35F);

    private float impactDamage = 7.5F;

    public BetitoVomitEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public BetitoVomitEntity(World world, LivingEntity owner, float impactDamage) {
        super(ModEntities.BETITO_VOMIT_PROJECTILE, owner, world, new ItemStack(ModItem.BETITO_VOMIT));
        this.impactDamage = impactDamage;
    }

    public void setImpactDamage(float impactDamage) {
        this.impactDamage = impactDamage;
    }

    private boolean isCisternaMobOwner() {
        Entity owner = this.getOwner();
        return owner instanceof BetitoEntity
                || owner instanceof CisternaHoodedEntity
                || owner instanceof DamaDelAbismoEntity;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.BETITO_VOMIT;
    }

    @Override
    protected double getGravity() {
        return 0.04D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isTouchingWater()) {
            this.setVelocity(this.getVelocity().multiply(1.16D));
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY(), this.getZ(), 1, 0.06D, 0.06D, 0.06D, 0.01D);
            if (this.age % 2 == 0) {
                serverWorld.spawnParticles(LIME_BILE_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
        if (this.age > 110) {
            this.discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hit = entityHitResult.getEntity();
        Entity owner = this.getOwner();
        if (hit == owner || (isCisternaMobOwner()
                && (hit instanceof BetitoEntity || hit instanceof CisternaHoodedEntity || hit instanceof DamaDelAbismoEntity))) {
            return;
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            splash(serverWorld);
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            splash(serverWorld);
            this.discard();
        }
    }

    private void splash(ServerWorld world) {
        Entity owner = this.getOwner();
        boolean cisternaMobOwner = isCisternaMobOwner();
        SoundCategory soundCat = (owner instanceof net.minecraft.entity.player.PlayerEntity)
                ? SoundCategory.PLAYERS : SoundCategory.HOSTILE;
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_SLIME_SQUISH, soundCat, 1.2F, 0.65F);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_SPLASH_POTION_BREAK, soundCat, 0.9F, 0.72F);

        world.spawnParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY() + 0.15D, this.getZ(), 24, 0.85D, 0.35D, 0.85D, 0.06D);
        world.spawnParticles(LIME_BILE_DUST, this.getX(), this.getY() + 0.25D, this.getZ(), 12, 0.9D, 0.35D, 0.9D, 0.0D);
        world.spawnParticles(OLIVE_BILE_DUST, this.getX(), this.getY() + 0.25D, this.getZ(), 8, 0.85D, 0.35D, 0.85D, 0.0D);

        Box splashBox = new Box(this.getPos().add(-2.8D, -1.6D, -2.8D), this.getPos().add(2.8D, 2.4D, 2.8D));
        for (LivingEntity living : world.getEntitiesByClass(
                LivingEntity.class,
                splashBox,
                e -> e.isAlive() && e != owner && (!cisternaMobOwner
                        || (!(e instanceof BetitoEntity) && !(e instanceof CisternaHoodedEntity) && !(e instanceof DamaDelAbismoEntity)))
        )) {
            if (living instanceof net.minecraft.entity.player.PlayerEntity p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            living.damage(world, this.getDamageSources().thrown(this, owner), this.impactDamage);
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0));
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80, 1));
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
        }
    }
}
