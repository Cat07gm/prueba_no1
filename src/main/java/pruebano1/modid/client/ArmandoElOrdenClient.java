package pruebano1.modid.client;

import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.ArmandoEventSyncPayload;
import pruebano1.modid.network.ArmandoShadowEntitySyncPayload;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ArmandoElOrdenClient {

    private static volatile boolean active = false;
    private static volatile int kills = 0;
    private static volatile int required = 20;
    private static final Set<Integer> SHADOW_ENTITY_IDS = ConcurrentHashMap.newKeySet();
    @Nullable
    private static Boolean previewShadowOverride = null;

    private ArmandoElOrdenClient() {
    }

    public static void applyEventPayload(ArmandoEventSyncPayload payload) {
        if (payload == null) {
            return;
        }
        active = payload.active();
        kills = payload.kills();
        required = payload.required();
        if (!active) {
            SHADOW_ENTITY_IDS.clear();
        }
    }

    public static void applyShadowPayload(ArmandoShadowEntitySyncPayload payload) {
        if (payload == null) {
            return;
        }
        if (payload.shadow()) {
            SHADOW_ENTITY_IDS.add(payload.entityId());
        } else {
            SHADOW_ENTITY_IDS.remove(payload.entityId());
        }
    }

    public static void onEntityUnload(int entityId) {
        SHADOW_ENTITY_IDS.remove(entityId);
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

    public static boolean isShadowEntity(int entityId) {
        return SHADOW_ENTITY_IDS.contains(entityId);
    }

    public static void setPreviewShadowOverride(@Nullable Boolean override) {
        previewShadowOverride = override;
    }

    public static boolean resolveShadowForRender(int entityId) {
        return previewShadowOverride != null ? previewShadowOverride : SHADOW_ENTITY_IDS.contains(entityId);
    }

    public static void reset() {
        active = false;
        kills = 0;
        required = 20;
        SHADOW_ENTITY_IDS.clear();
        previewShadowOverride = null;
    }
}
