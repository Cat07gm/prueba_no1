package pruebano1.modid.mixin;

import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.resource.ResourceFactory;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.AntiGlitchAudioSynthesizer;

@Mixin(SoundManager.class)
public abstract class SoundManagerProceduralMixin {

    @Inject(method = "isSoundResourcePresent", at = @At("HEAD"), cancellable = true)
    private static void pruebaNo1$acceptProceduralSounds(
            Sound sound,
            Identifier id,
            ResourceFactory resourceFactory,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (sound != null && AntiGlitchAudioSynthesizer.isProceduralSoundId(sound.getIdentifier())) {
            cir.setReturnValue(true);
        }
    }
}
