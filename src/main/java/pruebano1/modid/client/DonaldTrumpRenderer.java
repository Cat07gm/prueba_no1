package pruebano1.modid.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.DonaldTrumpEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib de Donald Trump con su traje azul y corbata roja en 3D.
 */
public class DonaldTrumpRenderer extends GeoEntityRenderer<DonaldTrumpEntity> {

    public DonaldTrumpRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "donald_trump")));
        this.shadowRadius = 0.55F;
    }
}
