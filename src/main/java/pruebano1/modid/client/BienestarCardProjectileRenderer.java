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
import pruebano1.modid.entity.BienestarCardProjectileEntity;

/** Renderizador 3D giratorio y luminoso para las Tarjetas del Bienestar. */
public class BienestarCardProjectileRenderer extends EntityRenderer<BienestarCardProjectileEntity, ProjectileEntityRenderState> {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer CUTOUT_LAYER = RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);
    private static final RenderLayer EMISSIVE_LAYER = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);

    public BienestarCardProjectileRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.14F;
    }

    @Override
    public ProjectileEntityRenderState createRenderState() {
        return new ProjectileEntityRenderState();
    }

    @Override
    public void updateRenderState(BienestarCardProjectileEntity entity, ProjectileEntityRenderState state, float tickDelta) {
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
        float spin = (state.age * 38.0F) % 360.0F;

        // 1. Tarjeta 3D giratoria (cuerpo marfil, franja guinda y chip dorado)
        matrices.push();
        matrices.translate(0.0F, 0.15F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch * 0.4F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));

        VertexConsumer cutout = vertexConsumers.getBuffer(CUTOUT_LAYER);
        MatrixStack.Entry cardEntry = matrices.peek();
        drawBox(cardEntry, cutout, fullLight, -0.22F, -0.025F, -0.14F, 0.22F, 0.025F, 0.14F, 248, 244, 236, 255);
        drawBox(cardEntry, cutout, fullLight, -0.225F, -0.028F, -0.145F, 0.225F, 0.028F, -0.055F, 148, 19, 58, 255);
        drawBox(cardEntry, cutout, fullLight, -0.15F, -0.031F, 0.02F, -0.05F, 0.031F, 0.085F, 250, 204, 21, 255);

        VertexConsumer glow = vertexConsumers.getBuffer(EMISSIVE_LAYER);
        MatrixStack.Entry glowEntry = matrices.peek();
        drawBox(glowEntry, glow, fullLight, -0.26F, -0.018F, -0.18F, 0.26F, 0.018F, 0.18F, 250, 204, 21, 130);
        matrices.pop();

        // 2. Estela aerodinámica en dirección de vuelo
        matrices.push();
        matrices.translate(0.0F, 0.15F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
        MatrixStack.Entry wakeEntry = matrices.peek();
        drawBox(wakeEntry, glow, fullLight, -0.06F, -0.02F, -0.68F, 0.06F, 0.02F, -0.12F, 175, 18, 62, 135);
        drawBox(wakeEntry, glow, fullLight, -0.028F, -0.014F, -0.52F, 0.028F, 0.014F, -0.08F, 255, 224, 96, 185);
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
