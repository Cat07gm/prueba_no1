package pruebano1.modid.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.NinaFubolitaEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D de GeckoLib para "La Niña Fubolita", mini-jefe de la cancha de La Cisterna.
 */
public class NinaFubolitaRenderer extends GeoEntityRenderer<NinaFubolitaEntity> {

    public NinaFubolitaRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "nina_fubolita")));
        this.withScale(0.88F);
        this.shadowRadius = 0.45F;
    }
}
