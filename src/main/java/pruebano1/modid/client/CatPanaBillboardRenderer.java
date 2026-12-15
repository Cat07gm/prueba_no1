package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.CatPanaAccess;

/** Renderiza la imagen billboard de "xd ok pana" o "XD OK PANA FUNK" en lugar del gato. */
public final class CatPanaBillboardRenderer {

    private static final Identifier BLUE_PANA_TEX = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/xd_ok_pana.png");
    private static final Identifier GOLD_FUNK_TEX = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/xd_ok_pana_funk.png");

    private static final RenderLayer BLUE_PANA_LAYER = RenderLayer.getEntityCutoutNoCull(BLUE_PANA_TEX);
    private static final RenderLayer GOLD_FUNK_LAYER = RenderLayer.getEntityCutoutNoCull(GOLD_FUNK_TEX);

    // Relaciones de aspecto exactas de las imágenes convertidas (413x512 y 512x509)
    private static final float BLUE_ASPECT = 413.0F / 512.0F;
    private static final float GOLD_ASPECT = 512.0F / 509.0F;

    private CatPanaBillboardRenderer() {
    }

    public static void render(byte mode, float ageTicks, MatrixStack matrices, VertexConsumerProvider consumers) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getEntityRenderDispatcher() == null || consumers == null) {
            return;
        }
        boolean gold = (mode == CatPanaAccess.PANA_GOLD_FUNK);
        float height = gold ? 1.38F : 1.22F;
        if (gold) {
            height *= 1.0F + 0.035F * MathHelper.sin(ageTicks * 0.65F);
        }
        float width = height * (gold ? GOLD_ASPECT : BLUE_ASPECT);
        float halfW = width * 0.5F;
        float halfH = height * 0.5F;

        matrices.push();
        matrices.translate(0.0F, halfH + 0.08F, 0.0F);
        matrices.multiply(mc.getEntityRenderDispatcher().getRotation());

        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();
        VertexConsumer vc = consumers.getBuffer(gold ? GOLD_FUNK_LAYER : BLUE_PANA_LAYER);
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int ov = OverlayTexture.DEFAULT_UV;

        vc.vertex(mat, -halfW, -halfH, 0.0F).color(255, 255, 255, 255).texture(0.0F, 1.0F).overlay(ov).light(light).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, halfW, -halfH, 0.0F).color(255, 255, 255, 255).texture(1.0F, 1.0F).overlay(ov).light(light).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, halfW, halfH, 0.0F).color(255, 255, 255, 255).texture(1.0F, 0.0F).overlay(ov).light(light).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, -halfW, halfH, 0.0F).color(255, 255, 255, 255).texture(0.0F, 0.0F).overlay(ov).light(light).normal(entry, 0.0F, 1.0F, 0.0F);

        matrices.pop();
    }
}
