package pruebano1.modid.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.network.TearGasBlurPayload;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Granada de gas lacrimógeno lanzada por los Granaderos del Zócalo. */
public class TearGasProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private static final float CLOUD_RADIUS = 3.8F;
    private static final int CLOUD_DURATION_TICKS = 90;
    private static final int DIRECT_BLUR_TICKS = 95;
    private static final int LINGERING_BLUR_TICKS = 55;
    private static final DustParticleEffect TEAR_GAS_DUST = new DustParticleEffect(0xCFD8DC, 1.85F);

    private static final class ActiveGasCloud {
        final RegistryKey<World> worldKey;
        final Vec3d center;
        int ticksRemaining;

        ActiveGasCloud(RegistryKey<World> worldKey, Vec3d center, int ticksRemaining) {
            this.worldKey = worldKey;
            this.center = center;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final List<ActiveGasCloud> ACTIVE_CLOUDS = new ArrayList<>();

    public TearGasProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public TearGasProjectileEntity(World world, LivingEntity owner) {
        super(ModEntities.TEAR_GAS_PROJECTILE, owner, world, new ItemStack(Items.FIREWORK_STAR));
    }

    public TearGasProjectileEntity(World world, double x, double y, double z) {
        super(ModEntities.TEAR_GAS_PROJECTILE, x, y, z, world, new ItemStack(Items.FIREWORK_STAR));
    }

    public static void clearServerCaches() {
        ACTIVE_CLOUDS.clear();
    }

    /** Actualiza las nubes activas de gas lacrimógeno en el servidor cada tick. */
    public static void tickActiveClouds(MinecraftServer server) {
        if (ACTIVE_CLOUDS.isEmpty()) {
            return;
        }
        Iterator<ActiveGasCloud> it = ACTIVE_CLOUDS.iterator();
        while (it.hasNext()) {
            ActiveGasCloud cloud = it.next();
            cloud.ticksRemaining--;
            if (cloud.ticksRemaining <= 0) {
                it.remove();
                continue;
            }
            ServerWorld world = server.getWorld(cloud.worldKey);
            if (world == null) {
                it.remove();
                continue;
            }
            if (cloud.ticksRemaining % 3 == 0) {
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        cloud.center.x, cloud.center.y + 0.35D, cloud.center.z,
                        4, CLOUD_RADIUS * 0.45D, 0.45D, CLOUD_RADIUS * 0.45D, 0.01D);
                world.spawnParticles(TEAR_GAS_DUST,
                        cloud.center.x, cloud.center.y + 0.55D, cloud.center.z,
                        5, CLOUD_RADIUS * 0.50D, 0.50D, CLOUD_RADIUS * 0.50D, 0.01D);
            }
            if (cloud.ticksRemaining % 15 == 0) {
                applyTearGasToNearbyPlayers(world, cloud.center, LINGERING_BLUR_TICKS, 0.85F, false);
            }
        }
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FIREWORK_STAR;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient && (this.age & 1) == 0) {
            this.getWorld().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.1D, this.getZ(), 0.0D, 0.01D, 0.0D);
        }
    }

    @Override
    protected boolean canHit(Entity entity) {
        if (entity instanceof PalacioNacionalMobEntity
                || entity instanceof ClaudiaSheinbaumEntity
                || entity instanceof AmloEntity
                || entity == this.getOwner()) {
            return false;
        }
        return super.canHit(entity);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            Entity target = entityHitResult.getEntity();
            if (target instanceof LivingEntity living && !(living instanceof PalacioNacionalMobEntity)) {
                Entity owner = this.getOwner();
                living.damage(serverWorld, this.getDamageSources().thrown(this, owner), 2.5F);
            }
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (!this.getWorld().isClient() && this.getWorld() instanceof ServerWorld serverWorld) {
            Vec3d pos = hitResult.getPos();
            detonateTearGas(serverWorld, pos);
            this.discard();
        }
    }

    private void detonateTearGas(ServerWorld world, Vec3d pos) {
        world.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.HOSTILE, 1.35F, 0.78F);
        world.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 0.85F, 0.70F);

        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                pos.x, pos.y + 0.35D, pos.z,
                22, 1.15D, 0.55D, 1.15D, 0.03D);
        world.spawnParticles(ParticleTypes.CLOUD,
                pos.x, pos.y + 0.45D, pos.z,
                16, 1.25D, 0.45D, 1.25D, 0.04D);
        world.spawnParticles(TEAR_GAS_DUST,
                pos.x, pos.y + 0.55D, pos.z,
                24, 1.35D, 0.55D, 1.35D, 0.02D);

        applyTearGasToNearbyPlayers(world, pos, DIRECT_BLUR_TICKS, 1.0F, true);
        ACTIVE_CLOUDS.add(new ActiveGasCloud(world.getRegistryKey(), pos, CLOUD_DURATION_TICKS));
    }

    private static void applyTearGasToNearbyPlayers(
            ServerWorld world,
            Vec3d center,
            int durationTicks,
            float intensity,
            boolean applyInitialSlowness
    ) {
        double radiusSq = CLOUD_RADIUS * CLOUD_RADIUS;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!BossScalingHelper.isValidCombatPlayer(player)) {
                continue;
            }
            if (player.squaredDistanceTo(center.x, center.y, center.z) <= radiusSq) {
                ServerPlayNetworking.send(player, new TearGasBlurPayload(durationTicks, intensity));
                if (applyInitialSlowness) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 0, false, true, true));
                }
            }
        }
    }
}
