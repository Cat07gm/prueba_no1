package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AmloAllyEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AmloAllyRenderer extends GeoEntityRenderer<AmloAllyEntity> {

    public AmloAllyRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "amlo")));
        this.shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(AmloAllyEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 44.0D, 34.0D, 26.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            AmloAllyEntity animatable,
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
        model.getBone("despensa_dif_especial").ifPresent(bone -> bone.setHidden(true));
    }
}
