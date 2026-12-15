package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.CreeperShieldSyncPayload;
import pruebano1.modid.network.CreeperShieldTriggerPayload;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Estado cliente del escudo anti-Creeper y sus destellos temporales al absorber explosiones. */
public final class CreeperShieldClientState {

    public static final float MAX_ANIM_TICKS = 18.0F;

    public static final class TriggerAnim {
        public final boolean golden;
        public float ageTicks;

        TriggerAnim(boolean golden) {
            this.golden = golden;
            this.ageTicks = 0.0F;
        }
    }

    private static volatile int localTier = 0;
    private static volatile int localCharges = 0;
    private static final Map<UUID, TriggerAnim> ACTIVE_ANIMS = new ConcurrentHashMap<>();

    private CreeperShieldClientState() {
    }

    public static int getLocalTier() {
        return localTier;
    }

    public static int getLocalCharges() {
        return localCharges;
    }

    public static boolean hasActiveAnimations() {
        return !ACTIVE_ANIMS.isEmpty();
    }

    public static Map<UUID, TriggerAnim> getActiveAnimations() {
        return ACTIVE_ANIMS;
    }

    public static void applySync(@Nullable CreeperShieldSyncPayload payload) {
        if (payload == null) {
            localTier = 0;
            localCharges = 0;
            return;
        }
        localTier = Math.max(0, payload.tier());
        localCharges = Math.max(0, payload.charges());
        if (localCharges == 0) {
            localTier = 0;
        }
    }

    public static void trigger(@Nullable CreeperShieldTriggerPayload payload) {
        if (payload == null || payload.playerUuid() == null) {
            return;
        }
        ACTIVE_ANIMS.put(payload.playerUuid(), new TriggerAnim(payload.golden()));
    }

    public static void tickClient(@Nullable MinecraftClient client) {
        if (ACTIVE_ANIMS.isEmpty()) {
            return;
        }
        if (client == null || client.world == null) {
            ACTIVE_ANIMS.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        Iterator<Map.Entry<UUID, TriggerAnim>> it = ACTIVE_ANIMS.entrySet().iterator();
        while (it.hasNext()) {
            TriggerAnim anim = it.next().getValue();
            anim.ageTicks += 1.0F;
            if (anim.ageTicks >= MAX_ANIM_TICKS) {
                it.remove();
            }
        }
    }

    public static void reset() {
        localTier = 0;
        localCharges = 0;
        ACTIVE_ANIMS.clear();
    }
}
