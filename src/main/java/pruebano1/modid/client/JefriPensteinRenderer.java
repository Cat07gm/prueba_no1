package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.JefriPensteinEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JefriPensteinRenderer extends GeoEntityRenderer<JefriPensteinEntity> {

    private static final Identifier NORMAL_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jefri_penstein.png");
    private static final Identifier ANTI_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jefri_penstein_anti.png");
    private boolean renderingAntiOverlay = false;

    public JefriPensteinRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "jefri_penstein")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public boolean shouldRender(JefriPensteinEntity entity, Frustum frustum, double x, double y, double z) {
        if (!entity.isInSpawnCinematic()
                && !entity.isDyingCinematic()
                && !GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 104.0D, 84.0D, 64.0D)) {
            return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public Identifier getTextureLocation(JefriPensteinEntity animatable) {
        if (this.renderingAntiOverlay) {
            return AntiCloneGlitchRenderHelper.GLITCH_OVERLAY_TEXTURE;
        }
        return animatable.isAntiClone() ? ANTI_TEXTURE : NORMAL_TEXTURE;
    }

    @Override
    public Color getRenderColor(JefriPensteinEntity animatable, float partialTick, int packedLight) {
        Color base = super.getRenderColor(animatable, partialTick, packedLight);
        if (animatable.isDevilMode() && !animatable.isDyingCinematic()) {
            float pulse = 0.55F + 0.45F * (float) Math.sin((animatable.age + partialTick) * 0.35F);
            int gAndB = (int) (130 * pulse);
            base = Color.ofRGBA(255, gAndB, gAndB, 255);
        }
        if (animatable.isAntiClone()) {
            return AntiCloneGlitchRenderHelper.applyAntiCloneTint(animatable, partialTick, base);
        }
        return base;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            JefriPensteinEntity animatable,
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
        if (animatable.isAntiClone()) {
            AntiCloneGlitchRenderHelper.applyPreRenderJitter(poseStack, animatable, partialTick);
        }
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            JefriPensteinEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);
        if (!this.renderingAntiOverlay && animatable.isAntiClone() && animatable.isAlive() && animatable.deathTime == 0) {
            this.renderingAntiOverlay = true;
            try {
                this.reRender(
                        model, poseStack, bufferSource, animatable,
                        AntiCloneGlitchRenderHelper.OVERLAY_LAYER,
                        bufferSource.getBuffer(AntiCloneGlitchRenderHelper.OVERLAY_LAYER),
                        partialTick, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV,
                        AntiCloneGlitchRenderHelper.computeOverlayColor(animatable, partialTick)
                );
            } finally {
                this.renderingAntiOverlay = false;
            }
        }
    }
}
