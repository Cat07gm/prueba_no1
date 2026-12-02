package pruebano1.modid.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import pruebano1.modid.entity.EndWhaleEntity;
import pruebano1.modid.entity.ModEntities;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Administra la aparición poco frecuente y estrictamente en el vacío de Ballenas del End,
 * flotando por encima, al nivel o por debajo de las islas exteriores sin chocar con piedra.
 */
public final class EndWhaleSpawnManager {

    private static final int MAX_END_WHALES = 2;
    private static final int CHECK_INTERVAL_TICKS = 200; // cada 10 segundos
    private static final long MIN_SPAWN_COOLDOWN_TICKS = 1200L; // mínimo 60 s entre spawns
    private static final float SPAWN_CHANCE_PER_CHECK = 0.055F;

    private static final Set<EndWhaleEntity> LOADED_WHALES = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;
    private static long nextAllowedSpawnTick = 0L;

    private EndWhaleSpawnManager() {
    }

    public static void clearServerCaches() {
        LOADED_WHALES.clear();
        tickCounter = 0;
        nextAllowedSpawnTick = 0L;
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (world != null && !world.isClient() && entity instanceof EndWhaleEntity whale) {
            LOADED_WHALES.add(whale);
        }
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity instanceof EndWhaleEntity whale) {
            LOADED_WHALES.remove(whale);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        tickCounter++;
        if (tickCounter < CHECK_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;

        ServerWorld endWorld = server.getWorld(World.END);
        if (endWorld == null || endWorld.getPlayers().isEmpty()) {
            return;
        }

        int aliveInEnd = 0;
        Iterator<EndWhaleEntity> it = LOADED_WHALES.iterator();
        while (it.hasNext()) {
            EndWhaleEntity whale = it.next();
            if (!whale.isAlive() || whale.isRemoved()) {
                it.remove();
                continue;
            }
            if (whale.getWorld() == endWorld) {
                aliveInEnd++;
            }
        }
        if (aliveInEnd >= MAX_END_WHALES) {
            return;
        }

        long now = endWorld.getTime();
        if (now < nextAllowedSpawnTick) {
            return;
        }
        if (endWorld.random.nextFloat() >= SPAWN_CHANCE_PER_CHECK) {
            return;
        }

        List<ServerPlayerEntity> candidates = new ArrayList<>();
        for (ServerPlayerEntity sp : endWorld.getPlayers()) {
            if (!sp.isSpectator() && sp.isAlive()) {
                candidates.add(sp);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        ServerPlayerEntity anchorPlayer = candidates.get(endWorld.random.nextInt(candidates.size()));

        double spawnX = 0.0D;
        double spawnY = 64.0D;
        double spawnZ = 0.0D;
        boolean foundOpenVoid = false;

        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = endWorld.random.nextDouble() * Math.PI * 2.0D;
            double minD = attempt < 4 ? 125.0D : 98.0D;
            double spanD = attempt < 4 ? 90.0D : 67.0D;
            double dist = minD + endWorld.random.nextDouble() * spanD;
            double candX = anchorPlayer.getX() + Math.cos(angle) * dist;
            double candZ = anchorPlayer.getZ() + Math.sin(angle) * dist;

            float bandRoll = endWorld.random.nextFloat();
            double candY;
            if (bandRoll < 0.34F) {
                candY = 8.0D + endWorld.random.nextDouble() * 14.0D;
            } else if (bandRoll < 0.67F) {
                candY = 52.0D + endWorld.random.nextDouble() * 20.0D;
            } else {
                candY = 106.0D + endWorld.random.nextDouble() * 36.0D;
            }

            int hClear = attempt < 4 ? 62 : 48;
            int vClear = attempt < 4 ? 18 : 14;
            if (endWorld.isChunkLoaded(MathHelper.floor(candX) >> 4, MathHelper.floor(candZ) >> 4)
                    && EndWhaleEntity.isOpenVoidArea(endWorld, candX, candY, candZ, hClear, vClear)) {
                spawnX = candX;
                spawnY = candY;
                spawnZ = candZ;
                foundOpenVoid = true;
                break;
            }
        }
        if (!foundOpenVoid) {
            return;
        }

        double toPlayerDx = anchorPlayer.getX() - spawnX;
        double toPlayerDz = anchorPlayer.getZ() - spawnZ;
        float towardPlayer = (float) MathHelper.atan2(-toPlayerDx, toPlayerDz);
        float sideOffset = (endWorld.random.nextBoolean() ? 1.0F : -1.0F)
                * (0.85F + endWorld.random.nextFloat() * 0.40F);
        float headingRad = towardPlayer + sideOffset;

        EndWhaleEntity whale = ModEntities.END_WHALE.create(endWorld, SpawnReason.NATURAL);
        if (whale == null) {
            return;
        }
        float scale = 0.95F + endWorld.random.nextFloat() * 0.25F;
        whale.refreshPositionAndAngles(spawnX, spawnY, spawnZ, (float) Math.toDegrees(headingRad), 0.0F);
        whale.configureSpawn(spawnY, headingRad, scale);
        if (endWorld.spawnEntity(whale)) {
            LOADED_WHALES.add(whale);
            nextAllowedSpawnTick = now + MIN_SPAWN_COOLDOWN_TICKS;
        }
    }
}
