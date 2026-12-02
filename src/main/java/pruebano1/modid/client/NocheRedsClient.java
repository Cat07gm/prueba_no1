package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import pruebano1.modid.network.NocheRedsSyncPayload;

/** Estado en cliente para la luna e iluminación ambiental de la Noche reds. */
public final class NocheRedsClient {

    private static volatile boolean active = false;

    private NocheRedsClient() {
    }

    public static void applyEventPayload(NocheRedsSyncPayload payload) {
        boolean next = payload != null && payload.active();
        if (active != next) {
            active = next;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.gameRenderer != null && mc.gameRenderer.getLightmapTextureManager() != null) {
                mc.gameRenderer.getLightmapTextureManager().tick();
            }
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
    }
}
