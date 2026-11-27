package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.compat.WaystonesIntegration;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.PalacioNacionalStructure;

/**
 * Cóctel incendiario lanzado por el Encapuchado Incendiario de La Cisterna.
 * - En superficie: causa daño de impacto, prende fuego al camino sin dañar árboles y deja una nube térmica.
 * - Bajo el agua: actúa como carga química abisal que aplica Veneno, Lentitud y nube de tinta hirviente.
 */
public class MolotovProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private float impactDamage = 7.0F;
    private boolean underwaterChemical = false;

    public MolotovProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public MolotovProjectileEntity(World world, LivingEntity owner, float impactDamage) {
        super(ModEntities.MOLOTOV_PROJECTILE, owner, world, new ItemStack(ModItem.MOLOTOV_COCKTAIL));
        this.impactDamage = impactDamage;
        this.underwaterChemical = owner != null && owner.isTouchingWater();
    }

    public void setImpactDamage(float impactDamage) {
        this.impactDamage = impactDamage;
    }

    private boolean isCisternaMobOwner() {
        Entity owner = this.getOwner();
        return owner instanceof CisternaHoodedEntity
                || owner instanceof BetitoEntity
                || owner instanceof DamaDelAbismoEntity;
    }

    public void setUnderwaterChemical(boolean underwaterChemical) {
        this.underwaterChemical = underwaterChemical;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.MOLOTOV_COCKTAIL;
    }

    @Override
    protected double getGravity() {
        return 0.035D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isTouchingWater()) {
            this.underwaterChemical = true;
            this.setVelocity(this.getVelocity().multiply(1.15D));
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.isTouchingWater() || this.underwaterChemical) {
                serverWorld.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY(), this.getZ(), 1, 0.06D, 0.06D, 0.06D, 0.01D);
                serverWorld.spawnParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY(), this.getZ(), 1, 0.04D, 0.04D, 0.04D, 0.0D);
            } else {
                serverWorld.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.05D, 0.05D, 0.05D, 0.01D);
            }
        }
        if (this.age > 120) {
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
            detonate(serverWorld, hit.getBlockPos());
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            BlockPos hitPos = blockHitResult.getBlockPos().offset(blockHitResult.getSide());
            detonate(serverWorld, hitPos);
            this.discard();
        }
    }

    private void detonate(ServerWorld world, BlockPos center) {
        Entity owner = this.getOwner();
        boolean cisternaMobOwner = isCisternaMobOwner();
        SoundCategory soundCat = (owner instanceof net.minecraft.entity.player.PlayerEntity)
                ? SoundCategory.PLAYERS : SoundCategory.HOSTILE;
        boolean submerged = this.underwaterChemical || this.isTouchingWater() || world.getBlockState(center).isOf(Blocks.WATER);

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_SPLASH_POTION_BREAK, soundCat, 1.1F, submerged ? 0.65F : 0.85F
        );

        Box splash = new Box(this.getPos().add(-2.6D, -1.5D, -2.6D), this.getPos().add(2.6D, 2.5D, 2.6D));
        if (submerged) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, soundCat, 1.1F, 0.85F);
            world.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.2D, this.getZ(), 32, 1.0D, 0.6D, 1.0D, 0.06D);
            world.spawnParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.2D, this.getZ(), 20, 0.9D, 0.5D, 0.9D, 0.04D);
            world.spawnParticles(ParticleTypes.NAUTILUS, this.getX(), this.getY() + 0.2D, this.getZ(), 14, 0.8D, 0.4D, 0.8D, 0.03D);

            for (LivingEntity living : world.getEntitiesByClass(
                    LivingEntity.class,
                    splash,
                    e -> e.isAlive() && e != owner && (!cisternaMobOwner
                            || (!(e instanceof BetitoEntity) && !(e instanceof CisternaHoodedEntity) && !(e instanceof DamaDelAbismoEntity)))
            )) {
                living.damage(world, this.getDamageSources().thrown(this, owner), this.impactDamage);
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0));
            }
            return;
        }

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ITEM_FIRECHARGE_USE, soundCat, 1.0F, 0.9F
        );
        world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.2D, this.getZ(), 28, 1.1D, 0.45D, 1.1D, 0.05D);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.3D, this.getZ(), 12, 0.8D, 0.4D, 0.8D, 0.02D);

        for (LivingEntity living : world.getEntitiesByClass(
                LivingEntity.class,
                splash,
                e -> e.isAlive() && e != owner && (!cisternaMobOwner
                        || (!(e instanceof BetitoEntity) && !(e instanceof CisternaHoodedEntity) && !(e instanceof DamaDelAbismoEntity)))
        )) {
            living.damage(world, this.getDamageSources().thrown(this, owner), this.impactDamage);
            if (!living.isTouchingWater()) {
                living.setOnFireFor(5.0F);
            }
        }

        // Prender fuego en suelo firme seco (evitando quemar troncos, carteles o zonas protegidas)
        BlockPos.Mutable scan = new BlockPos.Mutable();
        BlockPos.Mutable belowPos = new BlockPos.Mutable();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    scan.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (DrafteaCasinoManager.isProtectedBlock(world, scan)
                            || CisternaStructure.isPosInCisterna(world, scan)
                            || PalacioNacionalStructure.isPosInPalacioNacional(world, scan)
                            || WaystonesIntegration.isUnbreakableWaystone(world, scan)) {
                        continue;
                    }
                    belowPos.set(scan.getX(), scan.getY() - 1, scan.getZ());
                    BlockState below = world.getBlockState(belowPos);
                    if (world.getBlockState(scan).isAir()
                            && below.isSideSolidFullSquare(world, belowPos, Direction.UP)
                            && !below.isIn(BlockTags.LOGS)
                            && !below.isIn(BlockTags.PLANKS)
                            && !below.isIn(BlockTags.LEAVES)) {
                        world.setBlockState(scan, Blocks.FIRE.getDefaultState(), 3);
                        break;
                    }
                }
            }
        }

        AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, this.getX(), this.getY() + 0.1D, this.getZ());
        if (owner instanceof LivingEntity livingOwner) {
            cloud.setOwner(livingOwner);
        }
        cloud.setRadius(2.8F);
        cloud.setRadiusGrowth(-0.015F);
        cloud.setWaitTime(5);
        cloud.setDuration(100);
        cloud.setParticleType(ParticleTypes.FLAME);
        cloud.addEffect(new StatusEffectInstance(StatusEffects.WITHER, 45, 1));
        world.spawnEntity(cloud);
    }
}
