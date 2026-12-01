package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import pruebano1.modid.entity.AmloEntity;

/** Control de reproducción de audio. */
public class AmloVoiceSoundInstance extends MovingSoundInstance {

    private final AmloEntity boss;

    public AmloVoiceSoundInstance(AmloEntity boss, SoundEvent voiceSound) {
        super(voiceSound, SoundCategory.HOSTILE, SoundInstance.createRandom());
        this.boss = boss;
        this.attenuationType = SoundInstance.AttenuationType.NONE;
        this.relative = true;
        this.repeat = false;
        this.repeatDelay = 0;
        this.volume = 1.0F;
        this.pitch = 1.0F;
    }

    @Override
    public boolean shouldAlwaysPlay() {
        return true;
    }

    @Override
    public void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (this.boss == null
                || !this.boss.isAlive()
                || this.boss.isRemoved()
                || client.player == null
                || !client.player.isAlive()
                || this.boss.squaredDistanceTo(client.player) > 9216.0D) {
            this.setDone();
        }
    }
}
