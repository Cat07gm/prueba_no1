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
import pruebano1.modid.entity.JoseTorresEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JoseTorresRenderer extends GeoEntityRenderer<JoseTorresEntity> {

    private static final Identifier PHASE_1_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jose_torres.png");
    private static final Identifier PHASE_2_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jhoseph_towers.png");
    private static final Identifier PHASE_1_ANTI_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jose_torres_anti.png");
    private static final Identifier PHASE_2_ANTI_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/jhoseph_towers_anti.png");
    private boolean renderingAntiOverlay = false;

    public JoseTorresRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "jose_torres")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public boolean shouldRender(JoseTorresEntity entity, Frustum frustum, double x, double y, double z) {
        if (!entity.isInSpawnCinematic()
                && !entity.isDyingCinematic()
                && !GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 104.0D, 84.0D, 64.0D)) {
            return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public Identifier getTextureLocation(JoseTorresEntity animatable) {
        if (this.renderingAntiOverlay) {
            return AntiCloneGlitchRenderHelper.GLITCH_OVERLAY_TEXTURE;
        }
        if (animatable.isAntiClone()) {
            return animatable.isPhase2() ? PHASE_2_ANTI_TEXTURE : PHASE_1_ANTI_TEXTURE;
        }
        return animatable.isPhase2() ? PHASE_2_TEXTURE : PHASE_1_TEXTURE;
    }

    @Override
    public Color getRenderColor(JoseTorresEntity animatable, float partialTick, int packedLight) {
        Color base = super.getRenderColor(animatable, partialTick, packedLight);
        return animatable.isAntiClone() ? AntiCloneGlitchRenderHelper.applyAntiCloneTint(animatable, partialTick, base) : base;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            JoseTorresEntity animatable,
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
        boolean chargingGiantIceBall = animatable.getActiveSpecialType() == JoseTorresEntity.SPECIAL_GIANT_ICE_BALL;
        model.getBone("bola_hielo_especial").ifPresent(bone -> bone.setHidden(!chargingGiantIceBall));
        if (animatable.isAntiClone()) {
            AntiCloneGlitchRenderHelper.applyPreRenderJitter(poseStack, animatable, partialTick);
        }
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            JoseTorresEntity animatable,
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
