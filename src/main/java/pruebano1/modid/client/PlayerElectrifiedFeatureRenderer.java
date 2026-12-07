package pruebano1.modid.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.util.Random;

/** Dibuja arcos eléctricos directamente sobre el cuerpo y extremidades del jugador electrificado. */
public class PlayerElectrifiedFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    private static final RenderLayer LIGHTNING_LAYER = RenderLayer.getLightning();
    private static final Random RNG = new Random();

    public PlayerElectrifiedFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            PlayerEntityRenderState state,
            float limbAngle,
            float limbDistance
    ) {
        if (state.invisible || !(state instanceof ElectrifiedRenderStateAccess acc) || !acc.pruebaNo1$isElectrified()) {
            return;
        }
        float strength = acc.pruebaNo1$getElectrifiedStrength();
        if (strength <= 0.02F) {
            return;
        }

        int seed = acc.pruebaNo1$getElectrifiedSeed();
        int step = Math.round(acc.pruebaNo1$getElectrifiedAnimTime() * 0.65F);
        RNG.setSeed((long) seed * 6364136223846793005L + (long) step * 1442695040888963407L);

        VertexConsumer vc = vertexConsumers.getBuffer(LIGHTNING_LAYER);
        PlayerEntityModel model = this.getContextModel();

        int outerAlpha = MathHelper.clamp(Math.round(180.0F * strength), 0, 255);
        int coreAlpha = MathHelper.clamp(Math.round(240.0F * strength), 0, 255);

        matrices.push();
        if (state.baby) {
            matrices.translate(0.0F, 0.75F, 0.0F);
            matrices.scale(0.5F, 0.5F, 0.5F);
        }

        // Torso
        renderPartBolts(matrices, vc, model.body, 0.28F, 0.04F, 0.68F, 0.17F, 2, outerAlpha, coreAlpha);
        // Cabeza
        renderPartBolts(matrices, vc, model.head, 0.29F, -0.48F, -0.02F, 0.29F, 2, outerAlpha, coreAlpha);
        // Brazos
        renderPartBolts(matrices, vc, model.rightArm, 0.16F, 0.05F, 0.68F, 0.16F, 2, outerAlpha, coreAlpha);
        renderPartBolts(matrices, vc, model.leftArm, 0.16F, 0.05F, 0.68F, 0.16F, 2, outerAlpha, coreAlpha);
        // Piernas
        renderPartBolts(matrices, vc, model.rightLeg, 0.16F, 0.05F, 0.68F, 0.16F, 1, outerAlpha, coreAlpha);
        renderPartBolts(matrices, vc, model.leftLeg, 0.16F, 0.05F, 0.68F, 0.16F, 1, outerAlpha, coreAlpha);

        matrices.pop();
    }

    private static void renderPartBolts(
            MatrixStack matrices,
            VertexConsumer vc,
            ModelPart part,
            float radiusX,
            float minY,
            float maxY,
            float radiusZ,
            int boltCount,
            int outerAlpha,
            int coreAlpha
    ) {
        matrices.push();
        part.rotate(matrices);
        Matrix4f mat = matrices.peek().getPositionMatrix();

        for (int b = 0; b < boltCount; b++) {
            float angle = RNG.nextFloat() * (float) (Math.PI * 2.0D);
            float prevX = MathHelper.cos(angle) * radiusX;
            float prevY = minY + RNG.nextFloat() * 0.08F;
            float prevZ = MathHelper.sin(angle) * radiusZ;

            int segments = 4;
            for (int s = 1; s <= segments; s++) {
                float t = (float) s / (float) segments;
                angle += (RNG.nextFloat() - 0.5F) * 1.4F;
                float rScale = 0.95F + RNG.nextFloat() * 0.28F;
                float nx = MathHelper.cos(angle) * radiusX * rScale;
                float ny = MathHelper.lerp(t, minY, maxY) + (RNG.nextFloat() - 0.5F) * 0.05F;
                float nz = MathHelper.sin(angle) * radiusZ * rScale;

                ElectrificationClientState.drawWorldBoltSegment(
                        vc, mat, prevX, prevY, prevZ, nx, ny, nz,
                        0.022F, 0, 220, 255, outerAlpha
                );
                ElectrificationClientState.drawWorldBoltSegment(
                        vc, mat, prevX, prevY, prevZ, nx, ny, nz,
                        0.009F, 235, 255, 255, coreAlpha
                );

                prevX = nx;
                prevY = ny;
                prevZ = nz;
            }
        }

        matrices.pop();
    }
}
