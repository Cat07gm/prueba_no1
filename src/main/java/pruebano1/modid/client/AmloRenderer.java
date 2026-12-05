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
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AmloEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Componente de renderizado en cliente. */
public class AmloRenderer extends GeoEntityRenderer<AmloEntity> {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer WHITE_CUTOUT_LAYER = RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);
    private static final float[] FLAG_XS = {-0.88F, 0.88F};
    private static final float[] LIMO_AXLE_ZS = {2.22F, -0.05F, -2.28F};
    private static final float[] SIDE_SIGNS = {-1.0F, 1.0F};

    public AmloRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "amlo")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public boolean shouldRender(AmloEntity entity, Frustum frustum, double x, double y, double z) {
        if (entity.isIntroSequenceActive() || entity.isInEscapeCinematic()) {
            return super.shouldRender(entity, frustum, x, y, z)
                    || frustum.isVisible(entity.getBoundingBox().expand(52.0D));
        }
        return super.shouldRender(entity, frustum, x, y, z);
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

        boolean hideInsideLimo = (animatable.isInSpawnCinematic()
                && animatable.getSpawnCinematicTicks() < AmloEntity.LIMO_DOOR_OPEN_TICK)
                || (animatable.isInEscapeCinematic()
                && animatable.getEscapeCinematicTicks() >= AmloEntity.ESCAPE_BOARD_TICK);
        this.shadowRadius = hideInsideLimo ? 0.0F : 0.6F;
        model.getBone("cuerpo_completo").ifPresent(bone -> bone.setHidden(hideInsideLimo));

        boolean showDespensa = !hideInsideLimo
                && animatable.isShowingDespensa()
                && animatable.getActiveSpecial() == AmloEntity.SPECIAL_DESPENSA_DIF;
        model.getBone("despensa_dif_especial").ifPresent(bone -> bone.setHidden(!showDespensa));
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            AmloEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);

        boolean introActive = animatable.isIntroSequenceActive();
        boolean escapeActive = animatable.isInEscapeCinematic();
        if (!introActive && !escapeActive) {
            return;
        }

        double entityX = MathHelper.lerp(partialTick, animatable.prevX, animatable.getX());
        double entityY = MathHelper.lerp(partialTick, animatable.prevY, animatable.getY());
        double entityZ = MathHelper.lerp(partialTick, animatable.prevZ, animatable.getZ());
        VertexConsumer vc = bufferSource.getBuffer(WHITE_CUTOUT_LAYER);
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;

        if (escapeActive) {
            float t = Math.max(0.0F, (animatable.getEscapeCinematicTicks() - 1) + MathHelper.clamp(partialTick, 0.0F, 1.0F));
            Vec3d limoAnchor = animatable.getEscapeLimoPos();
            poseStack.push();
            poseStack.translate(limoAnchor.x - entityX, limoAnchor.y - entityY, limoAnchor.z - entityZ);
            if (t >= AmloEntity.ESCAPE_LIMO_ARRIVE_START_TICK) {
                renderEscapeLimousine(poseStack, vc, packedLight, fullLight, t, animatable.getEscapeYaw());
            }
            poseStack.pop();
            return;
        }

        float t = Math.max(0.0F, (animatable.getIntroSequenceTicks() - 1) + MathHelper.clamp(partialTick, 0.0F, 1.0F));
        Vec3d anchor = animatable.getIntroAnchorPos();

        double yawRad = Math.toRadians(animatable.getIntroYaw());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double dirX = fz;
        double dirZ = -fx;

        poseStack.push();
        poseStack.translate(anchor.x - entityX, anchor.y - entityY, anchor.z - entityZ);

        // Actualización periódica
        if (t < 135.0F) {
            renderIntroPeanut(poseStack, vc, packedLight, t, fx, fz);
        }

        // Sección auxiliar
        if (t >= AmloEntity.LIMO_ARRIVE_START_TICK) {
            renderPresidentialLimo(poseStack, vc, packedLight, fullLight, t, fx, fz, dirX, dirZ);
        }

        poseStack.pop();
    }

    private static void renderIntroPeanut(
            MatrixStack poseStack,
            VertexConsumer vc,
            int light,
            float t,
            double fx,
            double fz
    ) {
        poseStack.push();
        if (t < AmloEntity.PEANUT_PICKED_UP_TICK) {
            float dropY = t < 8.0F ? (1.0F - t / 8.0F) * 0.45F : 0.0F;
            poseStack.translate(0.0D, dropY, 0.0D);
            poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(28.0F));
            poseStack.scale(1.18F, 1.18F, 1.18F);
        } else {
            float u = MathHelper.clamp((t - AmloEntity.PEANUT_PICKED_UP_TICK) / 14.0F, 0.0F, 1.0F);
            float shrink = u > 0.72F ? 1.0F - (u - 0.72F) / 0.28F : 1.0F;
            double liftX = -fx * MathHelper.lerp(u, 0.05D, 0.42D);
            double liftY = MathHelper.lerp(smoothstep(u), 0.08D, 1.02D);
            double liftZ = -fz * MathHelper.lerp(u, 0.05D, 0.42D);
            poseStack.translate(liftX, liftY, liftZ);
            poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(28.0F + u * 55.0F));
            float s = Math.max(0.05F, 1.18F * shrink);
            poseStack.scale(s, s, s);
        }

        MatrixStack.Entry entry = poseStack.peek();
        // Lóbulo izquierdo del cacahuate tostado
        drawBox(entry, vc, light, -0.17F, 0.015F, -0.075F, -0.03F, 0.145F, 0.075F, 212, 166, 98);
        drawBox(entry, vc, light, -0.195F, 0.035F, -0.055F, -0.17F, 0.125F, 0.055F, 198, 150, 84);
        // Cintura estrecha central
        drawBox(entry, vc, light, -0.035F, 0.025F, -0.055F, 0.035F, 0.125F, 0.055F, 184, 136, 72);
        // Lóbulo derecho del cacahuate
        drawBox(entry, vc, light, 0.03F, 0.015F, -0.078F, 0.175F, 0.148F, 0.078F, 216, 170, 102);
        drawBox(entry, vc, light, 0.175F, 0.038F, -0.055F, 0.20F, 0.126F, 0.055F, 198, 150, 84);
        // Relieve / nervaduras oscuras de la cáscara
        drawBox(entry, vc, light, -0.15F, 0.145F, -0.030F, 0.15F, 0.154F, 0.030F, 164, 118, 60);
        drawBox(entry, vc, light, -0.12F, 0.055F, -0.082F, -0.07F, 0.105F, 0.082F, 166, 120, 62);
        drawBox(entry, vc, light, 0.07F, 0.055F, -0.084F, 0.13F, 0.105F, 0.084F, 166, 120, 62);

        poseStack.pop();
    }

    private static void renderPresidentialLimo(
            MatrixStack poseStack,
            VertexConsumer vc,
            int light,
            int fullLight,
            float t,
            double fx,
            double fz,
            double dirX,
            double dirZ
    ) {
        float s;
        float pitchDeg = 0.0F;
        if (t < AmloEntity.LIMO_PARK_TICK) {
            float raw = MathHelper.clamp((t - AmloEntity.LIMO_ARRIVE_START_TICK) / (float) (AmloEntity.LIMO_PARK_TICK - AmloEntity.LIMO_ARRIVE_START_TICK), 0.0F, 1.0F);
            float easeOut = 1.0F - (float) Math.pow(1.0D - raw, 2.5D);
            s = MathHelper.lerp(easeOut, -24.0F, 0.95F);
            if (t >= 56.0F) {
                float brakeU = (t - 56.0F) / 8.0F;
                pitchDeg = (float) Math.sin(brakeU * Math.PI) * 1.6F;
            }
        } else if (t < AmloEntity.LIMO_DEPART_TICK) {
            s = 0.95F;
            if (t < 69.0F) {
                float settleU = (t - AmloEntity.LIMO_PARK_TICK) / 5.0F;
                pitchDeg = -(1.0F - settleU) * 0.7F;
            }
        } else {
            float raw = MathHelper.clamp((t - AmloEntity.LIMO_DEPART_TICK) / (float) (AmloEntity.INTRO_SEQUENCE_TOTAL_TICKS - AmloEntity.LIMO_DEPART_TICK), 0.0F, 1.0F);
            float accel = raw * raw * (0.45F + 1.55F * raw);
            s = 0.95F + accel * 23.0F;
            if (raw < 0.35F) {
                pitchDeg = -(float) Math.sin((raw / 0.35F) * Math.PI) * 2.0F;
            }
        }

        float doorOpenDeg = 0.0F;
        if (t >= AmloEntity.LIMO_PARK_TICK && t < 72.0F) {
            doorOpenDeg = smoothstep((t - AmloEntity.LIMO_PARK_TICK) / 8.0F) * 74.0F;
        } else if (t >= 72.0F && t <= 116.0F) {
            doorOpenDeg = 74.0F;
        } else if (t > 116.0F && t < 123.0F) {
            doorOpenDeg = (1.0F - smoothstep((t - 116.0F) / 7.0F)) * 74.0F;
        }

        double lx = -fx * 3.15D + dirX * s;
        double lz = -fz * 3.15D + dirZ * s;
        float limoYawDeg = (float) (MathHelper.atan2(dirX, dirZ) * (180.0D / Math.PI));
        float wheelSpinDeg = (s / 0.32F) * (180.0F / (float) Math.PI);

        drawLimousineGeometry(poseStack, vc, light, fullLight, lx, lz, limoYawDeg, pitchDeg, doorOpenDeg, wheelSpinDeg);
    }

    private static void renderEscapeLimousine(
            MatrixStack poseStack,
            VertexConsumer vc,
            int light,
            int fullLight,
            float t,
            float limoYawDeg
    ) {
        double yawRad = Math.toRadians(limoYawDeg);
        double dirX = Math.sin(yawRad);
        double dirZ = Math.cos(yawRad);

        float s;
        float pitchDeg = 0.0F;
        if (t < AmloEntity.ESCAPE_LIMO_PARK_TICK) {
            float raw = MathHelper.clamp((t - AmloEntity.ESCAPE_LIMO_ARRIVE_START_TICK)
                    / (float) (AmloEntity.ESCAPE_LIMO_PARK_TICK - AmloEntity.ESCAPE_LIMO_ARRIVE_START_TICK), 0.0F, 1.0F);
            float easeOut = 1.0F - (float) Math.pow(1.0D - raw, 2.5D);
            s = MathHelper.lerp(easeOut, -22.0F, 0.0F);
            if (t >= AmloEntity.ESCAPE_LIMO_PARK_TICK - 6.0F) {
                float brakeU = (t - (AmloEntity.ESCAPE_LIMO_PARK_TICK - 6.0F)) / 6.0F;
                pitchDeg = (float) Math.sin(brakeU * Math.PI) * 1.5F;
            }
        } else if (t < AmloEntity.ESCAPE_LIMO_DEPART_TICK) {
            s = 0.0F;
        } else {
            float raw = MathHelper.clamp((t - AmloEntity.ESCAPE_LIMO_DEPART_TICK)
                    / (float) (AmloEntity.ESCAPE_TOTAL_TICKS - AmloEntity.ESCAPE_LIMO_DEPART_TICK), 0.0F, 1.0F);
            float accel = raw * raw * (0.45F + 1.55F * raw);
            s = accel * 26.0F;
            if (raw < 0.35F) {
                pitchDeg = -(float) Math.sin((raw / 0.35F) * Math.PI) * 2.0F;
            }
        }

        float doorOpenDeg = 0.0F;
        if (t >= AmloEntity.ESCAPE_LIMO_PARK_TICK && t < AmloEntity.ESCAPE_LIMO_PARK_TICK + 6.0F) {
            doorOpenDeg = smoothstep((t - AmloEntity.ESCAPE_LIMO_PARK_TICK) / 6.0F) * 74.0F;
        } else if (t >= AmloEntity.ESCAPE_LIMO_PARK_TICK + 6.0F && t <= AmloEntity.ESCAPE_BOARD_TICK) {
            doorOpenDeg = 74.0F;
        } else if (t > AmloEntity.ESCAPE_BOARD_TICK && t < AmloEntity.ESCAPE_LIMO_DEPART_TICK) {
            doorOpenDeg = (1.0F - smoothstep((t - AmloEntity.ESCAPE_BOARD_TICK)
                    / (float) (AmloEntity.ESCAPE_LIMO_DEPART_TICK - AmloEntity.ESCAPE_BOARD_TICK))) * 74.0F;
        }

        double lx = dirX * s;
        double lz = dirZ * s;
        float wheelSpinDeg = (s / 0.32F) * (180.0F / (float) Math.PI);
        drawLimousineGeometry(poseStack, vc, light, fullLight, lx, lz, limoYawDeg, pitchDeg, doorOpenDeg, wheelSpinDeg);
    }

    private static void drawLimousineGeometry(
            MatrixStack poseStack,
            VertexConsumer vc,
            int light,
            int fullLight,
            double lx,
            double lz,
            float limoYawDeg,
            float pitchDeg,
            float doorOpenDeg,
            float wheelSpinDeg
    ) {
        poseStack.push();
        poseStack.translate(lx, 0.0D, lz);
        poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(limoYawDeg));
        poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));

        MatrixStack.Entry entry = poseStack.peek();

        // Chasis inferior y defensas cromadas
        drawBox(entry, vc, light, -0.92F, 0.16F, -3.18F, 0.92F, 0.30F, 3.18F, 22, 24, 28);
        drawBox(entry, vc, light, -0.96F, 0.20F, 3.12F, 0.96F, 0.34F, 3.24F, 188, 196, 206);   // defensa delantera cromo
        drawBox(entry, vc, light, -0.96F, 0.20F, -3.24F, 0.96F, 0.34F, -3.12F, 188, 196, 206); // defensa trasera cromo

        // Parte delantera (cofre, parrilla y parabrisas frontal en +Z)
        drawBox(entry, vc, light, -0.94F, 0.30F, 1.45F, 0.94F, 0.92F, 3.15F, 18, 20, 26);
        drawBox(entry, vc, light, -0.58F, 0.34F, 3.15F, 0.58F, 0.80F, 3.19F, 172, 180, 192);  // parrilla cromada
        drawBox(entry, vc, light, -0.10F, 0.92F, 2.95F, 0.10F, 0.98F, 3.05F, 212, 178, 62);   // ornamento dorado cofre

        // Faros LED delanteros + calaveras rojas traseras
        drawBox(entry, vc, fullLight, -0.88F, 0.44F, 3.14F, -0.62F, 0.64F, 3.20F, 255, 246, 205);
        drawBox(entry, vc, fullLight, 0.62F, 0.44F, 3.14F, 0.88F, 0.64F, 3.20F, 255, 246, 205);
        drawBox(entry, vc, fullLight, -0.88F, 0.46F, -3.20F, -0.58F, 0.68F, -3.14F, 232, 34, 34);
        drawBox(entry, vc, fullLight, 0.58F, 0.46F, -3.20F, 0.88F, 0.68F, -3.14F, 232, 34, 34);

        // Cajuela trasera (-Z)
        drawBox(entry, vc, light, -0.94F, 0.30F, -3.15F, 0.94F, 0.94F, -1.95F, 18, 20, 26);

        // Sección auxiliar
        drawBox(entry, vc, light, -0.94F, 0.30F, -0.35F, 0.94F, 0.94F, 1.45F, 18, 20, 26);   // laterales delanteros/medios
        drawBox(entry, vc, light, 0.72F, 0.30F, -1.95F, 0.94F, 1.46F, -0.35F, 18, 20, 26);   // muro trasero lado opuesto (+X)
        drawBox(entry, vc, light, -0.94F, 0.30F, -1.95F, -0.68F, 1.46F, -1.55F, 18, 20, 26); // pilar C izquierdo (-X)
        drawBox(entry, vc, light, -0.94F, 0.30F, -1.55F, -0.68F, 0.42F, -0.35F, 198, 204, 214); // umbral cromado de acceso

        // Interior oscuro de cabina trasera y asiento guinda
        drawBox(entry, vc, fullLight, -0.68F, 0.30F, -1.92F, 0.72F, 0.38F, -0.35F, 34, 28, 30);
        drawBox(entry, vc, light, -0.56F, 0.38F, -1.86F, 0.66F, 0.72F, -1.10F, 118, 24, 44); // asiento trasero guinda
        drawBox(entry, vc, light, -0.56F, 0.72F, -1.90F, 0.66F, 1.18F, -1.68F, 102, 20, 38); // respaldo guinda
        drawBox(entry, vc, fullLight, -0.25F, 1.40F, -1.35F, 0.25F, 1.43F, -0.65F, 245, 224, 175); // luz interior cálida

        // Techo estirado, pilares y vidrios polarizados
        drawBox(entry, vc, light, -0.94F, 0.94F, 1.25F, 0.94F, 1.46F, 1.55F, 26, 32, 42);    // parabrisas
        drawBox(entry, vc, light, -0.88F, 1.44F, -1.98F, 0.88F, 1.56F, 1.42F, 16, 18, 24);   // techo negro
        drawBox(entry, vc, light, -0.94F, 0.94F, -0.35F, 0.94F, 1.44F, 1.25F, 24, 30, 40);   // ventanas delanteras/medias
        drawBox(entry, vc, light, 0.92F, 0.96F, -1.50F, 0.96F, 1.40F, 1.15F, 32, 42, 56);    // vidrios +X
        drawBox(entry, vc, light, -0.96F, 0.96F, -0.28F, -0.92F, 1.40F, 1.15F, 32, 42, 56);  // vidrio delantero -X
        drawBox(entry, vc, light, -0.96F, 0.52F, -0.35F, -0.94F, 0.56F, 3.12F, 182, 190, 202); // moldura lateral cromo -X
        drawBox(entry, vc, light, 0.94F, 0.52F, -3.12F, 0.96F, 0.56F, 3.12F, 182, 190, 202);   // moldura lateral cromo +X

        poseStack.push();
        poseStack.translate(-0.94F, 0.30F, -0.35F);
        poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(doorOpenDeg));
        MatrixStack.Entry doorEntry = poseStack.peek();
        drawBox(doorEntry, vc, light, -0.05F, 0.04F, -1.20F, 0.05F, 0.64F, 0.0F, 20, 22, 28);   // panel puerta
        drawBox(doorEntry, vc, light, -0.055F, 0.22F, -1.18F, -0.04F, 0.26F, -0.02F, 186, 194, 204); // moldura puerta
        drawBox(doorEntry, vc, light, -0.07F, 0.46F, -1.04F, -0.045F, 0.52F, -0.82F, 212, 218, 226); // manija cromada
        drawBox(doorEntry, vc, light, -0.04F, 0.64F, -1.20F, 0.04F, 1.14F, -1.10F, 18, 20, 26); // marco trasero
        drawBox(doorEntry, vc, light, -0.04F, 0.64F, -0.10F, 0.04F, 1.14F, 0.0F, 18, 20, 26);   // marco delantero
        drawBox(doorEntry, vc, light, -0.04F, 1.06F, -1.10F, 0.04F, 1.14F, -0.10F, 18, 20, 26); // marco superior
        drawBox(doorEntry, vc, light, -0.02F, 0.64F, -1.10F, 0.02F, 1.06F, -0.10F, 34, 44, 58); // vidrio polarizado puerta
        poseStack.pop();

        // Banderitas tricolores presidenciales en las salpicaderas delanteras
        for (float flagX : FLAG_XS) {
            drawBox(entry, vc, light, flagX - 0.02F, 0.92F, 2.55F, flagX + 0.02F, 1.30F, 2.59F, 198, 204, 212);
            drawBox(entry, vc, light, flagX - 0.015F, 1.12F, 2.31F, flagX + 0.015F, 1.28F, 2.39F, 202, 34, 42);
            drawBox(entry, vc, light, flagX - 0.015F, 1.12F, 2.39F, flagX + 0.015F, 1.28F, 2.47F, 244, 246, 248);
            drawBox(entry, vc, light, flagX - 0.015F, 1.12F, 2.47F, flagX + 0.015F, 1.28F, 2.55F, 18, 124, 56);
        }

        // Sección auxiliar
        for (float az : LIMO_AXLE_ZS) {
            for (float sideSign : SIDE_SIGNS) {
                poseStack.push();
                poseStack.translate(sideSign * 0.90F, 0.32F, az);
                poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(wheelSpinDeg));
                MatrixStack.Entry wheelEntry = poseStack.peek();
                drawBox(wheelEntry, vc, light, -0.11F, -0.32F, -0.32F, 0.11F, 0.32F, 0.32F, 24, 24, 28);
                drawBox(wheelEntry, vc, light, sideSign > 0 ? 0.09F : -0.12F, -0.18F, -0.18F, sideSign > 0 ? 0.12F : -0.09F, 0.18F, 0.18F, 188, 194, 204);
                drawBox(wheelEntry, vc, light, sideSign > 0 ? 0.10F : -0.13F, -0.06F, -0.06F, sideSign > 0 ? 0.13F : -0.10F, 0.06F, 0.06F, 64, 68, 76);
                poseStack.pop();
            }
        }

        poseStack.pop();
    }

    private static float smoothstep(float t) {
        float c = MathHelper.clamp(t, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private static void drawBox(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b
    ) {
        int topR = Math.min(255, (int) (r * 1.10F));
        int topG = Math.min(255, (int) (g * 1.10F));
        int topB = Math.min(255, (int) (b * 1.10F));
        int sideR = (int) (r * 0.86F);
        int sideG = (int) (g * 0.86F);
        int sideB = (int) (b * 0.86F);
        int botR = (int) (r * 0.70F);
        int botG = (int) (g * 0.70F);
        int botB = (int) (b * 0.70F);

        drawQuad(entry, vc, light,
                minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ,
                0.0F, 1.0F, 0.0F, topR, topG, topB);
        drawQuad(entry, vc, light,
                minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ,
                0.0F, -1.0F, 0.0F, botR, botG, botB);
        drawQuad(entry, vc, light,
                minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ,
                0.0F, 0.0F, 1.0F, r, g, b);
        drawQuad(entry, vc, light,
                maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ,
                0.0F, 0.0F, -1.0F, botR, botG, botB);
        drawQuad(entry, vc, light,
                minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ,
                -1.0F, 0.0F, 0.0F, sideR, sideG, sideB);
        drawQuad(entry, vc, light,
                maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ,
                1.0F, 0.0F, 0.0F, sideR, sideG, sideB);
    }

    private static void drawQuad(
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
}
