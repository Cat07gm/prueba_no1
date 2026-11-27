package pruebano1.modid.entity;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

/**
 * Catálogo central de conversaciones de Pibble.
 * Estructura modular para reemplazar o ampliar las líneas manteniendo el desbloqueo de misiones.
 */
public final class PibbleDialogues {

    public static final String ID_INTRO = "intro";
    public static final String ID_GUIDE = "guide";
    public static final String ID_ALLY = "ally";

    public static final int DEFAULT_TICKS_PER_LINE = 75;

    public record DialogueOption(String id, String buttonLabel) {
    }

    public record DialogueScript(
            String id,
            String title,
            List<String> lines,
            int ticksPerLine,
            @Nullable DungeonStage assignedStage
    ) {
    }

    private static final List<DialogueOption> OPTIONS = List.of(
            new DialogueOption(ID_INTRO, "Primera plática"),
            new DialogueOption(ID_GUIDE, "Objetivo actual"),
            new DialogueOption(ID_ALLY, "Sobre Pibble")
    );

    private PibbleDialogues() {
    }

    public static List<DialogueOption> getOptions() {
        return OPTIONS;
    }

    public static DialogueScript resolveScript(MinecraftServer server, String dialogueId) {
        return switch (dialogueId) {
            case ID_GUIDE -> buildGuideScript(server);
            case ID_ALLY -> buildAllyScript();
            default -> buildIntroScript(server);
        };
    }

    private static DialogueScript buildIntroScript(MinecraftServer server) {
        DungeonProgressionState state = server != null ? DungeonProgressionState.get(server) : null;
        DungeonStage firstStage = (state == null || !state.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN))
                ? DungeonStage.ISLA_PENSTEIN
                : null;
        return new DialogueScript(
                ID_INTRO,
                "",
                List.of(
                        "Que onda, al fin caen por aquí, Los MoMos. Soy Pibble, y por el momento el único aliado que no les quiere meter un plomazo.",
                        "Aquí en la azotea del Lobby están a salvo. Si arman una Lupa pueden analizar bloques, objetos o enemigos raros antes de que aparezcan en el libro.",
                        "Ya les abrí el expediente de la Etapa I en su Enciclopedia: el primer frente está en Isla Penstein tras Jefri Penstein.",
                        "Cuando quieran compañía me hacen clic derecho y le dan a Sígueme, que flotando les aguanto el paso adonde vayan."
                ),
                DEFAULT_TICKS_PER_LINE,
                firstStage
        );
    }

    private static DialogueScript buildGuideScript(MinecraftServer server) {
        DungeonProgressionState state = server != null ? DungeonProgressionState.get(server) : null;
        if (state == null || !state.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "Tu primera misión es bajar a Jefri Penstein en Isla Penstein. Consigue su mapa con un Israelita y arma buen equipo de Escarlata.",
                            "En la isla también te esperan Pi Didi dentro de la mansión y los escoltas Yostin Biber, Vitor Jugo, Fer Ovilla y Valentina Prieta.",
                            "Llévate una Orden de arresto para dejarla en el buzón frente a la mansión y échate una vuelta por el casino Draftea Tony Diaz si quieres cambiar Tony Coins."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.ISLA_PENSTEIN
            );
        }
        if (!state.isDungeonCompleted(DungeonStage.CASA_JOSE_TORRES)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "Ya tumbaste Isla Penstein. Tu siguiente objetivo es José Torres, que se transforma en Jhoseph towers en su mansión de tierra firme.",
                            "No sueltes el Acordeon de José Torres; úsalo sobre el Cassete de Podcast junto a la piscina del patio trasero.",
                            "Cuidado con sus ráfagas congelantes y la bola de hielo gigante cuando entre a la segunda mitad de la pelea."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.CASA_JOSE_TORRES
            );
        }
        if (!state.isDungeonCompleted(DungeonStage.CASA_BLANCA)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "El siguiente blanco está en La Casa Blanca: tienes que derrotar a Charlie Kirk en el Salón Principal de Conferencias.",
                            "Sus jardines están llenos de guardias del Servicio Secreto armados con pistola, rifle y bazooka; lleva el Permiso para portar armas al buzón Sur.",
                            "Y no te confíes a mitad del combate, porque al entrar en Fase 2 Charlie Kirk invoca a Donald Trump para atacarte en pareja."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.CASA_BLANCA
            );
        }
        if (!state.isDungeonCompleted(DungeonStage.PALACIO_NACIONAL)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "El siguiente frente pesado es El Palacio Nacional en la Plaza de la Constitución.",
                            "Coloca la Cabecita de algodón que suelta Charlie Kirk en la Estatua de AMLO del Zócalo para conseguir la INE, y regístrala en la Casilla Electoral interior para enfrentar a Claudia Sheinbaum."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.PALACIO_NACIONAL
            );
        }
        if (!state.isDungeonCompleted(DungeonStage.CISTERNA)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "Después de El Palacio Nacional toca La Cisterna, escondida en un bosque con niebla.",
                            "Coloca en la cancha el balón que soltó Claudia para enfrentar a La Niña Futbolista, abre la compuerta azul, baja entre las Buscadoras y despierta a Debani con la Ubicación de Debani."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.CISTERNA
            );
        }
        if (!state.isDungeonCompleted(DungeonStage.ANTI_LON_TERRY)) {
            return new DialogueScript(
                    ID_GUIDE,
                    "",
                    List.of(
                            "Las cinco dungeons anteriores ya quedaron superadas, pero la realidad empezó a glichearse cada múltiplo de 10 días.",
                            "Cuando llegue el Día 10, 20, 30... verás avanzar desde el Spawn una onda expansiva de Anti-Lon Terry que corrompe todo brevemente sin destruir nada.",
                            "La última etapa de tu Enciclopedia ya muestra los tres bloques decorativos de Anti-Lon Terry mientras preparamos el cierre definitivo."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.ANTI_LON_TERRY
            );
        }
        return new DialogueScript(
                ID_GUIDE,
                "",
                List.of(
                        "Ya tumbaron todas las dungeons disponibles por ahora. Por fin se respira algo de paz por aquí.",
                        "Si quieres repasar fichas o estadísticas desbloqueadas, abre el libro con la tecla G o pásate al casino un rato."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }

    private static DialogueScript buildAllyScript() {
        return new DialogueScript(
                ID_ALLY,
                "",
                List.of(
                        "Si me pides que te siga voy flotando junto a tu hombro; aunque uses un Waystone o te alejes mucho, alcanzo tu paso sin problema.",
                        "También puedes dejarme esperando donde quieras o mandarme de vuelta a la azotea del Lobby cuando prefieras andar solo.",
                        "Y no olvides que con la tecla G abres la Enciclopedia para revisar siluetas, pistas y progresión."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }
}
