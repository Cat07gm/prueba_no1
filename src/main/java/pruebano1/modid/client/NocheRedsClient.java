package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import pruebano1.modid.network.NocheRedsSyncPayload;

/** Estado en cliente para la luna, iluminación ambiental y misión de la Noche reds. */
public final class NocheRedsClient {

    private static volatile boolean active = false;
    private static volatile int kills = 0;
    private static volatile int required = 20;
    private static volatile boolean questCompleted = false;
    private static volatile boolean everStarted = false;

    private NocheRedsClient() {
    }

    public static void applyEventPayload(NocheRedsSyncPayload payload) {
        if (payload == null) {
            return;
        }
        boolean next = payload.active();
        boolean changed = active != next;
        active = next;
        kills = payload.kills();
        required = payload.required();
        questCompleted = payload.questCompleted();
        everStarted = payload.everStarted();
        if (changed) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.gameRenderer != null && mc.gameRenderer.getLightmapTextureManager() != null) {
                mc.gameRenderer.getLightmapTextureManager().tick();
            }
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static int getKills() {
        return kills;
    }

    public static int getRequired() {
        return required;
    }

    public static boolean isQuestCompleted() {
        return questCompleted;
    }

    public static boolean isEverStarted() {
        return everStarted;
    }

    public static void reset() {
        active = false;
        kills = 0;
        required = 20;
        questCompleted = false;
        everStarted = false;
    }
}
