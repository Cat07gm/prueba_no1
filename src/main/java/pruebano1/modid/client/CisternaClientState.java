package pruebano1.modid.client;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.network.CisternaBoundsPayload;

/**
 * Estado sincronizado en el cliente para la niebla permanente del bosque de La Cisterna
 * y la oscuridad abisal durante la Fase 2 de Debani.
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

    /**
     * Devuelve true cuando la entidad se encuentra afectada por el apagón de Fase 2 de Debani.
     */
    public static boolean isPhase2BlackoutAffecting(@Nullable Entity entity) {
        if (entity == null || entity.getWorld() == null) {
            return false;
        }
        World world = entity.getWorld();
        if (ActiveBossTracker.findFirstClient(
                world,
                DamaDelAbismoEntity.class,
                entity,
                65.0D,
                d -> d.isAlive() && d.isPhase2()
        ) != null) {
            return true;
        }
        CisternaBoundsPayload current = bounds;
        if (current != null && current.hasBounds() && current.phase2Darkness()
                && world.getRegistryKey() == World.OVERWORLD
                && entity.getY() <= current.baseY() + 2.0D) {
            double dx = entity.getX() - (current.centerX() + 0.5D);
            double dz = entity.getZ() - (current.centerZ() + 0.5D);
            return (dx * dx + dz * dz) <= 52.0D * 52.0D;
        }
        return false;
    }
}
