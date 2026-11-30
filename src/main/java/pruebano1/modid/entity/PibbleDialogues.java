package pruebano1.modid.entity;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

/**
 * Catálogo central de conversaciones de Pibble.
 * Mantiene el tono natural del grupo, sin spoilers de etapas bloqueadas.
 */
public final class PibbleDialogues {

    public static final String ID_INTRO = "intro";
    public static final String ID_GUIDE = "guide";
    public static final String ID_ALLY = "ally";

    public static final int DEFAULT_TICKS_PER_LINE = 140;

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
                        "Que onda chavales, al fin llegaron. Soy Pibble y por ahora soy de los pocos de este lado que no les van a soltar un tiro en cuanto los vean.",
                        "Últimamente el mundo anda bien raro con eso que llaman Efecto Terry. Se está glitcheando todo por partes y aparecen estructuras donde antes no había nada. Alchile yo no le sé mucho a por qué pasa, nomás se nota que cada vez está peor.",
                        "Por lo pronto ya les marqué el primer expediente en su Enciclopedia. Si arman una Lupa pueden escanear cosas con la tecla G, y con la tecla J ven qué toca hacer en la historia.",
                        "Antes de lanzarse a lo loco, platiquen primero con Valii Uwu aquí al lado para que les eche la mano cuando salgan a explorar."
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
                            "Primero hablen con los de la azotea y luego pasen con Guardia Tony en Draftea antes de lanzarse.",
                            "Cuando vayan por Isla Penstein, consigan el mapa con Netanyahu en una aldea israelita y ármense equipo de Escarlata.",
                            "En esa isla anda Pi Didi adentro de la mansión y varios Niños cuidando el patio. Junten la Orden de arresto para sacar a Jefri Penstein."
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
                            "Ya tumbaste Isla Penstein. El que sigue es José Torres en su mansión; el mapa lo vende Netanyahu en las aldeas israelitas.",
                            "Lleven el Acordeon de José Torres al Cassete de Podcast junto a la alberca del patio.",
                            "Pónganse trucha con el frío de su segunda forma y arménse equipo de calor."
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
                            "Ahora toca La Casa Blanca contra Charlie Kirk. Netanyahu tiene el mapa en las aldeas israelitas.",
                            "Afuera hay guardias con rifle y bazooka; metan el Permiso para portar armas en el buzón Sur para entrar al salón.",
                            "Y trucha porque a mitad de pelea Charlie mete a Donald Trump también."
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
                            "El siguiente tiro pesado es El Palacio Nacional. El mapa lo tiene Netanyahu en las aldeas israelitas.",
                            "Pongan la Cabecita de algodón en la Estatua de AMLO del Zócalo para sacar la INE, y úsenla en la Casilla Electoral contra Claudia Sheinbaum."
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
                            "Ya nomás falta La Cisterna en el Overworld; compren el mapa con Netanyahu en una aldea israelita.",
                            "Pongan el balón que soltó Claudia en la cancha, abran la compuerta azul y bajen con respiración acuática tras Debani."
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
                            "Las cinco zonas del Overworld ya cayeron. Lo último está en las islas del End: Zona Anti.",
                            "Netanyahu vende el mapa en las aldeas israelitas, y si ocupan cruzar bien los cubos ármense las Alas Scarty antes de ir.",
                            "Allá arriba Anti Lon Terry los encierra con campo de fuerza y manda clones Anti con descansos de 8 minutos. Presionen J para seguir el orden exacto."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.ANTI_LON_TERRY
            );
        }
        return new DialogueScript(
                ID_GUIDE,
                "",
                List.of(
                        "Ya limpiaron todas las zonas y quedaron como TOP 1 de Reynosa Tamaulipas. Ya tocaba un descanso we.",
                        "Con la tecla G abren la Enciclopedia y con J pueden revisar el resumen de la historia cuando quieran."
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
                        "Si me piden que los siga voy flotando junto a su hombro; aunque usen un Waystone alcanzo el paso sin problema.",
                        "También me pueden dejar esperando donde sea o regresarme a la azotea del Lobby.",
                        "Acuérdense de revisar la Enciclopedia con la tecla G y el objetivo principal con la tecla J."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }
}
