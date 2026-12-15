package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DamaDelAbismoRenderer extends GeoEntityRenderer<DamaDelAbismoEntity> {

    private static final Identifier PHASE_1_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/dama_del_abismo.png"
    );
    private static final Identifier PHASE_2_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/dama_del_abismo_phase2.png"
    );
    private boolean renderingAntiOverlay = false;

    public DamaDelAbismoRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "dama_del_abismo")));
        this.shadowRadius = 0.65F;
    }

    @Override
    public boolean shouldRender(DamaDelAbismoEntity entity, Frustum frustum, double x, double y, double z) {
        if (!entity.isInSpawnCinematic()
                && !GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 104.0D, 84.0D, 64.0D)) {
            return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    private static boolean isGlowingPhase2(DamaDelAbismoEntity entity) {
        return entity.isPhase2() && !entity.isDead() && entity.getHealth() > 0.0F && entity.deathTime == 0;
    }

    @Override
    public Identifier getTextureLocation(DamaDelAbismoEntity animatable) {
        if (this.renderingAntiOverlay) {
            return AntiCloneGlitchRenderHelper.GLITCH_OVERLAY_TEXTURE;
        }
        return (isGlowingPhase2(animatable) || animatable.isAntiClone()) ? PHASE_2_TEXTURE : PHASE_1_TEXTURE;
    }

    @Override
    protected int getBlockLight(DamaDelAbismoEntity entity, BlockPos pos) {
        if (isGlowingPhase2(entity)
                || (entity.isAlive() && entity.deathTime == 0 && entity.getActiveSpecial() != DamaDelAbismoEntity.SPECIAL_NONE)) {
            return 15;
        }
        return super.getBlockLight(entity, pos);
    }

    @Override
    protected int getSkyLight(DamaDelAbismoEntity entity, BlockPos pos) {
        if (isGlowingPhase2(entity)
                || (entity.isAlive() && entity.deathTime == 0 && entity.getActiveSpecial() != DamaDelAbismoEntity.SPECIAL_NONE)) {
            return 15;
        }
        return super.getSkyLight(entity, pos);
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            DamaDelAbismoEntity animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        return RenderLayer.getEntityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(DamaDelAbismoEntity animatable, float partialTick, int packedLight) {
        Color base;
        if (isGlowingPhase2(animatable)) {
            float time = animatable.age > 0
                    ? (animatable.age + partialTick)
                    : (System.currentTimeMillis() % 100000L) / 50.0F;
            float pulse = 0.82F + 0.18F * MathHelper.sin(time * 0.32F);
            int r = Math.round(135.0F * pulse);
            int g = Math.min(255, Math.round(215.0F + 35.0F * pulse));
            base = Color.ofRGBA(r, g, 255, 255);
        } else {
            base = super.getRenderColor(animatable, partialTick, packedLight);
        }
        return animatable.isAntiClone() ? AntiCloneGlitchRenderHelper.applyAntiCloneTint(animatable, partialTick, base) : base;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            DamaDelAbismoEntity animatable,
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
        if (!animatable.isDormant()
                && !animatable.isInSpawnCinematic()
                && animatable.getActiveSpecial() == DamaDelAbismoEntity.SPECIAL_NONE) {
            model.getBone("head").ifPresent(head -> {
                float headYaw = MathHelper.lerpAngleDegrees(partialTick, animatable.prevHeadYaw, animatable.headYaw);
                float bodyYaw = MathHelper.lerpAngleDegrees(partialTick, animatable.prevBodyYaw, animatable.bodyYaw);
                float pitch = MathHelper.lerp(partialTick, animatable.prevPitch, animatable.getPitch());
                float netYaw = MathHelper.clamp(MathHelper.wrapDegrees(headYaw - bodyYaw), -42.0F, 42.0F);
                head.setRotY((float) Math.toRadians(-netYaw));
                head.setRotX((float) Math.toRadians(MathHelper.clamp(-pitch, -32.0F, 32.0F)));
            });
        }
        if (animatable.isAntiClone()) {
            AntiCloneGlitchRenderHelper.applyPreRenderJitter(poseStack, animatable, partialTick);
        }
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            DamaDelAbismoEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);

        if (isGlowingPhase2(animatable)) {
            RenderLayer emissiveLayer = RenderLayer.getEntityTranslucentEmissive(PHASE_2_TEXTURE);
            this.reRender(
                    model,
                    poseStack,
                    bufferSource,
                    animatable,
                    emissiveLayer,
                    bufferSource.getBuffer(emissiveLayer),
                    partialTick,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    OverlayTexture.DEFAULT_UV,
                    renderColor
            );
        } else if (!this.renderingAntiOverlay
                && !animatable.isAntiClone()
                && animatable.isAlive()
                && animatable.deathTime == 0
                && animatable.getActiveSpecial() != DamaDelAbismoEntity.SPECIAL_NONE) {
            float time = animatable.age + partialTick;
            float pulse = 0.5F + 0.5F * MathHelper.sin(time * 0.35F);
            int alpha = Math.round(70.0F + 45.0F * pulse);
            RenderLayer emissiveLayer = RenderLayer.getEntityTranslucentEmissive(PHASE_1_TEXTURE, false);
            int tint = Color.ofRGBA(90, 225, 255, alpha).argbInt();
            this.reRender(
                    model,
                    poseStack,
                    bufferSource,
                    animatable,
                    emissiveLayer,
                    bufferSource.getBuffer(emissiveLayer),
                    partialTick,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    OverlayTexture.DEFAULT_UV,
                    tint
            );
        }

        if (!this.renderingAntiOverlay && animatable.isAntiClone() && animatable.isAlive() && animatable.deathTime == 0) {
            this.renderingAntiOverlay = true;
            try {
                this.reRender(
                        model,
                        poseStack,
                        bufferSource,
                        animatable,
                        AntiCloneGlitchRenderHelper.OVERLAY_LAYER,
                        bufferSource.getBuffer(AntiCloneGlitchRenderHelper.OVERLAY_LAYER),
                        partialTick,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE,
                        OverlayTexture.DEFAULT_UV,
                        AntiCloneGlitchRenderHelper.computeOverlayColor(animatable, partialTick)
                );
            } finally {
                this.renderingAntiOverlay = false;
            }
        }
    }
}
