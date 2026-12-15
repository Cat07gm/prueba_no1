package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.PalacioNacionalMobEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PalacioNacionalMobRenderer extends GeoEntityRenderer<PalacioNacionalMobEntity> {

    private PalacioNacionalMobRenderer(EntityRendererFactory.Context context, String modelName, float shadowRadius) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, modelName)));
        this.shadowRadius = shadowRadius;
    }

    @Override
    public boolean shouldRender(PalacioNacionalMobEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 56.0D, 42.0D, 28.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    public static PalacioNacionalMobRenderer abanderado(EntityRendererFactory.Context context) {
        return new PalacioNacionalMobRenderer(context, "palacio_abanderado", 0.5F);
    }

    public static PalacioNacionalMobRenderer servidorNacion(EntityRendererFactory.Context context) {
        return new PalacioNacionalMobRenderer(context, "palacio_servidor_nacion", 0.5F);
    }

    public static PalacioNacionalMobRenderer voceroMananera(EntityRendererFactory.Context context) {
        return new PalacioNacionalMobRenderer(context, "palacio_vocero_mananera", 0.5F);
    }

    public static PalacioNacionalMobRenderer granadero(EntityRendererFactory.Context context) {
        return new PalacioNacionalMobRenderer(context, "palacio_granadero", 0.58F);
    }
}
