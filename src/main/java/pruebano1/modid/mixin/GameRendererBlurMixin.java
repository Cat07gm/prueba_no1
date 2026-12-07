package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.Pool;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.TearGasClientState;

/** Aplica el shader vanilla de desenfoque al mundo durante el efecto del gas lacrimógeno. */
@Mixin(GameRenderer.class)
public abstract class GameRendererBlurMixin {

    @Unique
    private static final Identifier TEAR_GAS_BLUR_POST_EFFECT = Identifier.ofVanilla("blur");

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private Pool pool;

    @Inject(
            method = "render(Lnet/minecraft/client/render/RenderTickCounter;Z)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlinesFramebuffer()V",
                    shift = At.Shift.AFTER
            )
    )
    private void pruebano1$applyTearGasWorldBlur(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        if (!TearGasClientState.isActive() || this.client.world == null || this.client.player == null) {
            return;
        }
        float strength = TearGasClientState.getBlurStrength(tickCounter.getTickDelta(false));
        if (strength <= 0.01F) {
            return;
        }
        PostEffectProcessor blur = this.client.getShaderLoader()
                .loadPostEffect(TEAR_GAS_BLUR_POST_EFFECT, DefaultFramebufferSet.MAIN_ONLY);
        if (blur != null) {
            float radius = 2.0F + strength * 12.5F;
            blur.setUniforms("Radius", radius);
            blur.render(this.client.getFramebuffer(), this.pool);
            this.client.getFramebuffer().beginWrite(true);
        }
    }
}
