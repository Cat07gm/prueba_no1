package pruebano1.modid.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.PibbleEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D GeckoLib para Pibble (escala pequeña tipo hada ~0.65 bloques).
 */
public class PibbleRenderer extends GeoEntityRenderer<PibbleEntity> {

    public PibbleRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "pibble")));
        this.withScale(0.24F);
        this.shadowRadius = 0.24F;
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            PibbleEntity animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        return RenderLayer.getEntityCutoutNoCull(texture);
    }
}
