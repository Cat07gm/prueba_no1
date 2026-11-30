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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;

/**
 * Proyectil "Tarjeta del Banco del Bienestar":
 * - Más fuerte que la Bola de Hielo de la dungeon anterior (14.5F base en jefe, 14.0F al lanzarla).
 * - Al golpear detiene momentáneamente al objetivo, aplica Lentitud severa breve y Luminiscencia.
 */
public class BienestarCardProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private static final DustParticleEffect GUINDA_DUST = new DustParticleEffect(0x881337, 1.15F);
    private static final DustParticleEffect GOLD_DUST = new DustParticleEffect(0xEAB308, 1.05F);

    private float hitDamage = 14.5F;

    public BienestarCardProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public BienestarCardProjectileEntity(World world, LivingEntity owner, ItemStack stack, float hitDamage) {
        super(ModEntities.BIENESTAR_CARD_PROJECTILE, owner, world, stack);
        this.hitDamage = hitDamage;
    }

    public BienestarCardProjectileEntity(World world, double x, double y, double z, ItemStack stack) {
        super(ModEntities.BIENESTAR_CARD_PROJECTILE, x, y, z, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.BIENESTAR_CARD;
    }

    @Override
    protected double getGravity() {
        return 0.015D;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("HitDamage", this.hitDamage);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("HitDamage")) {
            this.hitDamage = nbt.getFloat("HitDamage");
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(GUINDA_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.04D, 0.04D, 0.04D, 0.01D);
            if (this.age % 2 == 0) {
                serverWorld.spawnParticles(GOLD_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.04D, 0.04D, 0.04D, 0.01D);
            }
            if (this.age > 120) {
                this.discard();
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hit = entityHitResult.getEntity();
        Entity owner = this.getOwner();
        if (hit == owner) {
            return;
        }
        if (owner instanceof AmloAllyEntity) {
            if (AmloAllyEntity.isFriendlyTarget(hit)) {
                return;
            }
        } else if (pruebano1.modid.world.AntiLonTerryDungeonManager.isAntiTeam(owner)
                && pruebano1.modid.world.AntiLonTerryDungeonManager.isAntiTeam(hit)) {
            return;
        } else {
            boolean palacioOwner = owner instanceof AmloEntity
                    || owner instanceof ClaudiaSheinbaumEntity
                    || owner instanceof PalacioNacionalMobEntity;
            if (palacioOwner && (hit instanceof AmloEntity
                    || hit instanceof ClaudiaSheinbaumEntity
                    || hit instanceof PalacioNacionalMobEntity
                    || hit instanceof AntiLonTerryEntity
                    || hit.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG))) {
                return;
            }
        }

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            hit.damage(
                    serverWorld,
                    this.getDamageSources().thrown(this, owner != null ? owner : this),
                    this.hitDamage
            );

            if (hit instanceof LivingEntity living && living.isAlive()) {
                boolean isBossCard = !(owner instanceof PalacioNacionalMobEntity) && !(owner instanceof AmloAllyEntity);
                if (isBossCard) {
                    // Frenar al enemigo por unos instantes
                    living.setVelocity(0.0D, Math.min(0.0D, living.getVelocity().y), 0.0D);
                    living.velocityModified = true;
                    if (living instanceof ServerPlayerEntity sp) {
                        sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                    }
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 26, 4, false, true, true), owner);
                } else {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 1, false, true, true), owner);
                }
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0, false, true, true), owner);
            }

            Vec3d pos = hit.getPos();
            serverWorld.playSound(
                    null, pos.x, pos.y + 0.8D, pos.z,
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.15F, 1.35F
            );
            serverWorld.playSound(
                    null, pos.x, pos.y + 0.8D, pos.z,
                    SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.HOSTILE, 0.85F, 1.5F
            );
            serverWorld.spawnParticles(GUINDA_DUST, pos.x, hit.getBodyY(0.5D), pos.z, 10, 0.25D, 0.3D, 0.25D, 0.04D);
            serverWorld.spawnParticles(GOLD_DUST, pos.x, hit.getBodyY(0.5D), pos.z, 8, 0.25D, 0.3D, 0.25D, 0.04D);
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
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 0.8F, 1.25F
            );
            serverWorld.spawnParticles(GUINDA_DUST, p.x, p.y, p.z, 6, 0.15D, 0.15D, 0.15D, 0.03D);
            serverWorld.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.08D, 0.08D, 0.08D, 0.02D);
            this.discard();
        }
    }
}
