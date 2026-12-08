package pruebano1.modid.entity;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState;

import java.util.List;

/** Guiones de conversación de Pibble sobre objetivos, historia y juego cooperativo. */
public final class PibbleDialogues {

    public static final String ID_INTRO = "intro";
    public static final String ID_GUIDE = "guide";
    public static final String ID_LORE = "lore";
    public static final String ID_MILO = "milo";
    public static final String ID_COOP = "coop";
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
            new DialogueOption(ID_GUIDE, "¿Qué chingados sigue?"),
            new DialogueOption(ID_LORE, "El desmadre del Efecto Terry"),
            new DialogueOption(ID_MILO, "Milo y los spoilers del grupo"),
            new DialogueOption(ID_COOP, "Tácticas pa 4 MoMos"),
            new DialogueOption(ID_ALLY, "Rescate de Loot (Nv. 2)")
    );

    private PibbleDialogues() {
    }

    public static List<DialogueOption> getOptions() {
        return OPTIONS;
    }

    public static DialogueScript resolveScript(MinecraftServer server, String dialogueId) {
        return switch (dialogueId) {
            case ID_GUIDE -> buildGuideScript(server);
            case ID_LORE -> buildLoreScript(server);
            case ID_MILO -> buildMiloScript();
            case ID_COOP -> buildCoopScript();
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
                        "Qué onda chavales, qué bueno verlos acá arriba en la Torre ADN.",
                        "Desde que pegó el Efecto Terry se mezclaron bases mazis, aldeas israelitas y un chingo de jefes cuidando seis sellos del TOP 1 de Reynosa Tamaulipas.",
                        "Con la Lupa registran cosas en la Enciclopedia con la tecla G pa sacar mejoras permanentes, y con la tecla J checan qué sigue para el grupo.",
                        "Cada que toque un diálogo nuevo de historia, júntense todos cerca del NPC pa que les salga la escena a todos al mismo tiempo."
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
                            "Primero platiquen con Valii Uwu y Roque aquí en la azotea, y luego bajen juntos con Guardia Tony en Draftea.",
                            "Tráiganle de vuelta a Churrumais, escaneen 5 cosas distintas con la Lupa, forjen un Arco Corto Escarlata y 1 Brazalete de Escarlata, y saquen el Expediente Cifrado Mazi de una Base Militar Mazi.",
                            "En Isla Penstein tumben a Pi Didi por la Orden de arresto, invoquen a Jefri Penstein en el buzón y rescaten al vato que tienen encerrado allá."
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
                            "Ya bajaron Isla Penstein y sacaron a Ziox. Prendan la Baliza de Terry en campo abierto a más de 80 bloques del Lobby y Draftea sobre una base 3x3 de Bloques de Escarlata, y fórjense el martillo Mionlir.",
                            "Dupliquen las plantillas Jotwils que soltó Jefri pa que todos lleven armadura térmica completa, y si quieren afinen el Arco Acústico en el Micrófono del Estudio antes de pelear con José Torres.",
                            "Cuando tumben a José Torres les va a soltar el GTA6 en físico y el Permiso para portar armas pa lo que sigue."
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
                            "Llévenle la Credencial Diplomática Mazi a Ziox acá en el Lobby y cómprenle a Netanyahu el mapa de La Casa Blanca.",
                            "Metan el Permiso para portar armas en el buzón Sur y éntrenle juntos al salón contra Charlie Kirk y Donald Trump.",
                            "Cuando acaben platiquen con Charlie pa reclutarlo y bajen a las celdas con Maduro, El Chapito y Pi Didi por buen paro y mejoras permanentes."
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
                            "Después de cruzar pistas con Ziox, Charlie y Roque en el Lobby, cambien Dólares con Maduro, minen Jade Volcánico y enséñenle su Salario Imperial a Roque.",
                            "Usen la Cabecita de algodón en la Estatua de AMLO del Zócalo pa sacar la INE, y métanla en la Casilla Electoral contra Claudia Sheinbaum.",
                            "Ahí por fin recuperan la Moto de Roque y el Balón, además de que AMLO se suma con nosotros."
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
                            "Ya que le enseñen su moto a Roque, fundan Anorita, consigan un Gancho de Impulso o Botiquín del Fri Fayer para AMLO y compren el mapa de La Cisterna con Netanyahu.",
                            "Pongan el Balón en la cancha pa bajar a La Niña Futbolista por la Ubicación de Debani y abrir la escotilla del centro.",
                            "Bajen juntos con escudo arriba y respiración acuática hasta el fondo inundado pa tumbar a Debani por el Sixseven y el Arco Abisal de Anorita."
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
                            "Platiquen conmigo y con Ziox aquí arriba, sellen las 4 Brechas Glitch, canalicen 3 descargas de Fulgurita en un Pararrayos con arena y transmuten ahí mismo el Arco Crómico Rompebarreras.",
                            "Cuando estén listos, váyanse bien forrados con Astralita Crómica, Alas Scarty y su Mionlir al End, crucen el puente de Zona Anti y partan a Anti Lon Terry.",
                            "Cuando lo borren del mapa, cada uno se queda con su propia Corona del TOP 1 de Reynosa Tamaulipas."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    DungeonStage.ANTI_LON_TERRY
            );
        }
        return new DialogueScript(
                ID_GUIDE,
                "",
                List.of(
                        "Ya tumbaron a Anti Lon Terry cabrones y todos traen el Título TOP 1 de Reynosa Tamaulipas puesto.",
                        "Si todavía no cierran el epílogo platiquen conmigo acá arriba, y ya después nomás queda terminar secundarias, volver a desafiar Zona Anti o llenar la Enciclopedia con la G."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }

    private static DialogueScript buildLoreScript(MinecraftServer server) {
        StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
        if (story != null && story.isZioxDead()) {
            return new DialogueScript(
                    ID_LORE,
                    "",
                    List.of(
                            "Lon Terry quiso cerrar una grieta bien cabrona en el End, pero esa madre copió su sombra y de ahí salió Anti Lon Terry.",
                            "Ziox se aventó semanas encerrado en Isla Penstein buscando cómo frenarlo sin que valiera madre el Overworld.",
                            "Aunque Ziox no la libró allá en la explanada de Zona Anti, gracias a ustedes cuatro el sello TOP 1 de Reynosa Tamaulipas quedó en buenas manos."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    null
            );
        }
        if (story != null && story.isZioxRescued()) {
            return new DialogueScript(
                    ID_LORE,
                    "",
                    List.of(
                            "Antes de que sacaran a Ziox de Isla Penstein, alchile nadie aquí sabía qué vergas le había pasado a Lon Terry.",
                            "Resulta que el sello TOP 1 de Reynosa Tamaulipas se partió en seis cosas: Milofans, GTA6 en físico, Pormhub, la Moto de Roque, Sixseven y el Token Pirata.",
                            "Anti Lon Terry dejó que varios pendejos cuidaran esas piezas pa que alguien hiciera la chamba sucia de juntárselas... pero no contaba con ustedes cuatro."
                    ),
                    DEFAULT_TICKS_PER_LINE,
                    null
            );
        }
        return new DialogueScript(
                ID_LORE,
                "",
                List.of(
                        "Nadie sabe exactamente cuándo desapareció Lon Terry, nomás que la Torre ADN amaneció prendida en medio de todo este cagadero.",
                        "Al mismo tiempo empezaron a salir minerales de Escarlata, patrullas mazis y chismes de seis objetos con el sello TOP 1 de Reynosa Tamaulipas.",
                        "Dicen que en Isla Penstein tienen encerrado a alguien que conoce a Lon Terry de toda la vida, habría que ir a ver qué pedo."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }

    private static DialogueScript buildMiloScript() {
        return new DialogueScript(
                ID_MILO,
                "",
                List.of(
                        "Neta chavales, qué cruz cargar con Milo cada vez que arranca un diálogo importante aquí en la Torre ADN... el pinche vato no se aguanta tres segundos sin soltar un spoiler.",
                        "Y lo peor es Roque todavía presumiendo que atropelló a Churrumais con su Italika toda pitera nomás por andar viendo a los perros callejeros.",
                        "Alchile ya mejor cállenle el hocico a Milo cada que hable alguien de la historia, o mínimo échenle unos tacos de asada pa que mastique en silencio."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }

    private static DialogueScript buildCoopScript() {
        return new DialogueScript(
                ID_COOP,
                "",
                List.of(
                        "Todo esto está pensado pa jugarse en bola entre unos 4 compas: los jefes suben su aguante dependiendo de cuántos anden vivos peleando en la arena.",
                        "Si tumban a alguien, se queda tirado 30 segundos antes de morirse. Si dos o tres se agachan manteniendo clic derecho al mismo tiempo lo levantan hasta el doble de rápido.",
                        "Cuando cae un jefe suelta varias plantillas de herrería y tótems según cuántos sean, y cada Waystone de dungeon que activen se comparte para que nadie se quede atrás.",
                        "Repártanse el jale: uno aguantando frente con escudo, otro con arco, alguien trayendo el Mionlir pa reparar armaduras con XP, Botiquines del Fri Fayer pa emergencia y comida con mota en cruz."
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
                        "Las primeras 3 veces que valgan verga todavía conservan todo el inventario y su experiencia por cortesía de la Torre ADN.",
                        "Pero pasando de la 3.ª muerte su loot sí se cae al morir: si me suben a mí o a Valii Uwu con Tony Coins o Diamantes (Nv. 2 con 16 Coins o 32 Diamantes), pueden venir a hablar con nosotros y pedir manualmente 'Recoger Loot Perdido' en el menú para que vayamos por sus cosas (cooldown de 5 días en Nv. 2, baja a 3 días en Nv. 3 y a 2 días en Nv. 4).",
                        "Además desde el menú también pueden usar mi 'Kit de Guía' por si tiraron su Lupa o Radar a la chingada."
                ),
                DEFAULT_TICKS_PER_LINE,
                null
        );
    }
}
