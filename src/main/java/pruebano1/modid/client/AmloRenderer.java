package pruebano1.modid.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AmloEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib de AMLO con cabello blanco esponjado, traje oscuro, corbata guinda
 * y la enorme caja de Despensa del DIF sobre su cabeza cuando carga su cuarto ataque especial.
 */
public class AmloRenderer extends GeoEntityRenderer<AmloEntity> {

    public AmloRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "amlo")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            AmloEntity animatable,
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
        boolean showDespensa = animatable.isShowingDespensa() && animatable.getActiveSpecial() == AmloEntity.SPECIAL_DESPENSA_DIF;
        model.getBone("despensa_dif_especial").ifPresent(bone -> bone.setHidden(!showDespensa));
    }
}
