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
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ValiiMagicProjectileEntity;

/**
 * Renderizador 3D luminoso para el orbe mágico rosa de Valii Uwu.
 */
public class ValiiMagicProjectileRenderer extends EntityRenderer<ValiiMagicProjectileEntity, ProjectileEntityRenderState> {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer CUTOUT_LAYER = RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);

    public ValiiMagicProjectileRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.12F;
    }

    @Override
    public ProjectileEntityRenderState createRenderState() {
        return new ProjectileEntityRenderState();
    }

    @Override
    public void render(
            ProjectileEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        matrices.push();
        matrices.translate(0.0F, 0.15F, 0.0F);
        float spin = (state.age * 16.0F) % 360.0F;
        float bob = MathHelper.sin(state.age * 0.35F) * 0.03F;
        matrices.translate(0.0F, bob, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(35.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(spin * 0.5F));

        VertexConsumer vc = vertexConsumers.getBuffer(CUTOUT_LAYER);
        MatrixStack.Entry entry = matrices.peek();
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;

        // Núcleo blanco-rosado brillante + envoltura cristalina magenta
        drawBox(entry, vc, fullLight, -0.075F, -0.075F, -0.075F, 0.075F, 0.075F, 0.075F, 255, 240, 250);
        drawBox(entry, vc, fullLight, -0.115F, -0.055F, -0.115F, 0.115F, 0.055F, 0.115F, 255, 118, 198);
        drawBox(entry, vc, fullLight, -0.055F, -0.125F, -0.055F, 0.055F, 0.125F, 0.055F, 244, 68, 178);

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    private static void drawBox(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b
    ) {
        int topR = Math.min(255, (int) (r * 1.05F));
        int topG = Math.min(255, (int) (g * 1.05F));
        int topB = Math.min(255, (int) (b * 1.05F));
        int sideR = (int) (r * 0.90F);
        int sideG = (int) (g * 0.90F);
        int sideB = (int) (b * 0.90F);
        int botR = (int) (r * 0.80F);
        int botG = (int) (g * 0.80F);
        int botB = (int) (b * 0.80F);

        drawQuad(entry, vc, light, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, 0.0F, 1.0F, 0.0F, topR, topG, topB);
        drawQuad(entry, vc, light, minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, 0.0F, -1.0F, 0.0F, botR, botG, botB);
        drawQuad(entry, vc, light, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0.0F, 0.0F, 1.0F, r, g, b);
        drawQuad(entry, vc, light, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0.0F, 0.0F, -1.0F, botR, botG, botB);
        drawQuad(entry, vc, light, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1.0F, 0.0F, 0.0F, sideR, sideG, sideB);
        drawQuad(entry, vc, light, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1.0F, 0.0F, 0.0F, sideR, sideG, sideB);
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
