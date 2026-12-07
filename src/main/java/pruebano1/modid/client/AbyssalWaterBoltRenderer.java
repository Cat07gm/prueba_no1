package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.ProjectileEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AbyssalWaterBoltEntity;

/** Renderizador 3D bioluminiscente para los proyectiles de agua abisal de Debani. */
public class AbyssalWaterBoltRenderer extends EntityRenderer<AbyssalWaterBoltEntity, ProjectileEntityRenderState> {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer CUTOUT_LAYER = RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);
    private static final RenderLayer EMISSIVE_LAYER = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);

    public AbyssalWaterBoltRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.16F;
    }

    @Override
    public ProjectileEntityRenderState createRenderState() {
        return new ProjectileEntityRenderState();
    }

    @Override
    public void updateRenderState(AbyssalWaterBoltEntity entity, ProjectileEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        Vec3d vel = entity.getVelocity();
        if (vel.lengthSquared() > 1.0E-5D) {
            double horiz = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            state.yaw = (float) (MathHelper.atan2(vel.x, vel.z) * (180.0D / Math.PI));
            state.pitch = (float) (-(MathHelper.atan2(vel.y, horiz) * (180.0D / Math.PI)));
        } else {
            state.yaw = entity.getYaw(tickDelta);
            state.pitch = -entity.getPitch(tickDelta);
        }
    }

    @Override
    public void render(
            ProjectileEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        float roll = (state.age * 28.0F) % 360.0F;

        matrices.push();
        matrices.translate(0.0F, 0.18F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));

        VertexConsumer cutout = vertexConsumers.getBuffer(CUTOUT_LAYER);
        MatrixStack.Entry coreEntry = matrices.peek();
        // Lanza central aqua-blanco
        drawBox(coreEntry, cutout, fullLight, -0.055F, -0.055F, -0.20F, 0.055F, 0.055F, 0.28F, 224, 248, 255, 255);
        // 4 aletas hidro-abisales en cruz diagonal
        drawBox(coreEntry, cutout, fullLight, -0.15F, -0.028F, -0.16F, 0.15F, 0.028F, 0.14F, 14, 165, 233, 255);
        drawBox(coreEntry, cutout, fullLight, -0.028F, -0.15F, -0.16F, 0.028F, 0.15F, 0.14F, 126, 58, 237, 255);

        VertexConsumer glow = vertexConsumers.getBuffer(EMISSIVE_LAYER);
        MatrixStack.Entry glowEntry = matrices.peek();
        // Halo bioluminiscente + estela hidro-espectral
        drawBox(glowEntry, glow, fullLight, -0.12F, -0.12F, -0.22F, 0.12F, 0.12F, 0.26F, 34, 211, 238, 120);
        drawBox(glowEntry, glow, fullLight, -0.075F, -0.075F, -0.85F, 0.075F, 0.075F, -0.12F, 14, 165, 233, 130);
        drawBox(glowEntry, glow, fullLight, -0.038F, -0.038F, -0.68F, 0.038F, 0.038F, -0.08F, 192, 132, 252, 175);

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    private static void drawBox(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b, int a
    ) {
        drawQuad(entry, vc, light, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, 0.0F, 1.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, 0.0F, -1.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0.0F, 0.0F, 1.0F, r, g, b, a);
        drawQuad(entry, vc, light, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0.0F, 0.0F, -1.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1.0F, 0.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1.0F, 0.0F, 0.0F, r, g, b, a);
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
            int r, int g, int b, int a
    ) {
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(0.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x2, y2, z2).color(r, g, b, a).texture(0.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x3, y3, z3).color(r, g, b, a).texture(1.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x4, y4, z4).color(r, g, b, a).texture(1.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
    }
}
