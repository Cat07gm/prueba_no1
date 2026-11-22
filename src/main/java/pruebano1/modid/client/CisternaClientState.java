package pruebano1.modid.client;

import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.CisternaBoundsPayload;

/**
 * Estado sincronizado en el cliente para la niebla permanente del bosque de La Cisterna
 * y la oscuridad abisal durante la Fase 2 de Dama del Abismo.
 */
public final class CisternaClientState {

    @Nullable
    private static volatile CisternaBoundsPayload bounds = null;

    private CisternaClientState() {
    }

    public static void setBounds(@Nullable CisternaBoundsPayload payload) {
        if (payload == null || !payload.hasBounds()) {
            bounds = null;
        } else {
            bounds = payload;
        }
    }

    public static void clear() {
        bounds = null;
    }

    @Nullable
    public static CisternaBoundsPayload getBounds() {
        return bounds;
    }
}
