package pruebano1.modid.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.NinaFutbolistaEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D de GeckoLib para las "Niñas Futbolistas" de uniforme negro y cabello amarrado
 * en la cancha de La Cisterna.
 */
public class NinaFutbolistaRenderer extends GeoEntityRenderer<NinaFutbolistaEntity> {

    public NinaFutbolistaRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "nina_futbolista")));
        this.withScale(0.88F);
        this.shadowRadius = 0.45F;
    }
}
