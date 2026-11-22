package pruebano1.modid.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib de Claudia Sheinbaum con su vestido blanco bordado, banda presidencial tricolor
 * y los huesos de utilería para la Carpeta de Investigación gigante y de mano.
 */
public class ClaudiaSheinbaumRenderer extends GeoEntityRenderer<ClaudiaSheinbaumEntity> {

    public ClaudiaSheinbaumRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "claudia_sheinbaum")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            ClaudiaSheinbaumEntity animatable,
            BakedGeoModel model,
            @Nullable VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColor);
        boolean showGiantCarpeta = animatable.isShowingGiantCarpeta()
                && animatable.getActiveSpecial() == ClaudiaSheinbaumEntity.SPECIAL_FUTBOL_CARPETA;
        boolean showHandCarpeta = animatable.isShowingHandCarpeta()
                && animatable.getActiveSpecial() == ClaudiaSheinbaumEntity.SPECIAL_ABRIR_CARPETA;

        model.getBone("carpeta_gigante_espalda").ifPresent(bone -> bone.setHidden(!showGiantCarpeta));
        model.getBone("carpeta_manos").ifPresent(bone -> bone.setHidden(!showHandCarpeta));
    }
}
