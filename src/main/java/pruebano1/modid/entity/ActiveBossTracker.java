package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class ActiveBossTracker {

    private static final Set<LivingEntity> SERVER_BOSSES = ConcurrentHashMap.newKeySet();
    private static final Set<LivingEntity> CLIENT_BOSSES = ConcurrentHashMap.newKeySet();

    private ActiveBossTracker() {
    }

    public static boolean isTrackedBoss(@Nullable Entity entity) {
        return entity instanceof CharlieKirkEntity
                || entity instanceof DonaldTrumpEntity
                || entity instanceof JoseTorresEntity
                || entity instanceof JefriPensteinEntity
                || entity instanceof PiDidiEntity
                || entity instanceof DamaDelAbismoEntity
                || entity instanceof NinaFubolitaEntity
                || entity instanceof AmloEntity
                || entity instanceof ClaudiaSheinbaumEntity
                || entity instanceof AntiLonTerryEntity;
    }

    public static void onServerLoad(Entity entity) {
        if (entity instanceof LivingEntity living && isTrackedBoss(living)) {
            SERVER_BOSSES.add(living);
        }
    }

    public static void onServerUnload(Entity entity) {
        if (entity instanceof LivingEntity living) {
            SERVER_BOSSES.remove(living);
        }
    }

    public static void clearServer() {
        SERVER_BOSSES.clear();
    }

    public static void onClientLoad(Entity entity) {
        if (entity instanceof LivingEntity living && isTrackedBoss(living)) {
            CLIENT_BOSSES.add(living);
        }
    }

    public static void onClientUnload(Entity entity) {
        if (entity instanceof LivingEntity living) {
            CLIENT_BOSSES.remove(living);
        }
    }

    public static void clearClient() {
        CLIENT_BOSSES.clear();
    }

    @Nullable
    public static <T extends LivingEntity> T findFirstClient(
            World world,
            Class<T> type,
            Entity viewer,
            double expand,
            Predicate<T> predicate
    ) {
        if (CLIENT_BOSSES.isEmpty()) {
            return null;
        }
        Box searchBox = viewer.getBoundingBox().expand(expand);
        for (LivingEntity entry : CLIENT_BOSSES) {
            if (!type.isInstance(entry) || entry.isRemoved() || entry.getWorld() != world) {
                continue;
            }
            if (!entry.getBoundingBox().intersects(searchBox)) {
                continue;
            }
            T typed = type.cast(entry);
            if (predicate.test(typed)) {
                return typed;
            }
        }
        return null;
    }

    public static boolean hasActiveBossNearClient(@Nullable World world, @Nullable Entity viewer, double maxDist) {
        if (world == null || viewer == null || CLIENT_BOSSES.isEmpty()) {
            return false;
        }
        double maxSq = maxDist * maxDist;
        for (LivingEntity entry : CLIENT_BOSSES) {
            if (entry.isRemoved() || !entry.isAlive() || entry.getWorld() != world) {
                continue;
            }
            if (entry instanceof PiDidiEntity pi && !pi.isInCombat()) {
                continue;
            }
            if (entry.squaredDistanceTo(viewer) <= maxSq) {
                return true;
            }
        }
        return false;
    }

    public static void collectClientBosses(
            @Nullable World world,
            java.util.List<ClaudiaSheinbaumEntity> claudias,
            java.util.List<DamaDelAbismoEntity> debanis,
            double camX,
            double camY,
            double camZ,
            double maxDistSq
    ) {
        if (world == null || CLIENT_BOSSES.isEmpty()) {
            return;
        }
        for (LivingEntity entry : CLIENT_BOSSES) {
            if (entry.isRemoved() || !entry.isAlive() || entry.deathTime != 0 || entry.getWorld() != world) {
                continue;
            }
            if (entry.squaredDistanceTo(camX, camY, camZ) > maxDistSq) {
                continue;
            }
            if (entry instanceof ClaudiaSheinbaumEntity claudia) {
                claudias.add(claudia);
            } else if (entry instanceof DamaDelAbismoEntity debani
                    && !debani.isDormant()
                    && !debani.isInSpawnCinematic()) {
                debanis.add(debani);
            }
        }
    }

    public static <T extends LivingEntity> boolean hasServerBoss(
            ServerWorld world,
            Class<T> type,
            BlockPos center,
            double expand,
            Predicate<T> predicate
    ) {
        if (SERVER_BOSSES.isEmpty()) {
            return false;
        }
        Box box = new Box(center).expand(expand);
        for (LivingEntity entry : SERVER_BOSSES) {
            if (!type.isInstance(entry) || entry.isRemoved() || entry.getWorld() != world) {
                continue;
            }
            if (!entry.getBoundingBox().intersects(box)) {
                continue;
            }
            T typed = type.cast(entry);
            if (predicate.test(typed)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPlayerProtectedByBossCinematic(ServerWorld world, BlockPos playerPos) {
        if (SERVER_BOSSES.isEmpty()) {
            return false;
        }
        return hasServerBoss(world, JefriPensteinEntity.class, playerPos, 100.0D, JefriPensteinEntity::isInAnyCinematic)
                || hasServerBoss(world, JoseTorresEntity.class, playerPos, 100.0D, JoseTorresEntity::isInAnyCinematic)
                || hasServerBoss(world, CharlieKirkEntity.class, playerPos, 240.0D, CharlieKirkEntity::isInAnyCinematic)
                || hasServerBoss(world, DamaDelAbismoEntity.class, playerPos, 260.0D, DamaDelAbismoEntity::isInAnyCinematic)
                || hasServerBoss(world, AmloEntity.class, playerPos, 132.0D, AmloEntity::isInSpawnCinematic)
                || hasServerBoss(world, AntiLonTerryEntity.class, playerPos, 220.0D, AntiLonTerryEntity::isInAnyCinematic);
    }

    public static boolean isNearActiveBoss(ServerWorld world, BlockPos center, double radius) {
        if (SERVER_BOSSES.isEmpty()) {
            return false;
        }
        Box box = new Box(center).expand(radius);
        for (LivingEntity e : SERVER_BOSSES) {
            if (e.isRemoved() || !e.isAlive() || e.getWorld() != world || !e.getBoundingBox().intersects(box)) {
                continue;
            }
            if (e instanceof PiDidiEntity pi) {
                if (pi.isInCombat()) {
                    return true;
                }
            } else if (e instanceof CharlieKirkEntity ck) {
                if (!ck.isWaitingForPlayer()) {
                    return true;
                }
            } else if (e instanceof DamaDelAbismoEntity dama) {
                if (!dama.isDormant()) {
                    return true;
                }
            } else {
                return true;
            }
        }
        return false;
    }
}
