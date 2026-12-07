package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModEffects;
import pruebano1.modid.world.CasaBlancaStructure;
import pruebano1.modid.world.DownedStateManager;

import java.util.List;
import java.util.UUID;

public final class CharlieEpsteinSummonHelper {

    public static final String EPSTEIN_SUMMON_TAG = "charlie_epstein_kid";
    public static final String VICTIM_TAG_PREFIX = "charlie_epstein_victim:";

    private CharlieEpsteinSummonHelper() {}

    public static void markAsEpsteinSummon(MobEntity kid, ServerPlayerEntity victim) {
        kid.addCommandTag(EPSTEIN_SUMMON_TAG);
        kid.addCommandTag(VICTIM_TAG_PREFIX + victim.getUuidAsString());
        kid.setPersistent();
        kid.setTarget(victim);
    }

    public static boolean isEpsteinSummon(@Nullable Entity entity) {
        return entity != null && entity.getCommandTags().contains(EPSTEIN_SUMMON_TAG);
    }

    public static boolean hasEpsteinEffect(@Nullable LivingEntity entity) {
        return entity instanceof PlayerEntity player
                && player.isAlive()
                && !player.isSpectator()
                && !player.isCreative()
                && !DownedStateManager.isDowned(player)
                && player.hasStatusEffect(ModEffects.EPSTEIN_EFFECT);
    }

    public static boolean canEpsteinSummonTarget(MobEntity kid, @Nullable LivingEntity candidate) {
        if (!isEpsteinSummon(kid)) {
            return true;
        }
        if (candidate == null || !hasEpsteinEffect(candidate)) {
            return false;
        }
        if (kid.getWorld() instanceof ServerWorld serverWorld
                && candidate.getWorld() instanceof ServerWorld candidateWorld) {
            if (CasaBlancaStructure.isPosInCasaBlanca(serverWorld, kid.getBlockPos())
                    && !CasaBlancaStructure.isPosInCasaBlanca(candidateWorld, candidate.getBlockPos())) {
                return false;
            }
        }
        return true;
    }

    private static final java.util.Map<MobEntity, UUID> VICTIM_UUID_CACHE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    @Nullable
    private static UUID extractVictimUuid(MobEntity kid) {
        UUID cached = VICTIM_UUID_CACHE.get(kid);
        if (cached != null) {
            return cached;
        }
        for (String tag : kid.getCommandTags()) {
            if (tag.startsWith(VICTIM_TAG_PREFIX)) {
                try {
                    UUID parsed = UUID.fromString(tag.substring(VICTIM_TAG_PREFIX.length()));
                    VICTIM_UUID_CACHE.put(kid, parsed);
                    return parsed;
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    public static boolean tickEpsteinSummon(MobEntity kid, ServerWorld world) {
        if (!isEpsteinSummon(kid)) {
            return false;
        }

        if (kid.age % 10 == 0) {
            boolean charlieActive = ActiveBossTracker.hasServerBoss(
                    world,
                    CharlieKirkEntity.class,
                    kid.getBlockPos(),
                    140.0D,
                    c -> c.isAlive() && !c.isDyingCinematic()
            );
            if (!charlieActive) {
                despawnWithSmoke(world, kid);
                return true;
            }
        }

        UUID victimId = extractVictimUuid(kid);
        ServerPlayerEntity victim = null;
        if (victimId != null) {
            PlayerEntity rawVictim = world.getPlayerByUuid(victimId);
            if (rawVictim instanceof ServerPlayerEntity sp
                    && hasEpsteinEffect(sp)
                    && sp.squaredDistanceTo(kid) <= 96.0D * 96.0D
                    && (!CasaBlancaStructure.isPosInCasaBlanca(world, kid.getBlockPos())
                            || CasaBlancaStructure.isPosInCasaBlanca(world, sp.getBlockPos()))) {
                victim = sp;
            }
        }

        if (victim == null) {
            despawnWithSmoke(world, kid);
            return true;
        }

        LivingEntity currentTarget = kid.getTarget();
        if (currentTarget != null && !canEpsteinSummonTarget(kid, currentTarget)) {
            kid.setTarget(null);
            currentTarget = null;
        }
        if (kid.getAttacker() != null && !canEpsteinSummonTarget(kid, kid.getAttacker())) {
            kid.setAttacker(null);
        }

        if (currentTarget == null || !currentTarget.isAlive()) {
            kid.setTarget(victim);
        }
        return false;
    }

    public static void discardAllEpsteinSummonsNear(ServerWorld world, Vec3d center, double radius) {
        Box box = new Box(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        List<MobEntity> summonedKids = world.getEntitiesByClass(
                MobEntity.class,
                box,
                mob -> mob.isAlive() && isEpsteinSummon(mob)
        );
        for (MobEntity kid : summonedKids) {
            despawnWithSmoke(world, kid);
        }
    }

    private static void despawnWithSmoke(ServerWorld world, MobEntity kid) {
        world.spawnParticles(
                ParticleTypes.POOF,
                kid.getX(), kid.getBodyY(0.5D), kid.getZ(),
                10, 0.25D, 0.30D, 0.25D, 0.04D
        );
        world.spawnParticles(
                ParticleTypes.WITCH,
                kid.getX(), kid.getBodyY(0.5D), kid.getZ(),
                6, 0.22D, 0.28D, 0.22D, 0.03D
        );
        kid.discard();
    }
}
