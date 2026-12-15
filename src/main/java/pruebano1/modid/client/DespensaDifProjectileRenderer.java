package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.DespensaDifProjectileEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DespensaDifProjectileRenderer extends GeoEntityRenderer<DespensaDifProjectileEntity> {

    public DespensaDifProjectileRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "despensa_dif_projectile")));
        this.shadowRadius = 1.35F;
    }

    @Override
    public boolean shouldRender(DespensaDifProjectileEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 48.0D, 36.0D, 36.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            MatrixStack poseStack,
            DespensaDifProjectileEntity animatable,
            software.bernie.geckolib.cache.object.BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.75F, heightScale * 1.75F, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
