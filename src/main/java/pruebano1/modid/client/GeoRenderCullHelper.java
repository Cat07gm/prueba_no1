package pruebano1.modid.client;

import net.minecraft.entity.Entity;

/**
 * Helper ligero de culling por distancia horizontal/total y altura vertical
 * para evitar animar y renderizar modelos 3D GeckoLib lejanos o de otros pisos.
 */
public final class GeoRenderCullHelper {

    private GeoRenderCullHelper() {
    }

    public static boolean isWithinDistance(
            Entity entity,
            double camX,
            double camY,
            double camZ,
            double normalMaxDist,
            double perfMaxDist,
            double maxVerticalDelta
    ) {
        if (entity == null) {
            return false;
        }
        if (Math.abs(entity.getY() - camY) > maxVerticalDelta) {
            return false;
        }
        double maxDist = PerformancePresetManager.isPresetActive() ? perfMaxDist : normalMaxDist;
        return entity.squaredDistanceTo(camX, camY, camZ) <= maxDist * maxDist;
    }
}
