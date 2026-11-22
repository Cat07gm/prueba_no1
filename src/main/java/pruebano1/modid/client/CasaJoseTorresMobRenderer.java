package pruebano1.modid.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib para los 4 integrantes hostiles de La Casa de José Torres.
 */
public class CasaJoseTorresMobRenderer extends GeoEntityRenderer<CasaJoseTorresMobEntity> {

    private CasaJoseTorresMobRenderer(EntityRendererFactory.Context context, String modelName) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, modelName)));
        this.shadowRadius = 0.5F;
    }

    public static CasaJoseTorresMobRenderer gusgri(EntityRendererFactory.Context context) {
        return new CasaJoseTorresMobRenderer(context, "gusgri");
    }

    public static CasaJoseTorresMobRenderer tiaKari(EntityRendererFactory.Context context) {
        return new CasaJoseTorresMobRenderer(context, "tia_kari");
    }

    public static CasaJoseTorresMobRenderer carlita(EntityRendererFactory.Context context) {
        return new CasaJoseTorresMobRenderer(context, "carlita");
    }

    public static CasaJoseTorresMobRenderer grupoFirme(EntityRendererFactory.Context context) {
        return new CasaJoseTorresMobRenderer(context, "grupo_firme");
    }
}
