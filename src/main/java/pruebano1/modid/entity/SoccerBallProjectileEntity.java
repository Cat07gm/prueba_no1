package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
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

/**
 * Pelota de fútbol pateada por "La Niña Fubolita".
 * Ataque cómico: prácticamente no hace daño (1.5F = menos de un corazón) y da un empujón ligero.
 */
public class SoccerBallProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private float customDamage = -1.0F;

    public SoccerBallProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public SoccerBallProjectileEntity(World world, LivingEntity owner) {
        super(ModEntities.SOCCER_BALL_PROJECTILE, owner, world, new ItemStack(ModItem.SOCCER_BALL));
    }

    public void setCustomDamage(float customDamage) {
        this.customDamage = customDamage;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.SOCCER_BALL;
    }

    @Override
    protected double getGravity() {
        return 0.03D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.age > 80) {
            this.discard();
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
        if ((owner instanceof NinaFubolitaEntity || owner instanceof NinaFutbolistaEntity)
                && (hit instanceof NinaFubolitaEntity || hit instanceof NinaFutbolistaEntity)) {
            return;
        }
        if ((owner instanceof ClaudiaSheinbaumEntity || owner instanceof AmloEntity)
                && (hit instanceof ClaudiaSheinbaumEntity
                || hit instanceof AmloEntity
                || hit.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG))) {
            return;
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            boolean playerShot = owner instanceof PlayerEntity;
            float dmg = this.customDamage > 0.0F ? this.customDamage : (playerShot ? 5.5F : 1.5F);
            double kbStrength = playerShot ? 0.85D : 0.55D;
            hit.damage(serverWorld, this.getDamageSources().thrown(this, owner), dmg);
            Vec3d push = this.getVelocity();
            Vec3d horiz = new Vec3d(push.x, 0.0D, push.z);
            if (horiz.lengthSquared() > 1.0E-4D) {
                Vec3d kb = horiz.normalize().multiply(kbStrength);
                hit.addVelocity(kb.x, 0.22D, kb.z);
                if (hit instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                }
            }
            serverWorld.playSound(
                    null, hit.getX(), hit.getY(), hit.getZ(),
                    SoundEvents.ENTITY_SLIME_JUMP,
                    playerShot ? SoundCategory.PLAYERS : SoundCategory.HOSTILE,
                    0.9F, 1.35F
            );
            serverWorld.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 5, 0.15D, 0.15D, 0.15D, 0.03D);
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.HOSTILE, 0.65F, 1.25F
            );
            this.discard();
        }
    }
}
