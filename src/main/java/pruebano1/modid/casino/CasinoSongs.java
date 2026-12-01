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
            song("brazino_777", "Brazino 777 El Juego De Esta Era - CruzXO", 2829),
            song("ebb_tide", "Ebb Tide", 3728),
            song("glide_with_me", "Glide with me - David Luong", 3615),
            song("hit_the_road_jack", "Hit The Road Jack - Ray Charles", 2454),
            song("voy_buscando", "Voy Buscando un Travesti - Cionibe", 4978),
            song("amor_prohibido", "Amor Prohibido - Nabogordo", 3258),
            song("amores_lejanos", "Amores Lejanos - Hombres G, Enanitos Verdes", 5349),
            song("gospel", "Gospel", 3753),
            song("lo_mejor_siempre_se_demora", "Lo Mejor Siempre Se Demora - Yeyo", 3864),
            song("m_extrana", "M Extraña - Uzielito Mix", 4666),
            song("pa_k", "PA K - Marc Seguí", 4446),
            song("pilates", "Pilates - Aria Bela", 3306),
            song("something_about_us", "Something About Us - Daft Punk", 4662),
            song("ultimate_battle", "Ultimate Battle - Laura Shigihara", 2595),
            song("demasiado_fanfarron", "Demasiado Fanfarrón", 4588)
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
