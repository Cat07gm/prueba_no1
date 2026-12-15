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
    private static volatile boolean hasShadowEntities = false;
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
            hasShadowEntities = false;
        }
    }

    public static void applyShadowPayload(ArmandoShadowEntitySyncPayload payload) {
        if (payload == null) {
            return;
        }
        if (payload.shadow()) {
            SHADOW_ENTITY_IDS.add(payload.entityId());
            hasShadowEntities = true;
        } else {
            SHADOW_ENTITY_IDS.remove(payload.entityId());
            hasShadowEntities = !SHADOW_ENTITY_IDS.isEmpty();
        }
    }

    public static void onEntityUnload(int entityId) {
        if (hasShadowEntities) {
            SHADOW_ENTITY_IDS.remove(entityId);
            hasShadowEntities = !SHADOW_ENTITY_IDS.isEmpty();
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

    public static boolean isShadowEntity(int entityId) {
        return hasShadowEntities && SHADOW_ENTITY_IDS.contains(entityId);
    }

    public static void setPreviewShadowOverride(@Nullable Boolean override) {
        previewShadowOverride = override;
    }

    public static boolean resolveShadowForRender(int entityId) {
        Boolean override = previewShadowOverride;
        if (override != null) {
            return override;
        }
        return hasShadowEntities && SHADOW_ENTITY_IDS.contains(entityId);
    }

    public static void reset() {
        active = false;
        kills = 0;
        required = 20;
        SHADOW_ENTITY_IDS.clear();
        hasShadowEntities = false;
        previewShadowOverride = null;
    }
}
