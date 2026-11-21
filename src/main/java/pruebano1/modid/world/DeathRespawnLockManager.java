package pruebano1.modid.world;

import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Autoridad en servidor para impedir que un jugador muerto reaparezca antes de que
 * concluya el GIF de Terry Papeado (110 ticks / 5.5 segundos).
 */
public final class DeathRespawnLockManager {

    public static final int LOCK_DURATION_TICKS = 110;

    private static final Map<UUID, Integer> LOCK_TICKS = new HashMap<>();
    private static final Set<UUID> DEFERRED_RESPAWN = new HashSet<>();

    private DeathRespawnLockManager() {
    }

    public static void onPlayerDeath(MinecraftServer server, ServerPlayerEntity deadPlayer) {
        LOCK_TICKS.put(deadPlayer.getUuid(), LOCK_DURATION_TICKS);
        DEFERRED_RESPAWN.remove(deadPlayer.getUuid());

        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other != deadPlayer && other.getHealth() <= 0.0F && !other.notInAnyWorld) {
                LOCK_TICKS.put(other.getUuid(), LOCK_DURATION_TICKS);
            }
        }
    }

    public static boolean isLocked(UUID playerId) {
        return LOCK_TICKS.getOrDefault(playerId, 0) > 0;
    }

    public static void deferRespawn(UUID playerId) {
        DEFERRED_RESPAWN.add(playerId);
    }

    public static void onDisconnect(UUID playerId) {
        LOCK_TICKS.remove(playerId);
        DEFERRED_RESPAWN.remove(playerId);
    }

    public static void clearAll() {
        LOCK_TICKS.clear();
        DEFERRED_RESPAWN.clear();
    }

    public static void tick(MinecraftServer server) {
        if (LOCK_TICKS.isEmpty()) {
            return;
        }

        List<UUID> expired = new ArrayList<>();
        Iterator<Map.Entry<UUID, Integer>> iterator = LOCK_TICKS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int next = entry.getValue() - 1;
            if (next <= 0) {
                expired.add(entry.getKey());
                iterator.remove();
            } else {
                entry.setValue(next);
            }
        }

        for (UUID uuid : expired) {
            if (DEFERRED_RESPAWN.remove(uuid)) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
                if (player != null && !player.notInAnyWorld && player.getHealth() <= 0.0F) {
                    player.networkHandler.onClientStatus(
                            new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN)
                    );
                }
            }
        }
    }
}
