package pruebano1.modid.mixin;

import net.minecraft.client.sound.SoundLoader;
import net.minecraft.client.sound.StaticSound;
import net.minecraft.resource.ResourceFactory;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.AntiGlitchAudioSynthesizer;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Mixin(SoundLoader.class)
public abstract class SoundLoaderProceduralMixin {

    @Shadow
    @Final
    private ResourceFactory resourceFactory;

    @Shadow
    @Final
    private Map<Identifier, CompletableFuture<StaticSound>> loadedSounds;

    @Inject(method = "loadStatic(Lnet/minecraft/util/Identifier;)Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$loadProceduralStatic(Identifier id, CallbackInfoReturnable<CompletableFuture<StaticSound>> cir) {
        if (id != null
                && AntiGlitchAudioSynthesizer.isProceduralSoundPath(id)
                && this.resourceFactory.getResource(id).isEmpty()) {
            cir.setReturnValue(this.loadedSounds.computeIfAbsent(id, AntiGlitchAudioSynthesizer::supplyStaticSoundAsync));
        }
    }
}
