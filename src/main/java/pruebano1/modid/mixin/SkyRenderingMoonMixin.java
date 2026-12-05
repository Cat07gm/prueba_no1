package pruebano1.modid.mixin;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.ArmandoElOrdenClient;
import pruebano1.modid.client.DesarmandoClient;
import pruebano1.modid.client.NocheRedsClient;

/** Mixin de integración con el motor base. */
@Mixin(SkyRendering.class)
public abstract class SkyRenderingMoonMixin {

    @Unique
    private static final Identifier ARMANDO_MOON_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/environment/armando_moon.png"
    );

    @Unique
    private static final Identifier REDS_MOON_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/environment/reds_moon.png"
    );

    @Unique
    private static final Identifier DESARMANDO_MOON_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/environment/desarmando_moon.png"
    );

    @Inject(
            method = "renderMoon(IFLnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/util/math/MatrixStack;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$replaceMoonDuringArmandoEvent(
            int phase,
            float alpha,
            VertexConsumerProvider vertexConsumers,
            MatrixStack matrices,
            CallbackInfo ci
    ) {
        Identifier customMoon = null;
        if (DesarmandoClient.isActive()) {
            customMoon = DESARMANDO_MOON_TEXTURE;
        } else if (ArmandoElOrdenClient.isActive()) {
            customMoon = ARMANDO_MOON_TEXTURE;
        } else if (NocheRedsClient.isActive()) {
            customMoon = REDS_MOON_TEXTURE;
        }
        if (customMoon == null) {
            return;
        }
        float size = 24.0F;
        float dist = -100.0F;
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getCelestial(customMoon));
        int color = ColorHelper.getWhite(alpha);
        Matrix4f mat = matrices.peek().getPositionMatrix();

        vc.vertex(mat, -size, dist, size).texture(1.0F, 1.0F).color(color);
        vc.vertex(mat, size, dist, size).texture(0.0F, 1.0F).color(color);
        vc.vertex(mat, size, dist, -size).texture(0.0F, 0.0F).color(color);
        vc.vertex(mat, -size, dist, -size).texture(1.0F, 0.0F).color(color);
        ci.cancel();
    }
}
