package pruebano1.modid.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ValiiUwuEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D GeckoLib para Valii Uwu (hada chibi en miniatura ~0.65 bloques).
 */
public class ValiiUwuRenderer extends GeoEntityRenderer<ValiiUwuEntity> {

    public ValiiUwuRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "valii_uwu")));
        this.withScale(0.50F);
        this.shadowRadius = 0.22F;
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            ValiiUwuEntity animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        return RenderLayer.getEntityTranslucent(texture);
    }
}
