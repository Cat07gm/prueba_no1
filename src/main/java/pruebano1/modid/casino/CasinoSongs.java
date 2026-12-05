package pruebano1.modid.casino;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.List;

/** Control de reproducción de audio. */
public final class CasinoSongs {

    public record Song(String id, String title, SoundEvent sound, int durationTicks) {
    }

    public static final List<Song> SONGS = List.of(
            song("brazino_777", "Brazino 777 El Juego De Esta Era - CruzXO", 2827),
            song("ebb_tide", "Ebb Tide", 3726),
            song("glide_with_me", "Glide with me - David Luong", 3613),
            song("hit_the_road_jack", "Hit The Road Jack - Ray Charles", 2452),
            song("voy_buscando", "Voy Buscando un Travesti - Cionibe", 4976),
            song("amor_prohibido", "Amor Prohibido - Nabogordo", 3256),
            song("amores_lejanos", "Amores Lejanos - Hombres G, Enanitos Verdes", 5347),
            song("gospel", "Gospel", 3751),
            song("lo_mejor_siempre_se_demora", "Lo Mejor Siempre Se Demora - Yeyo", 3862),
            song("m_extrana", "M Extraña - Uzielito Mix", 4664),
            song("pa_k", "PA K - Marc Seguí", 4444),
            song("pilates", "Pilates - Aria Bela", 3304),
            song("something_about_us", "Something About Us - Daft Punk", 4660),
            song("ultimate_battle", "Ultimate Battle - Laura Shigihara", 2593),
            song("demasiado_fanfarron", "Demasiado Fanfarrón", 4586),
            song("da_ge_mei_remix_dj", "打歌妹 (RemixDJ版) - 娱人", 3134),
            song("da_hua_jiao", "大花轿 - 火风", 4931),
            song("australia_vs_england_t20i", "Australia v England T20I - Cricket", 9710),
            song("musica_para_batallas_de_aura", "Música para Batallas de Aura", 2320),
            song("torneo_de_farmear_aura", "Torneo de Farmear Aura", 3788)
    );

    private CasinoSongs() {
    }

    private static Song song(String id, String title, int durationTicks) {
        Identifier soundId = Identifier.of(Prueba_no1.MOD_ID, "casino_music_" + id);
        SoundEvent sound = Registry.register(Registries.SOUND_EVENT, soundId, SoundEvent.of(soundId));
        return new Song(id, title, sound, durationTicks);
    }

    public static boolean isValid(int index) {
        return index >= 0 && index < SONGS.size();
    }

    /** Fuerza la carga de la clase (y el registro de los sonidos) durante la inicialización del mod. */
    public static void registerCasinoSongs() {
        Prueba_no1.LOGGER.info("Registrando {} canciones del casino para {}", SONGS.size(), Prueba_no1.MOD_ID);
    }
}
