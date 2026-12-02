package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pruebano1.modid.casino.CasinoSongs;
import pruebano1.modid.network.CasinoMusicControlPayload;
import pruebano1.modid.network.CasinoMusicStatePayload;
import pruebano1.modid.world.DrafteaCasinoManager;

/** Control de reproducción de audio. */
public final class CasinoMusicClient {

    /** Cuánto cambia el volumen por tick al entrar/salir o al cambiar de canción (20 ticks = 1 segundo). */
    private static final float FADE_PER_TICK = 0.05F;
    /** Margen inicial tras invocar play() antes de consultar isPlaying() en SoundManager. */
    private static final int STARTUP_GRACE_TICKS = 8;

    private static int songIndex = -1;
    private static int djVolume = 70;
    private static int playSerial = 0;
    private static int naturalFinishedSerial = -1;
    private static int retryCooldownTicks = 0;

    private static CasinoSongInstance current = null;
    private static CasinoSongInstance fadingOut = null;

    private CasinoMusicClient() {
    }

    public static void onState(CasinoMusicStatePayload payload) {
        if (payload.playSerial() != playSerial || payload.songIndex() != songIndex) {
            naturalFinishedSerial = -1;
            retryCooldownTicks = 0;
        }
        songIndex = payload.songIndex();
        djVolume = payload.volume();
        playSerial = payload.playSerial();
    }

    /** Para la interfaz: ¿el jugador está dentro del casino (donde se escucha la música)? */
    public static boolean isLocalPlayerInsideCasino() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && client.world != null && isPlayerInsideCasino(client);
    }

    public static int getSongIndex() {
        return songIndex;
    }

    public static int getVolume() {
        return djVolume;
    }

    public static void reset() {
        songIndex = -1;
        djVolume = 70;
        playSerial = 0;
        naturalFinishedSerial = -1;
        retryCooldownTicks = 0;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            if (current != null) {
                mc.getSoundManager().stop(current);
            }
            if (fadingOut != null) {
                mc.getSoundManager().stop(fadingOut);
            }
        }
        current = null;
        fadingOut = null;
    }

    /** Llamado cada tick del cliente. */
    public static void tick(MinecraftClient client) {
        if (client == null || client.getSoundManager() == null) {
            return;
        }

        if (fadingOut != null) {
            fadingOut.ageTicks++;
            if (fadingOut.isDone()
                    || (fadingOut.ageTicks > STARTUP_GRACE_TICKS && !client.getSoundManager().isPlaying(fadingOut))
                    || fadingOut.ageTicks > 20) {
                client.getSoundManager().stop(fadingOut);
                fadingOut = null;
            }
        }

        if (retryCooldownTicks > 0) {
            retryCooldownTicks--;
        }

        boolean inside = client.player != null && client.world != null && isPlayerInsideCasino(client);
        boolean wanted = CasinoSongs.isValid(songIndex) && djVolume > 0 && inside;

        if (current != null) {
            current.ageTicks++;
            boolean stillMatchesDesired = wanted && current.mySong == songIndex && current.mySerial == playSerial;

            if (!stillMatchesDesired) {
                // Liberar inmediatamente la ranura principal para que la siguiente canción arranque sin bloquearse
                current.stoppedIntentionally = true;
                if (client.getSoundManager().isPlaying(current)) {
                    if (fadingOut != null) {
                        client.getSoundManager().stop(fadingOut);
                    }
                    fadingOut = current;
                    fadingOut.ageTicks = 0;
                } else {
                    client.getSoundManager().stop(current);
                }
                current = null;
            } else {
                boolean finishedInEngine = current.isDone()
                        || (current.ageTicks > STARTUP_GRACE_TICKS && !client.getSoundManager().isPlaying(current));
                if (finishedInEngine) {
                    int playedTicks = current.ticksPlayed;
                    boolean intentional = current.stoppedIntentionally;
                    int finishedSong = current.mySong;
                    int finishedSerial = current.mySerial;
                    client.getSoundManager().stop(current);
                    current = null;

                    if (!intentional && playedTicks >= 40) {
                        naturalFinishedSerial = finishedSerial;
                        if (ClientPlayNetworking.canSend(CasinoMusicControlPayload.ID)) {
                            ClientPlayNetworking.send(new CasinoMusicControlPayload(
                                    BlockPos.ORIGIN,
                                    CasinoMusicControlPayload.ACTION_AUTO_ADVANCE,
                                    finishedSong,
                                    finishedSerial
                            ));
                        }
                    } else if (!intentional) {
                        retryCooldownTicks = 20;
                    }
                }
            }
        }

        if (wanted && current == null && retryCooldownTicks <= 0 && playSerial != naturalFinishedSerial) {
            current = new CasinoSongInstance(songIndex, playSerial);
            client.getSoundManager().play(current);
        }
    }

    private static boolean isPlayerInsideCasino(MinecraftClient client) {
        return client.world.getRegistryKey() == World.OVERWORLD
                && DrafteaCasinoManager.isInsideCasinoClient(client.player.getBlockPos());
    }

    private static class CasinoSongInstance extends MovingSoundInstance {

        private final int mySong;
        private final int mySerial;
        private int ageTicks = 0;
        private int ticksPlayed = 0;
        private boolean stoppedIntentionally = false;

        CasinoSongInstance(int song, int serial) {
            super(CasinoSongs.SONGS.get(song).sound(), SoundCategory.RECORDS, SoundInstance.createRandom());
            this.mySong = song;
            this.mySerial = serial;
            this.attenuationType = SoundInstance.AttenuationType.NONE;
            this.relative = true;
            this.repeat = false;
            this.repeatDelay = 0;
            this.volume = Math.min(0.08F, Math.max(0.02F, djVolume / 100.0F));
            this.pitch = 1.0F;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }

        @Override
        public void tick() {
            this.ticksPlayed++;
            MinecraftClient client = MinecraftClient.getInstance();
            boolean sameSong = !this.stoppedIntentionally && mySong == songIndex && mySerial == playSerial;
            boolean inside = client.player != null && client.world != null && isPlayerInsideCasino(client);

            float target = (sameSong && inside) ? djVolume / 100.0F : 0.0F;
            if (this.volume < target) {
                this.volume = Math.min(target, this.volume + FADE_PER_TICK);
            } else if (this.volume > target) {
                // Cambio de canción: se corta más rápido para que entre la nueva
                float step = sameSong ? FADE_PER_TICK : FADE_PER_TICK * 3.0F;
                this.volume = Math.max(target, this.volume - step);
            }

            if (target == 0.0F && this.volume <= 0.001F) {
                this.stoppedIntentionally = true;
                this.setDone();
                return;
            }

            // Gestión de audio
            if (inside && sameSong) {
                client.getMusicTracker().stop();
            }
        }
    }
}
