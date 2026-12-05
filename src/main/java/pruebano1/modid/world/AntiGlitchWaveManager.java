package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pruebano1.modid.network.AntiGlitchWavePayload;

/** Gestión de estado y lógica del sistema. */
public final class AntiGlitchWaveManager {

    private static final long TICKS_PER_DAY = 24000L;
    private static long lastObservedDay = -1L;

    private AntiGlitchWaveManager() {
    }

    public static void reset() {
        lastObservedDay = -1L;
    }

    public static boolean isMilestoneDay(long day) {
        return day >= 10L && (day % 10L == 0L);
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }

        long currentDay = (Math.max(0L, overworld.getTimeOfDay()) / TICKS_PER_DAY) + 1L;
        if (lastObservedDay < 0L) {
            lastObservedDay = currentDay;
            return;
        }

        if (currentDay > lastObservedDay) {
            lastObservedDay = currentDay;
            if (isMilestoneDay(currentDay) && !isStoryFinished(server)) {
                triggerForOverworldPlayers(server, overworld, currentDay, false);
            }
        } else if (currentDay < lastObservedDay) {
            lastObservedDay = currentDay;
        }
    }

    /** Tras derrotar a Anti Lon Terry ya no hay onda expansiva cada 10 días. */
    private static boolean isStoryFinished(MinecraftServer server) {
        StoryProgressionState story = StoryProgressionState.get(server);
        return story != null && story.isStoryFinished();
    }

    public static int triggerManual(MinecraftServer server, long day) {
        if (server == null) {
            return 0;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return 0;
        }
        return triggerForOverworldPlayers(server, overworld, Math.max(10L, day), true);
    }

    public static void triggerManualForPlayer(ServerPlayerEntity player, long day) {
        if (player == null || player.getServer() == null) {
            return;
        }
        ServerWorld overworld = player.getServer().getOverworld();
        if (overworld == null) {
            return;
        }
        double[] spawn = resolveSpawnCoords(player.getServer(), overworld);
        ServerPlayNetworking.send(player, new AntiGlitchWavePayload(Math.max(10L, day), spawn[0], spawn[1], true));
    }

    private static int triggerForOverworldPlayers(MinecraftServer server, ServerWorld overworld, long day, boolean immediate) {
        double[] spawn = resolveSpawnCoords(server, overworld);
        AntiGlitchWavePayload payload = new AntiGlitchWavePayload(day, spawn[0], spawn[1], immediate);
        int sent = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.getServerWorld().getRegistryKey() == World.OVERWORLD) {
                ServerPlayNetworking.send(player, payload);
                sent++;
            }
        }
        return sent;
    }

    private static double[] resolveSpawnCoords(MinecraftServer server, ServerWorld overworld) {
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor != null) {
            return new double[]{anchor.centerX() + 0.5D, anchor.centerZ() + 0.5D};
        }
        BlockPos spawnPos = overworld.getSpawnPos();
        return new double[]{spawnPos.getX() + 0.5D, spawnPos.getZ() + 0.5D};
    }
}
