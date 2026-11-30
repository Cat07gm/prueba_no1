package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.TonyFase2Entity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D GeckoLib para TonyFase2 (Clientes del casino con sudadera blanca).
 */
public class TonyFase2Renderer extends GeoEntityRenderer<TonyFase2Entity> {

    private static final double MAX_RENDER_DIST_SQ = 38.0D * 38.0D;

    public TonyFase2Renderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "tony_fase2")));
        this.shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(TonyFase2Entity entity, Frustum frustum, double x, double y, double z) {
        if (entity.squaredDistanceTo(x, y, z) > MAX_RENDER_DIST_SQ) {
            return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }
}
