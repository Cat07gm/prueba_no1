package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.MapRenderState;
import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dibuja los puntos cardinales (N, S, E, O) en todos los mapas renderizados. */
@Mixin(MapRenderer.class)
public abstract class MapRendererMixin {

    @Unique
    private static final float CARDINAL_SCALE = 1.0F;
    @Unique
    private static final float CARDINAL_Z = -0.12F;
    @Unique
    private static final int CARDINAL_BG_COLOR = 0x88101018;
    @Unique
    private static final Text TEXT_N = Text.literal("N");
    @Unique
    private static final Text TEXT_S = Text.literal("S");
    @Unique
    private static final Text TEXT_O = Text.literal("O");
    @Unique
    private static final Text TEXT_E = Text.literal("E");

    @Inject(method = "draw", at = @At("TAIL"))
    private void pruebaNo1$drawCardinalsOnMap(
            MapRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            boolean hidePlayerIcons,
            int light,
            CallbackInfo ci
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }
        TextRenderer tr = client.textRenderer;
        float h = 8.0F * CARDINAL_SCALE;

        float nW = tr.getWidth(TEXT_N) * CARDINAL_SCALE;
        float sW = tr.getWidth(TEXT_S) * CARDINAL_SCALE;
        float eW = tr.getWidth(TEXT_E) * CARDINAL_SCALE;

        drawCardinalLabel(tr, matrices, vertexConsumers, light, TEXT_N, 64.0F - nW / 2.0F, 2.0F, 0xFFFF4D4D);
        drawCardinalLabel(tr, matrices, vertexConsumers, light, TEXT_S, 64.0F - sW / 2.0F, 126.0F - h, 0xFFF5F5F5);
        drawCardinalLabel(tr, matrices, vertexConsumers, light, TEXT_O, 2.5F, 64.0F - h / 2.0F, 0xFF7BE0FF);
        drawCardinalLabel(tr, matrices, vertexConsumers, light, TEXT_E, 125.5F - eW, 64.0F - h / 2.0F, 0xFFFFD166);
    }

    @Unique
    private static void drawCardinalLabel(
            TextRenderer tr,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            Text label,
            float x,
            float y,
            int color
    ) {
        matrices.push();
        matrices.translate(x, y, CARDINAL_Z);
        matrices.scale(CARDINAL_SCALE, CARDINAL_SCALE, 1.0F);
        tr.draw(
                label,
                0.0F,
                0.0F,
                color,
                false,
                matrices.peek().getPositionMatrix(),
                vertexConsumers,
                TextRenderer.TextLayerType.NORMAL,
                CARDINAL_BG_COLOR,
                light,
                false
        );
        matrices.pop();
    }
}
