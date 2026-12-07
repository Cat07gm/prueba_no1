package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.AntiLonTerryEntity;

/** Instancia de música para secuencias y combate del jefe. */
public class AntiLonTerryBossMusicInstance extends MovingSoundInstance {

    private static final int INTRO_MAX_TICKS = AntiLonTerryEntity.ZONA_ANTI_INTRO_DURATION_TICKS + 60;
    private static final int DEFEAT_MAX_TICKS = AntiLonTerryEntity.FINAL_DEFEAT_TOTAL_TICKS + 60;
    private static final int BOSS_FULL_DURATION_TICKS = 4800;

    private final int trackType;
    private final boolean loopFrom50s;
    private int ticksPlayed = 0;
    private boolean startedPlaying = false;
    private boolean stopRequested = false;

    public AntiLonTerryBossMusicInstance(int trackType) {
        this(trackType, false);
    }

    public AntiLonTerryBossMusicInstance(int trackType, boolean loopFrom50s) {
        super(resolveSound(trackType, loopFrom50s), SoundCategory.RECORDS, SoundInstance.createRandom());
        this.trackType = trackType;
        this.loopFrom50s = loopFrom50s;
        this.attenuationType = SoundInstance.AttenuationType.NONE;
        this.relative = true;
        this.repeat = (trackType == AntiLonTerryEntity.MUSIC_BOSS) ? loopFrom50s : true;
        this.repeatDelay = 0;
        this.volume = 0.90F;
        this.pitch = 1.0F;
    }

    private static SoundEvent resolveSound(int trackType, boolean loopFrom50s) {
        return switch (trackType) {
            case AntiLonTerryEntity.MUSIC_INTRO -> ModSounds.ANTI_LON_TERRY_INTRO_CINEMATIC;
            case AntiLonTerryEntity.MUSIC_PHASE3 -> ModSounds.ANTI_LON_TERRY_PHASE3_MUSIC;
            case AntiLonTerryEntity.MUSIC_DEFEAT -> ModSounds.ANTI_LON_TERRY_DEFEAT_CINEMATIC;
            case AntiLonTerryEntity.MUSIC_CLONES -> ModSounds.ANTI_CLONES_BOSS_MUSIC;
            default -> loopFrom50s ? ModSounds.ANTI_LON_TERRY_BOSS_MUSIC_LOOP : ModSounds.ANTI_LON_TERRY_BOSS_MUSIC;
        };
    }

    public int getTrackType() {
        return this.trackType;
    }

    public boolean isLoopTrack() {
        return this.loopFrom50s;
    }

    public boolean hasStartedPlaying() {
        return this.startedPlaying;
    }

    public int getTicksPlayed() {
        return this.ticksPlayed;
    }

    public void requestStop() {
        this.stopRequested = true;
        this.setDone();
    }

    @Override
    public boolean shouldAlwaysPlay() {
        return true;
    }

    @Override
    public void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (this.stopRequested || client.player == null || !client.player.isAlive()) {
            this.setDone();
            return;
        }

        if (client.getSoundManager().isPlaying(this)) {
            this.startedPlaying = true;
        }

        this.ticksPlayed++;
        if (this.trackType == AntiLonTerryEntity.MUSIC_BOSS && !this.loopFrom50s && this.ticksPlayed >= BOSS_FULL_DURATION_TICKS) {
            this.setDone();
            return;
        }
        if (this.trackType == AntiLonTerryEntity.MUSIC_INTRO && this.ticksPlayed >= INTRO_MAX_TICKS) {
            this.setDone();
            return;
        }
        if (this.trackType == AntiLonTerryEntity.MUSIC_DEFEAT && this.ticksPlayed >= DEFEAT_MAX_TICKS) {
            this.setDone();
            return;
        }

        client.getMusicTracker().stop();
    }
}
