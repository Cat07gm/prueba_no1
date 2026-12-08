package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.NinaFubolitaEntity;

public class CisternaBossMusicInstance extends MovingSoundInstance {

    private final LivingEntity boss;
    private int ticksPlayed = 0;
    private boolean stopRequested = false;

    public CisternaBossMusicInstance(LivingEntity boss) {
        super(ModSounds.CISTERNA_BOSS_MUSIC, SoundCategory.RECORDS, SoundInstance.createRandom());
        this.boss = boss;
        this.attenuationType = SoundInstance.AttenuationType.NONE;
        this.relative = true;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.88F;
        this.pitch = 1.0F;
    }

    public int getTicksPlayed() {
        return this.ticksPlayed;
    }

    public void requestStop() {
        this.stopRequested = true;
        this.setDone();
    }

    public boolean isForBoss(LivingEntity entity) {
        return !this.isDone() && this.boss == entity;
    }

    @Override
    public boolean shouldAlwaysPlay() {
        return true;
    }

    @Override
    public void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (this.stopRequested
                || this.boss == null
                || !this.boss.isAlive()
                || this.boss.isRemoved()
                || client.player == null
                || !client.player.isAlive()) {
            this.setDone();
            return;
        }

        boolean keepPlaying;
        if (this.boss instanceof DamaDelAbismoEntity dama) {
            keepPlaying = dama.shouldPlayBossMusic()
                    && dama.squaredDistanceTo(client.player) <= 100.0D * 100.0D;
        } else if (this.boss instanceof NinaFubolitaEntity nina) {
            keepPlaying = nina.shouldPlayBossMusic()
                    && nina.squaredDistanceTo(client.player) <= 64.0D * 64.0D;
        } else {
            keepPlaying = false;
        }

        if (!keepPlaying) {
            this.setDone();
            return;
        }

        this.ticksPlayed++;
        client.getMusicTracker().stop();
    }
}
