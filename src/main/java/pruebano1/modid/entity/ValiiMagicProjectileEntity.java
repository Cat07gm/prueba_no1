package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModParticles;

/**
 * Orbe mágico rosa disparado por Valii Uwu cuando ataca a distancia.
 * Mantiene trayectoria estable incluso bajo el agua, inflige 8 de daño mágico
 * e invoca partículas de Hello Kitty al impactar contra un enemigo.
 */
public class ValiiMagicProjectileEntity extends ThrownItemEntity {

    private float damage = 8.0F;
    private Vec3d fixedVelocity = Vec3d.ZERO;

    public ValiiMagicProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
    }

    public ValiiMagicProjectileEntity(World world, LivingEntity owner, float damage) {
        super(ModEntities.VALII_MAGIC_PROJECTILE, owner, world, new ItemStack(Items.PINK_PETALS));
        this.damage = damage;
        this.setNoGravity(true);
    }

    public void launchVelocity(Vec3d vel) {
        this.fixedVelocity = vel;
        this.setVelocity(vel);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.PINK_PETALS;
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
        if (this.getWorld() instanceof ServerWorld serverWorld && (this.age % 2 == 0)) {
            serverWorld.spawnParticles(
                    ModParticles.VALII_PINK_PETAL,
                    this.getX(), this.getY(), this.getZ(),
                    1, 0.08D, 0.08D, 0.08D, 0.01D
            );
        }
        if (this.age > 80) {
            this.discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        Entity hit = entityHitResult.getEntity();
        Entity owner = this.getOwner();
        if (hit == owner || !ValiiUwuEntity.isValidTargetForValii(hit)) {
            return;
        }

        hit.damage(
                serverWorld,
                this.getDamageSources().indirectMagic(this, owner != null ? owner : this),
                this.damage
        );

        serverWorld.spawnParticles(
                ModParticles.HELLO_KITTY,
                hit.getX(), hit.getBodyY(0.55D), hit.getZ(),
                4, 0.25D, 0.25D, 0.25D, 0.04D
        );
        serverWorld.spawnParticles(
                ModParticles.VALII_WHITE_FLOWER,
                hit.getX(), hit.getBodyY(0.55D), hit.getZ(),
                3, 0.20D, 0.20D, 0.20D, 0.03D
        );
        serverWorld.playSound(
                null,
                hit.getX(), hit.getY(), hit.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.NEUTRAL,
                0.6F,
                1.45F
        );
        this.discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                    ModParticles.VALII_PINK_PETAL,
                    this.getX(), this.getY(), this.getZ(),
                    2, 0.12D, 0.12D, 0.12D, 0.02D
            );
            this.discard();
        }
    }
}
