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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AntiLonTerryEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Componente de renderizado en cliente. */
public class AntiLonTerryRenderer extends GeoEntityRenderer<AntiLonTerryEntity> {

    private static final Identifier CLEAN_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry.png"
    );
    private static final Identifier GLOW_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_glow.png"
    );
    private static final Identifier PHASE3_CLEAN_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_phase3.png"
    );
    private static final Identifier PHASE3_GLOW_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_phase3_glow.png"
    );
    private static final Identifier CORRUPTED_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_corrupted.png"
    );
    private static final Identifier GLITCH_OVERLAY_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_glitch_overlay.png"
    );
    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final Identifier REYNOSA_BADGE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/gui/reynosa_title_badge.png"
    );

    private static final int PASS_MAIN = 0;
    private static final int PASS_GLOW = 1;
    private static final int PASS_OVERLAY = 2;
    private static final int PASS_GHOST_CYAN = 3;
    private static final int PASS_GHOST_PURPLE = 4;
    private static final int PASS_ECHO_A = 5;
    private static final int PASS_ECHO_B = 6;

    private int currentPass = PASS_MAIN;

    public AntiLonTerryRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry")));
        this.shadowRadius = 0.45F;
    }

    private static boolean hasPhase3FormVisuals(AntiLonTerryEntity entity) {
        if (entity.getPhase() < 3) {
            return false;
        }
        if (entity.getCinematicScene() == AntiLonTerryEntity.SCENE_PHASE3_ASCENSION) {
            return entity.getCinematicTick() >= 275;
        }
        return true;
    }

    private static boolean shouldShowPhase3TitleBadge(AntiLonTerryEntity entity) {
        if (entity.getPhase() < 3) {
            return false;
        }
        if (entity.isClientPreview()) {
            return true;
        }
        int scene = entity.getCinematicScene();
        if (scene == AntiLonTerryEntity.SCENE_PHASE3_ASCENSION) {
            return entity.getCinematicTick() >= 225;
        }
        if (scene == AntiLonTerryEntity.SCENE_FINAL_DEFEAT) {
            return entity.getCinematicTick() < 345;
        }
        return true;
    }

    @Override
    public boolean shouldRender(AntiLonTerryEntity entity, Frustum frustum, double x, double y, double z) {
        if (!entity.isClientPreview()
                && !entity.isDisintegrating()
                && (entity.isVanished()
                || (entity.getPhase() >= 3 && entity.getPhase3Side() >= 0 && !entity.isRenderingCenterPhase3Ascension()))) {
            this.shadowRadius = 0.0F;
            return false;
        }
        if ((entity.isDisintegrating() || entity.getPhase() >= 2 || entity.isGlitching() || entity.isInAnyCinematic())
                && frustum.isVisible(entity.getBoundingBox().expand(6.0D))) {
            return true;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public Identifier getTextureLocation(AntiLonTerryEntity animatable) {
        boolean p3Visuals = hasPhase3FormVisuals(animatable);
        Identifier baseClean = p3Visuals ? PHASE3_CLEAN_TEXTURE : CLEAN_TEXTURE;
        Identifier baseGlow = p3Visuals ? PHASE3_GLOW_TEXTURE : GLOW_TEXTURE;
        return switch (this.currentPass) {
            case PASS_GLOW -> baseGlow;
            case PASS_OVERLAY -> GLITCH_OVERLAY_TEXTURE;
            case PASS_GHOST_CYAN, PASS_GHOST_PURPLE, PASS_ECHO_A, PASS_ECHO_B -> baseClean;
            default -> {
                if (isCorruptedFlashFrame(animatable, this.partialTick)) {
                    yield CORRUPTED_TEXTURE;
                }
                yield baseClean;
            }
        };
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            AntiLonTerryEntity animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        if (this.currentPass == PASS_MAIN
                && (animatable.isDisintegrating()
                || (animatable.isGlitching() && animatable.getGlitchType() == AntiLonTerryEntity.GLITCH_TYPE_PHANTOM_ECHO))) {
            return RenderLayer.getEntityTranslucent(texture);
        }
        return RenderLayer.getEntityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(AntiLonTerryEntity animatable, float partialTick, int packedLight) {
        if (this.currentPass == PASS_MAIN && animatable.isDisintegrating()) {
            float prog = MathHelper.clamp((animatable.getDisintegrationTicks() + partialTick) / (float) AntiLonTerryEntity.DISINTEGRATION_DURATION_TICKS, 0.0F, 1.0F);
            int alpha = Math.max(16, Math.round(255.0F * (1.0F - prog * 0.92F)));
            return (animatable.age & 2) == 0
                    ? Color.ofRGBA(90, 255, 255, alpha)
                    : Color.ofRGBA(225, 110, 255, alpha);
        }
        if (this.currentPass == PASS_MAIN && animatable.isGlitching()) {
            int type = animatable.getGlitchType();
            int subFrame = computeSubFrame(animatable, partialTick);
            int seed = animatable.getGlitchSeed();
            if (type == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT) {
                int roll = Math.floorMod(glitchHash(seed, subFrame, 22), 5);
                return switch (roll) {
                    case 0 -> Color.ofRGBA(120, 255, 255, 255);
                    case 1 -> Color.ofRGBA(240, 125, 255, 255);
                    case 2 -> Color.WHITE;
                    default -> Color.ofRGBA(215, 235, 255, 255);
                };
            }
            if (type == AntiLonTerryEntity.GLITCH_TYPE_PHANTOM_ECHO) {
                int alpha = (subFrame & 1) == 0 ? 115 : 225;
                if ((subFrame % 3) == 0) {
                    return Color.ofRGBA(175, 245, 255, alpha);
                }
                return Color.ofRGBA(230, 185, 255, alpha);
            }
            if (type == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE && (glitchHash(seed, subFrame, 41) & 3) == 0) {
                return Color.ofRGBA(190, 250, 255, 255);
            }
        }
        return super.getRenderColor(animatable, partialTick, packedLight);
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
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
        this.shadowRadius = animatable.isDisintegrating() ? 0.0F : 0.45F * animatable.getScale();

        if (animatable.isDisintegrating() && (this.currentPass == PASS_MAIN || this.currentPass == PASS_GLOW || this.currentPass == PASS_OVERLAY)) {
            int subFrame = computeSubFrame(animatable, partialTick);
            float intensity = 0.08F + 0.16F * MathHelper.clamp(animatable.getDisintegrationTicks() / 80.0F, 0.0F, 1.0F);
            float jx = signedUnit(animatable.getId() * 19 + 7, subFrame, 3) * intensity * Math.max(1.0F, animatable.getScale());
            float jy = signedUnit(animatable.getId() * 11 + 5, subFrame, 9) * (intensity * 0.5F);
            poseStack.translate(jx, jy, 0.0F);
        }

        if (!animatable.isGlitching()) {
            return;
        }

        int type = animatable.getGlitchType();
        int subFrame = computeSubFrame(animatable, partialTick);
        int seed = animatable.getGlitchSeed();
        float entityScale = Math.max(1.0F, animatable.getScale());

        if (this.currentPass == PASS_MAIN || this.currentPass == PASS_GLOW || this.currentPass == PASS_OVERLAY) {
            if (type == AntiLonTerryEntity.GLITCH_TYPE_CHROMATIC_SPLIT) {
                float jitterX = signedUnit(seed, subFrame, 1) * 0.06F * entityScale;
                poseStack.translate(jitterX, 0.0F, 0.0F);
            } else if (type == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT) {
                float stretchY = (subFrame & 1) == 0 ? 1.15F : 0.88F;
                float squashXZ = 1.0F / MathHelper.sqrt(stretchY);
                float scanJitterX = signedUnit(seed, subFrame, 21) * 0.045F * entityScale;
                poseStack.translate(scanJitterX, 0.0F, 0.0F);
                poseStack.scale(squashXZ, stretchY, squashXZ);
            }
        }
    }

    @Override
    public void renderRecursively(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            GeoBone bone,
            RenderLayer renderType,
            VertexConsumerProvider bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        if (!animatable.isGlitching()) {
            super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColor);
            return;
        }

        int type = animatable.getGlitchType();
        int subFrame = computeSubFrame(animatable, partialTick);
        int seed = animatable.getGlitchSeed();
        String name = bone.getName();

        poseStack.push();
        applyBoneGlitchTransform(poseStack, bone, name, type, this.currentPass, subFrame, seed);
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColor);
        poseStack.pop();
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);

        if (animatable.isAlive() && animatable.deathTime == 0) {
            boolean glitching = animatable.isGlitching();
            int type = glitching ? animatable.getGlitchType() : AntiLonTerryEntity.GLITCH_NONE;
            int subFrame = glitching ? computeSubFrame(animatable, partialTick) : 0;
            int seed = glitching ? animatable.getGlitchSeed() : 0;
            float scale = Math.max(1.0F, animatable.getScale());
            boolean corruptedFrame = isCorruptedFlashFrame(animatable, partialTick);

            try {
                // Capa emisiva principal (o resplandor corrupto durante inversión)
                this.currentPass = PASS_GLOW;
                Identifier baseGlow = animatable.getPhase() >= 3 ? PHASE3_GLOW_TEXTURE : GLOW_TEXTURE;
                Identifier glowTex = corruptedFrame ? CORRUPTED_TEXTURE : baseGlow;
                RenderLayer emissiveLayer = RenderLayer.getEntityTranslucentEmissive(glowTex);
                int glowColor = corruptedFrame ? Color.ofRGBA(230, 250, 255, 220).argbInt() : renderColor;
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
                        glowColor
                );

                // Aura de sobrecarga para Fase 3
                if (hasPhase3FormVisuals(animatable) && !corruptedFrame) {
                    this.currentPass = PASS_OVERLAY;
                    RenderLayer overlayLayer = RenderLayer.getEntityTranslucentEmissive(GLITCH_OVERLAY_TEXTURE);
                    int pulseA = 140 + Math.round(95.0F * Math.abs(MathHelper.sin((animatable.age + partialTick) * 0.14F)));
                    this.reRender(
                            model,
                            poseStack,
                            bufferSource,
                            animatable,
                            overlayLayer,
                            bufferSource.getBuffer(overlayLayer),
                            partialTick,
                            LightmapTextureManager.MAX_LIGHT_COORDINATE,
                            OverlayTexture.DEFAULT_UV,
                            Color.ofRGBA(9, 254, 246, pulseA).argbInt()
                    );
                }

                if (glitching || animatable.isDisintegrating()) {
                    int useType = glitching ? type : ((animatable.age & 4) == 0
                            ? AntiLonTerryEntity.GLITCH_TYPE_CHROMATIC_SPLIT
                            : AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE);
                    int useSeed = glitching ? seed : (animatable.getId() * 31 + animatable.age * 17);
                    renderActiveGlitchPasses(poseStack, animatable, model, bufferSource, partialTick, useType, subFrame, useSeed, scale);
                }
            } finally {
                this.currentPass = PASS_MAIN;
            }
        }

        if (animatable.isAlive()
                && shouldShowPhase3TitleBadge(animatable)
                && (!animatable.isDisintegrating() || animatable.getDisintegrationTicks() < Math.max(68, AntiLonTerryEntity.DISINTEGRATION_DURATION_TICKS - 18))) {
            renderReynosaTitleBadge(poseStack, animatable, bufferSource, partialTick);
        }
    }

    @Override
    public void doPostRenderCleanup() {
        this.currentPass = PASS_MAIN;
        super.doPostRenderCleanup();
    }

    private void renderActiveGlitchPasses(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            float partialTick,
            int type,
            int subFrame,
            int seed,
            float scale
    ) {
        // Destello puntual de scanlines sobre la textura y capas infladas
        if (type == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT
                || type == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE) {
            this.currentPass = PASS_OVERLAY;
            RenderLayer overlayLayer = RenderLayer.getEntityTranslucentEmissive(GLITCH_OVERLAY_TEXTURE);
            this.reRender(
                    model,
                    poseStack,
                    bufferSource,
                    animatable,
                    overlayLayer,
                    bufferSource.getBuffer(overlayLayer),
                    partialTick,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    OverlayTexture.DEFAULT_UV,
                    Color.ofRGBA(255, 255, 255, 235).argbInt()
            );
        }

        if (type == AntiLonTerryEntity.GLITCH_TYPE_CHROMATIC_SPLIT) {
            float splitX = (0.20F + Math.abs(signedUnit(seed, subFrame, 2)) * 0.26F) * scale;
            float splitZ = signedUnit(seed, subFrame, 3) * 0.08F * scale;

            renderClonePass(
                    poseStack, animatable, model, bufferSource, partialTick,
                    PASS_GHOST_CYAN, -splitX, 0.0F, splitZ, 0.0F,
                    Color.ofRGBA(0, 245, 255, 165).argbInt()
            );
            renderClonePass(
                    poseStack, animatable, model, bufferSource, partialTick,
                    PASS_GHOST_PURPLE, splitX, 0.0F, -splitZ, 0.0F,
                    Color.ofRGBA(205, 25, 255, 165).argbInt()
            );
        } else if (type == AntiLonTerryEntity.GLITCH_TYPE_SLICE_SHEAR) {
            renderScanlineTearBars(poseStack, animatable, bufferSource, subFrame, seed, scale);
        } else if (type == AntiLonTerryEntity.GLITCH_TYPE_PHANTOM_ECHO) {
            float angleA = signedUnit(seed, subFrame, 30) * (float) Math.PI;
            float distA = (0.44F + Math.abs(signedUnit(seed, subFrame, 31)) * 0.36F) * scale;
            float offYA = (0.04F + Math.abs(signedUnit(seed, subFrame, 32)) * 0.18F) * scale;
            float yawA = signedUnit(seed, subFrame, 33) * 15.0F;
            renderClonePass(
                    poseStack, animatable, model, bufferSource, partialTick,
                    PASS_ECHO_A,
                    MathHelper.cos(angleA) * distA, offYA, MathHelper.sin(angleA) * distA,
                    yawA,
                    Color.ofRGBA(0, 245, 255, 145).argbInt()
            );

            float angleB = angleA + 2.25F + signedUnit(seed, subFrame, 34) * 0.65F;
            float distB = (0.42F + Math.abs(signedUnit(seed, subFrame, 35)) * 0.38F) * scale;
            float offYB = (0.03F + Math.abs(signedUnit(seed, subFrame, 36)) * 0.16F) * scale;
            float yawB = -yawA * 0.9F;
            renderClonePass(
                    poseStack, animatable, model, bufferSource, partialTick,
                    PASS_ECHO_B,
                    MathHelper.cos(angleB) * distB, offYB, MathHelper.sin(angleB) * distB,
                    yawB,
                    Color.ofRGBA(185, 35, 255, 135).argbInt()
            );
        } else if (type == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE) {
            renderVoxelFragmentShards(poseStack, animatable, bufferSource, subFrame, seed, scale);
        }
    }

    private void renderClonePass(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            float partialTick,
            int pass,
            float offX,
            float offY,
            float offZ,
            float extraYawDeg,
            int colorArgb
    ) {
        this.currentPass = pass;
        RenderLayer ghostLayer = RenderLayer.getEntityTranslucentEmissive(CLEAN_TEXTURE);
        poseStack.push();
        poseStack.translate(offX, offY, offZ);
        if (Math.abs(extraYawDeg) > 0.01F) {
            poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(extraYawDeg));
        }
        this.reRender(
                model,
                poseStack,
                bufferSource,
                animatable,
                ghostLayer,
                bufferSource.getBuffer(ghostLayer),
                partialTick,
                LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV,
                colorArgb
        );
        poseStack.pop();
    }

    private static void applyBoneGlitchTransform(
            MatrixStack poseStack,
            GeoBone bone,
            String boneName,
            int type,
            int pass,
            int subFrame,
            int seed
    ) {
        if (type == AntiLonTerryEntity.GLITCH_TYPE_CHROMATIC_SPLIT) {
            if (pass == PASS_GHOST_CYAN || pass == PASS_GHOST_PURPLE) {
                float dir = (pass == PASS_GHOST_CYAN) ? -1.0F : 1.0F;
                if ("head".equals(boneName)) {
                    poseStack.translate(dir * 0.08F, 0.0F, 0.0F);
                } else if ("right_arm".equals(boneName) || "left_arm".equals(boneName)) {
                    poseStack.translate(dir * 0.06F, signedUnit(seed, subFrame, 5) * 0.03F, 0.0F);
                }
            }
            return;
        }

        if (type == AntiLonTerryEntity.GLITCH_TYPE_SLICE_SHEAR) {
            switch (boneName) {
                case "head" -> poseStack.translate(
                        signedUnit(seed, subFrame, 10) * 0.30F,
                        signedUnit(seed, subFrame, 16) * 0.04F,
                        signedUnit(seed, subFrame, 17) * 0.08F
                );
                case "body" -> poseStack.translate(
                        -signedUnit(seed, subFrame, 10) * 0.16F,
                        0.0F,
                        signedUnit(seed, subFrame, 11) * 0.09F
                );
                case "right_arm" -> poseStack.translate(
                        signedUnit(seed, subFrame, 12) * 0.24F,
                        signedUnit(seed, subFrame, 13) * 0.14F,
                        0.0F
                );
                case "left_arm" -> poseStack.translate(
                        signedUnit(seed, subFrame, 14) * 0.24F,
                        signedUnit(seed, subFrame, 15) * 0.14F,
                        0.0F
                );
                case "right_leg" -> poseStack.translate(((subFrame & 1) == 0 ? 1.0F : -1.0F) * 0.16F, 0.0F, 0.0F);
                case "left_leg" -> poseStack.translate(((subFrame & 1) == 0 ? -1.0F : 1.0F) * 0.16F, 0.0F, 0.0F);
                default -> {
                }
            }
            return;
        }

        if (type == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE) {
            if ("head".equals(boneName)) {
                float rollDeg = signedUnit(seed, subFrame, 42) * 26.0F;
                float yawDeg = signedUnit(seed, subFrame, 43) * 22.0F;
                float pitchDeg = signedUnit(seed, subFrame, 44) * 14.0F;
                rotateAroundBonePivot(poseStack, bone, pitchDeg, yawDeg, rollDeg);
            } else if ("right_arm".equals(boneName)) {
                float pitchDeg = signedUnit(seed, subFrame, 45) * 28.0F;
                float rollDeg = signedUnit(seed, subFrame, 46) * 22.0F;
                rotateAroundBonePivot(poseStack, bone, pitchDeg, 0.0F, rollDeg);
                poseStack.translate(signedUnit(seed, subFrame, 47) * 0.08F, 0.0F, 0.0F);
            } else if ("left_arm".equals(boneName)) {
                float pitchDeg = signedUnit(seed, subFrame, 48) * 28.0F;
                float rollDeg = signedUnit(seed, subFrame, 49) * 22.0F;
                rotateAroundBonePivot(poseStack, bone, pitchDeg, 0.0F, rollDeg);
                poseStack.translate(signedUnit(seed, subFrame, 50) * 0.08F, 0.0F, 0.0F);
            } else if ("body".equals(boneName)) {
                poseStack.translate(
                        signedUnit(seed, subFrame, 51) * 0.07F,
                        0.0F,
                        signedUnit(seed, subFrame, 52) * 0.07F
                );
            }
        }
    }

    private static void rotateAroundBonePivot(
            MatrixStack poseStack,
            GeoBone bone,
            float pitchDeg,
            float yawDeg,
            float rollDeg
    ) {
        float px = bone.getPivotX() / 16.0F;
        float py = bone.getPivotY() / 16.0F;
        float pz = bone.getPivotZ() / 16.0F;
        poseStack.translate(px, py, pz);
        poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rollDeg));
        poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));
        poseStack.translate(-px, -py, -pz);
    }

    private static void renderScanlineTearBars(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            VertexConsumerProvider bufferSource,
            int subFrame,
            int seed,
            float scale
    ) {
        VertexConsumer vc = bufferSource.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE));
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        float height = Math.max(1.8F, animatable.getHeight());

        poseStack.push();
        poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-animatable.bodyYaw));
        MatrixStack.Entry entry = poseStack.peek();

        for (int i = 0; i < 6; i++) {
            float barY = height * (0.08F + (i / 6.0F) * 0.88F) + signedUnit(seed, subFrame, 60 + i) * 0.04F * scale;
            float halfW = (0.34F + Math.abs(signedUnit(seed, subFrame, 70 + i)) * 0.34F) * scale;
            float halfH = (0.018F + Math.abs(signedUnit(seed, subFrame, 80 + i)) * 0.025F) * scale;
            float halfD = (0.16F + Math.abs(signedUnit(seed, subFrame, 90 + i)) * 0.14F) * scale;
            float offX = signedUnit(seed, subFrame, 100 + i) * 0.42F * scale;
            float offZ = signedUnit(seed, subFrame, 110 + i) * 0.24F * scale;

            int colorChoice = Math.floorMod(glitchHash(seed, subFrame, 120 + i), 4);
            int r;
            int g;
            int b;
            switch (colorChoice) {
                case 0 -> { r = 0; g = 245; b = 255; }
                case 1 -> { r = 212; g = 0; b = 255; }
                case 2 -> { r = 255; g = 255; b = 255; }
                default -> { r = 7; g = 3; b = 16; }
            }

            drawSolidBox(
                    entry, vc, fullLight,
                    offX - halfW, barY - halfH, offZ - halfD,
                    offX + halfW, barY + halfH, offZ + halfD,
                    r, g, b
            );
        }
        poseStack.pop();
    }

    private static void renderVoxelFragmentShards(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            VertexConsumerProvider bufferSource,
            int subFrame,
            int seed,
            float scale
    ) {
        VertexConsumer vc = bufferSource.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE));
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        float height = Math.max(1.8F, animatable.getHeight());

        poseStack.push();
        MatrixStack.Entry entry = poseStack.peek();

        for (int i = 0; i < 10; i++) {
            float angle = signedUnit(seed, subFrame, 140 + i) * (float) Math.PI;
            float radius = (0.38F + Math.abs(signedUnit(seed, subFrame, 160 + i)) * 0.62F) * scale;
            float cx = MathHelper.cos(angle) * radius;
            float cz = MathHelper.sin(angle) * radius;
            float cy = height * (0.10F + Math.abs(signedUnit(seed, subFrame, 180 + i)) * 0.88F);
            float sx = (0.045F + Math.abs(signedUnit(seed, subFrame, 200 + i)) * 0.085F) * scale;
            float sy = (0.045F + Math.abs(signedUnit(seed, subFrame, 220 + i)) * 0.075F) * scale;
            float sz = (0.045F + Math.abs(signedUnit(seed, subFrame, 240 + i)) * 0.085F) * scale;

            int colorChoice = Math.floorMod(glitchHash(seed, subFrame, 260 + i), 4);
            int r;
            int g;
            int b;
            switch (colorChoice) {
                case 0 -> { r = 0; g = 245; b = 255; }
                case 1 -> { r = 162; g = 20; b = 248; }
                case 2 -> { r = 255; g = 255; b = 255; }
                default -> { r = 7; g = 3; b = 16; }
            }

            drawSolidBox(
                    entry, vc, fullLight,
                    cx - sx, cy - sy, cz - sz,
                    cx + sx, cy + sy, cz + sz,
                    r, g, b
            );
        }
        poseStack.pop();
    }

    private static boolean isCorruptedFlashFrame(AntiLonTerryEntity animatable, float partialTick) {
        if (!animatable.isGlitching()) {
            return false;
        }
        int type = animatable.getGlitchType();
        int subFrame = computeSubFrame(animatable, partialTick);
        int seed = animatable.getGlitchSeed();
        if (type == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT) {
            return (glitchHash(seed, subFrame, 20) & 3) != 0;
        }
        if (type == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE) {
            return (glitchHash(seed, subFrame, 40) & 3) == 0;
        }
        return false;
    }

    private static int computeSubFrame(AntiLonTerryEntity animatable, float partialTick) {
        return (int) Math.floor((animatable.age + partialTick) * 2.5F);
    }

    private static int glitchHash(int seed, int subFrame, int salt) {
        int h = (seed * 0x9E3779B9) ^ (subFrame * 0x85EBCA6B) ^ (salt * 0xC2B2AE35);
        h ^= (h >>> 16);
        h *= 0x7FEB352D;
        h ^= (h >>> 15);
        h *= 0x846CA68B;
        h ^= (h >>> 16);
        return h;
    }

    private static float signedUnit(int seed, int subFrame, int salt) {
        int bits = glitchHash(seed, subFrame, salt) & 0xFFFF;
        return (bits / 32767.5F) - 1.0F;
    }

    private static void drawSolidBox(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b
    ) {
        drawSolidQuad(entry, vc, light, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, 0.0F, 1.0F, 0.0F, r, g, b);
        drawSolidQuad(entry, vc, light, minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, 0.0F, -1.0F, 0.0F, r, g, b);
        drawSolidQuad(entry, vc, light, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0.0F, 0.0F, 1.0F, r, g, b);
        drawSolidQuad(entry, vc, light, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0.0F, 0.0F, -1.0F, r, g, b);
        drawSolidQuad(entry, vc, light, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1.0F, 0.0F, 0.0F, r, g, b);
        drawSolidQuad(entry, vc, light, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1.0F, 0.0F, 0.0F, r, g, b);
    }

    private static void drawSolidQuad(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float nx, float ny, float nz,
            int r, int g, int b
    ) {
        vc.vertex(entry, x1, y1, z1).color(r, g, b, 255).texture(0.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x2, y2, z2).color(r, g, b, 255).texture(0.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x3, y3, z3).color(r, g, b, 255).texture(1.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x4, y4, z4).color(r, g, b, 255).texture(1.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
    }

    private void renderReynosaTitleBadge(
            MatrixStack poseStack,
            AntiLonTerryEntity animatable,
            VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        boolean preview = animatable.isClientPreview();
        int scene = animatable.getCinematicScene();
        float popScale;
        if (preview || scene == AntiLonTerryEntity.SCENE_FINAL_DEFEAT) {
            popScale = 1.0F;
        } else if (scene == AntiLonTerryEntity.SCENE_PHASE3_ASCENSION) {
            float raw = MathHelper.clamp((animatable.getCinematicTick() + partialTick - 225.0F) / 18.0F, 0.0F, 1.0F);
            popScale = 1.0F - (1.0F - raw) * (1.0F - raw) * (1.0F - raw);
            if (popScale <= 0.02F) {
                return;
            }
        } else if (animatable.age > 20 && animatable.getPhase3Ticks() == 0) {
            popScale = 1.0F;
        } else {
            float raw = MathHelper.clamp((Math.max(1, animatable.getPhase3Ticks()) + partialTick) / 14.0F, 0.0F, 1.0F);
            popScale = 1.0F - (1.0F - raw) * (1.0F - raw) * (1.0F - raw);
            if (popScale <= 0.02F) {
                return;
            }
        }

        double bob = preview ? 0.0D : Math.sin((animatable.age + partialTick) * 0.08F) * 0.05D;
        double badgeY = preview
                ? (animatable.getHeight() + 0.36D)
                : (animatable.getHeight() + 0.78D + bob);

        float worldW = (preview ? 1.44F : 3.50F) * popScale;
        float worldH = (preview ? 0.36F : 0.875F) * popScale;
        float halfW = worldW * 0.5F;
        float halfH = worldH * 0.5F;

        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        RenderLayer mainLayer = RenderLayer.getEntityTranslucent(REYNOSA_BADGE_TEXTURE);
        RenderLayer glowLayer = RenderLayer.getEntityTranslucentEmissive(REYNOSA_BADGE_TEXTURE, false);
        float glowZ = preview ? -0.005F : 0.005F;

        poseStack.push();
        poseStack.translate(0.0D, badgeY, 0.0D);
        if (preview) {
            // Cara frontal en el visor 3D (orientada hacia -Z local)
            poseStack.push();
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            drawBadgeQuad(bufferSource.getBuffer(mainLayer), poseStack.peek(), halfW, halfH, 0.0F, 255, fullLight);
            drawBadgeQuad(bufferSource.getBuffer(glowLayer), poseStack.peek(), halfW, halfH, glowZ, 70, fullLight);
            poseStack.pop();

            // Cara posterior en el visor 3D (orientada hacia +Z local)
            poseStack.push();
            poseStack.scale(1.0F, -1.0F, -1.0F);
            drawBadgeQuad(bufferSource.getBuffer(mainLayer), poseStack.peek(), halfW, halfH, 0.0F, 255, fullLight);
            drawBadgeQuad(bufferSource.getBuffer(glowLayer), poseStack.peek(), halfW, halfH, glowZ, 70, fullLight);
            poseStack.pop();
        } else {
            poseStack.multiply(this.dispatcher.getRotation());
            poseStack.scale(1.0F, -1.0F, 1.0F);
            drawBadgeQuad(bufferSource.getBuffer(mainLayer), poseStack.peek(), halfW, halfH, 0.0F, 255, fullLight);
            drawBadgeQuad(bufferSource.getBuffer(glowLayer), poseStack.peek(), halfW, halfH, glowZ, 70, fullLight);
        }
        poseStack.pop();
    }

    private static void drawBadgeQuad(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float halfW,
            float halfH,
            float z,
            int alpha,
            int fullLight
    ) {
        Matrix4f matrix = entry.getPositionMatrix();
        vc.vertex(matrix, -halfW, -halfH, z).color(255, 255, 255, alpha).texture(0.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(fullLight).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(matrix, -halfW,  halfH, z).color(255, 255, 255, alpha).texture(0.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(fullLight).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(matrix,  halfW,  halfH, z).color(255, 255, 255, alpha).texture(1.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(fullLight).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(matrix,  halfW, -halfH, z).color(255, 255, 255, alpha).texture(1.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(fullLight).normal(entry, 0.0F, 1.0F, 0.0F);
    }
}
