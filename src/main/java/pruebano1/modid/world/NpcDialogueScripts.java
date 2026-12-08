package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.PibbleDialogues;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.List;

/** Guiones de conversación y habilidades de ayuda por NPC manteniendo el tono irreverente del mod. */
public final class NpcDialogueScripts {

    public record TopicOption(String id, String label) {
    }

    private static final List<TopicOption> VALII_TOPICS = List.of(
            new TopicOption("torre_chisme", "Chisme de la Torre y el grupo"),
            new TopicOption("reanimar", "Cómo levantar caídos sin cagarla"),
            new TopicOption("cocina", "Cocina mágica y Mota en cruz"),
            new TopicOption("jefe_actual", "Consejo contra el Jefe actual"),
            new TopicOption("rescate_hada", "Rescate de Loot Hada (Nv. 2)")
    );

    private static final List<TopicOption> CHARLIE_TOPICS = List.of(
            new TopicOption("casa_blanca", "Trump, Mazis y Casa Blanca"),
            new TopicOption("criticos", "Cómo meter críticos de lejos"),
            new TopicOption("momos", "Qué opino de Los MoMos"),
            new TopicOption("sotano", "Sótano VIP: Maduro, Chapito y Pi Didi")
    );

    private static final List<TopicOption> AMLO_TOPICS = List.of(
            new TopicOption("otros_datos", "Otros datos del Efecto Terry"),
            new TopicOption("claudia", "Claudia, el Zócalo y el Palacio"),
            new TopicOption("gastronomia", "Gastronomía del Bienestar"),
            new TopicOption("abismo_end", "Consejo pa La Cisterna y el End")
    );

    private static final List<TopicOption> ROQUE_TOPICS = List.of(
            new TopicOption("perro", "Por qué atropellé a ese perro"),
            new TopicOption("italika", "Mi Italika con sello TOP 1"),
            new TopicOption("fierros", "Dónde armar fierros y Kits"),
            new TopicOption("draftea", "Chisme de Draftea y la Torre")
    );

    private static final List<TopicOption> TONY_TOPICS = List.of(
            new TopicOption("reglas_casino", "Reglas turbias de Casino Draftea"),
            new TopicOption("churrumais", "Ese pinche perro Churrumais"),
            new TopicOption("mazis_intel", "Reporte de Mazis y Netanyahu"),
            new TopicOption("tony_coins", "Cómo forrarse de Tony Coins")
    );

    private static final List<TopicOption> CHURRUMAIS_TOPICS = List.of(
            new TopicOption("italika_roque", "El pendejo de la Italika (Roque)"),
            new TopicOption("aldea_israelita", "Lo que olí en la aldea israelita"),
            new TopicOption("jefe_tony", "Mi jefe el Guardia Tony"),
            new TopicOption("trucos_perro", "Trucos perrones pa sobrevivir")
    );

    private static final List<TopicOption> ZIOX_TOPICS = List.of(
            new TopicOption("lon_terry", "Qué pasó con mi carnal Lon Terry"),
            new TopicOption("seis_sellos", "Los 6 Sellos del TOP 1 de Reynosa"),
            new TopicOption("forja_altar", "Forja maestra y Pararrayos de Fulgurita"),
            new TopicOption("penstein", "Mi encierro en Isla Penstein")
    );

    private static final List<TopicOption> CHAPITO_TOPICS = List.of(
            new TopicOption("celda_gringa", "Cómo caí en esta celda gringa"),
            new TopicOption("mercancia", "Dónde farmear Mercancía rápido"),
            new TopicOption("vecinos_celda", "Mis vecinos Maduro y Pi Didi"),
            new TopicOption("comida_mota", "El negocio de la comida con mota")
    );

    private static final List<TopicOption> PI_DIDI_TOPICS = List.of(
            new TopicOption("disco_robo", "El robo de Hipler en la raid"),
            new TopicOption("isla_fiestas", "Las fiestas de Isla Penstein"),
            new TopicOption("raid_mazis", "Cómo ganar una Raid contra Mazis"),
            new TopicOption("corazones_extra", "Sobre los +3 Corazones permanentes")
    );

    private NpcDialogueScripts() {
    }

    public static List<TopicOption> getTopicsForNpc(@Nullable String npcKey) {
        if (npcKey == null) {
            return List.of();
        }
        return switch (npcKey) {
            case "valii_uwu" -> VALII_TOPICS;
            case "charlie_kirk_ally" -> CHARLIE_TOPICS;
            case "amlo_ally" -> AMLO_TOPICS;
            case "roque" -> ROQUE_TOPICS;
            case "guardia_tony" -> TONY_TOPICS;
            case "churrumais" -> CHURRUMAIS_TOPICS;
            case "ziox" -> ZIOX_TOPICS;
            case "chapito" -> CHAPITO_TOPICS;
            case "pi_didi" -> PI_DIDI_TOPICS;
            default -> List.of();
        };
    }

    public static List<String> resolveTopicLines(
            @Nullable MinecraftServer server,
            String npcKey,
            String topicId
    ) {
        return switch (npcKey) {
            case "valii_uwu" -> resolveValiiTopic(server, topicId);
            case "charlie_kirk_ally" -> resolveCharlieTopic(topicId);
            case "amlo_ally" -> resolveAmloTopic(topicId);
            case "roque" -> resolveRoqueTopic(server, topicId);
            case "guardia_tony" -> resolveTonyTopic(server, topicId);
            case "churrumais" -> resolveChurrumaisTopic(topicId);
            case "ziox" -> resolveZioxTopic(topicId);
            case "chapito" -> resolveChapitoTopic(topicId);
            case "pi_didi" -> resolvePiDidiTopic(topicId);
            default -> List.of("Ahorita no traigo nada nuevo que contar we.");
        };
    }

    private static List<String> resolveValiiTopic(@Nullable MinecraftServer server, String topicId) {
        return switch (topicId) {
            case "torre_chisme" -> List.of(
                    "Neta vivir acá en la Torre ADN con ustedes parece anexo sin supervisión: Roque peleando por su Italika, Pibble gritándole a Milo y ustedes apostándose la renta en Draftea.",
                    "Por lo menos en las aldeas israelitas nadie spoilea la historia mientras uno habla uwu."
            );
            case "reanimar" -> List.of(
                    "Si tumban a un compa, no se pongan a lootearle el cadáver antes de tiempo porque aguanta tirado nomás 30 segundos.",
                    "Agáchense y mantengan clic derecho pegados a él; si dos o tres le meten mano al mismo tiempo se levanta el doble de rápido, como por arte de magia... o por pura carrilla."
            );
            case "cocina" -> List.of(
                    "Si agarran cualquier comida decente del mod —tacos, hamburguesas, maruchan o andatti— y la rodean con 4 de marihuana en cruz en la mesa de crafteo, sale comida potenciada bien pasada de lanza.",
                    "También me salen flores mágicas cuando estoy de buenas, nomás no me echen humo en los ojos weyes."
            );
            case "jefe_actual" -> {
                DungeonProgressionState dp = server != null ? DungeonProgressionState.get(server) : null;
                if (dp == null || !dp.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN)) {
                    yield List.of("Ahorita primero bajen a Isla Penstein: lleven Botiquines del Fri Fayer crafteados y el Arco Corto Escarlata para bajar de lejos a los escoltas armados antes de tocar a Pi Didi y a Jefri.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.CASA_JOSE_TORRES)) {
                    yield List.of("Contra José Torres el frío pega directo al hueso: lleven armadura Jotwils completa, Brazalete de Calor o Diamante Térmico, y esquiven su tormenta cuando cambie de ritmo.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.CASA_BLANCA)) {
                    yield List.of("En La Casa Blanca hay torretas y ráfagas de Trump por todos lados: lleven Escarlata Refinado, escudos cargados y no bajen sin comida potenciada.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.PALACIO_NACIONAL)) {
                    yield List.of("Claudia Sheinbaum en el Palacio aguanta un chingo y avienta drones del Metro y clones: forjen Salario Imperial con Jade Volcánico antes de irle a tocar el Zócalo.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.CISTERNA)) {
                    yield List.of("En La Cisterna primero tumban a La Niña Futbolista pa abrir la escotilla, luego ya abajo contra Debani lleven poción/encantamiento de respiración y Anorita pa aguantar el desmadre inundado.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.ANTI_LON_TERRY)) {
                    yield List.of("Contra Anti Lon Terry ocupan el Arco Crómico Rompebarreras sí o sí pa su Fase 3 gigante, Alas Scarty pa no valer verga en el puente del End y un buen set de Astralita Crómica.");
                }
                yield List.of("Ya le partieron la madre hasta a Anti Lon Terry, chavales... nomás no vayan a morirse por pendejos en un barranco trayendo el título TOP 1 puesto uwu.");
            }
            default -> List.of(
                    "Ya saben que sus primeras 3 muertes son gratis pa que agarren el pedo sin llorar.",
                    "De la 4.ª muerte en adelante sus cosas sí caen al morir, pero si Pibble o yo estamos en Nivel 2 con nuestro rescate listo, vengan a hablarnos y elijan 'Recoger Loot Perdido' en el menú para mandarnos manualmente por su tiradero aunque hayan muerto en el End (nos suben con Tony Coins o Diamantes: cooldown de 5 días en Nv. 2, 3 días en Nv. 3 y 2 días en Nv. 4)."
            );
        };
    }

    private static List<String> resolveCharlieTopic(String topicId) {
        return switch (topicId) {
            case "casa_blanca" -> List.of(
                    "Mira, cuando los mazis blindaron La Casa Blanca con torretas y Trump empezó a usar energía del Efecto Terry, nadie pensó que cuatro cabrones de Reynosa iban a tumbar la puerta principal a patadas.",
                    "Debate cerrado: mi puntería ya está del lado correcto de la Torre ADN."
            );
            case "criticos" -> List.of(
                    "La gente cree que disparar arcos es nomás jalar la cuerda y rezarle a Diosito: no, papi, apunta a la cabeza y controla los tiempos entre recargas.",
                    "Cuando peleen en espacios cerrados no se amontonen en la misma línea de fuego o van a acabar tapándose las flechas entre ustedes."
            );
            case "momos" -> List.of(
                    "Voy a ser honesto con estadísticas reales: un MoMo solo suele valer madres en veinte segundos, pero los cuatro juntos levantándose del suelo parecen cucarachas blindadas.",
                    "Mientras Roque deje de chocar su moto contra los animales del camino, este escuadrón sí arma historia."
            );
            default -> List.of(
                    "Abajo en las celdas de La Casa Blanca dejé a tres joyitas: Maduro cambiando divisas con inflación cósmica, El Chapito vendiendo mercancía y Pi Didi llorando por su Disco de Platino.",
                    "Si no han bajado a verlos, háganse el paro que sueltan mejoras permanentes bien pasadas."
            );
        };
    }

    private static List<String> resolveAmloTopic(String topicId) {
        return switch (topicId) {
            case "otros_datos" -> List.of(
                    "Dicen los conservadores y los mazis que el Efecto Terry es una falla del servidor... pero yo tengo otros datos: es pura corrupción acumulada por seis objetos fifís de Reynosa.",
                    "Abrazos no balazos... bueno, salvo contra Anti Lon Terry, ahí sí denle con el Mionlir hasta que se le reinicie el Windows."
            );
            case "claudia" -> List.of(
                    "Híjole, allá en el Palacio Nacional se puso bien pesado el ambiente cuando el Efecto Terry le metió el sello a la estatua del Zócalo y Claudia sacó hasta el Metro Línea 12 encima.",
                    "Qué bueno que ustedes tienen paciencia, porque los corruptos nunca sueltan la urna sin pelear."
            );
            case "gastronomia" -> List.of(
                    "Miren jóvenes, no hay mejor defensa táctica que un Chocolate del Bienestar bien caliente o un taco de asada de la esquina antes de meterse a una mazmorra.",
                    "Con el estómago lleno hasta el Mionlir pega más sabroso, jeje."
            );
            default -> List.of(
                    "Para bajar a La Cisterna no vayan a lo tonto como oposición sin propuestas: primero equipo completo de Anorita, Gancho de Impulso y calma en la espiral.",
                    "Y para el puente del End, cuiden mucho sus pasos sobre el vacío que allá abajo no hay pensión que los salve si van sin Alas Scarty."
            );
        };
    }

    private static List<String> resolveRoqueTopic(MinecraftServer server, String topicId) {
        return switch (topicId) {
            case "perro" -> List.of(
                    "A ver we, pa empezar ese perro prieto se me atravesó corriendo atrás de unos pinches tacos de asada... qué culpa tengo yo de traer frenos de cartón en la Italika.",
                    "Además Churrumais ni se murió, nomás quedó caminando como en diagonal... alchile qué buena anécdota pa contar en la uni, xd."
            );
            case "italika" -> {
                StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
                if (story != null && story.hasObjectOrCompletedMoto()) {
                    yield List.of(
                            "Alchile todavía me tiembla el ojo de recordar que Claudia Sheinbaum tenía guardada mi moto con el sello dorado en pleno Zócalo...",
                            "Neta se rifaron recuperándola, weyes. Nomás no la vayan a dejar en el Ender Chest cuando vayamos con Anti Lon Terry porque igual ese cabrón husmea reliquias."
                    );
                }
                yield List.of(
                        "Mi pobre Italika 250 sacó ese pinche sello dorado de TOP 1 de Reynosa Tamaulipas y de volada me la bajaron entre varios cabrones encapuchados.",
                        "Si encuentran Kits de Tuneo para Moto en Taquerías o en Draftea tráiganmelos pa ir preparando las refacciones de regreso."
                );
            }
            case "fierros" -> List.of(
                    "Si van a salir a partir madres no salgan encuerados: armen Escarlata desde el inicio, luego dupliquen plantillas Jotwils para aguantar el hielo, refinen Escarlata y minen Jade para Salario Imperial.",
                    "Y si traen botas dañadas o el arma toda madreada, piquen mi 'Arrancón Callejero' acá en el menú que les tiro un paro mecánico."
            );
            default -> List.of(
                    "Aquí en la azotea de la Torre ADN uno ve pasar puro pedo raro... y si bajan al Casino Draftea nomás cuiden que Guardia Tony no los agarre tirando monedas al piso.",
                    "Por cierto, si me vuelven a dejar apostando mis Tony Coins en la ruleta de Draftea no me pidan pa pasajes luego, xd."
            );
        };
    }

    private static List<String> resolveTonyTopic(@Nullable MinecraftServer server, String topicId) {
        return switch (topicId) {
            case "reglas_casino" -> List.of(
                    "Regla número uno del Casino Draftea Tony Diaz: aquí adentro es zona segura pa Los MoMos, nadie te puede reventar ni explotarte la mesa de craps.",
                    "Regla número dos: la casa siempre gana en las máquinas, así que no se gasten las Tony Coins del Mionlir en la ruleta como cierto pendejo de la moto allá arriba."
            );
            case "churrumais" -> List.of(
                    "Ese pinchi perro prieto de Churrumais vale más verga que nada... se escapa por unos tacos de asada y luego regresa todo madreado echándole la culpa a Roque.",
                    "La neta sí le tengo cariño al cabrón nomás porque olfatea cuando vienen mazis cerca, pero no se lo digan o se pone bien mamón."
            );
            case "mazis_intel" -> {
                DungeonProgressionState dp = server != null ? DungeonProgressionState.get(server) : null;
                if (dp == null || !dp.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN)) {
                    yield List.of("Netanyahu ahí en la aldea israelita ya está vendiendo mapas cuando le traen lo que pide; ahorita su mira está en las bases mazis y en Isla Penstein.");
                }
                if (!dp.isDungeonCompleted(DungeonStage.CASA_BLANCA)) {
                    yield List.of("Mis contactos reportan convoyes mazis moviendo armamento entre la Mansión de Hielo y Washington; pasen las Toallas Kotex y las Credenciales sin miedo.");
                }
                yield List.of("Ya limpiaron casi toda la red de mazis del mapa weyes, ya nomás cuiden que Netanyahu siga surtiendo los mapas finales hasta Zona Anti.");
            }
            default -> List.of(
                    "Pa sacar Tony Coins sin andar mendigando: limpien Bases Militares Mazis, hagan las misiones diarias con la tecla N/J y saqueando cofres de OXXOs y Taquerías.",
                    "Y no olviden subir a Pibble y a Valii a Nivel 2 con sus monedas antes de perder todo el inventario en una dungeon."
            );
        };
    }

    private static List<String> resolveChurrumaisTopic(String topicId) {
        return switch (topicId) {
            case "italika_roque" -> List.of(
                    "Guau... algún día cuando ese pendejo de Roque deje estacionada su Italika allá afuera de Draftea se la voy a mear llanta por llanta pa que se le quite lo ciego.",
                    "Nomás me falta que me dejen bajar de noche con un gato hidráulico, guau."
            );
            case "aldea_israelita" -> List.of(
                    "En esa aldea israelita donde me encontraron huele bien chido a tacos mezclados con pólvora mazi y tinta fresca del compilla Netanyahu.",
                    "Cada que ocupen mapas de una dungeon nueva, caigan con el rabino cartógrafo y revisen qué baratija rara pide ese día."
            );
            case "jefe_tony" -> List.of(
                    "El Guardia Tony se hace el pinche rudo diciendo 'pinchi perro prieto, lo mato', pero en cuanto voltean me avienta sobras de tacos de asada por debajo de la barra.",
                    "Alchile somos tal pa cual en este casino todo chueco, guau."
            );
            default -> List.of(
                    "Truco perrón de supervivencia: jamás entren a un cuarto oscuro sin escuchar si hay un mazi recargando bazooka o cargando granada.",
                    "Si ocupan que husmee por ustedes, píquenle a mi 'Olfato Perrón' y les marco a todos los cabrones alrededor aunque estén atrás de pared."
            );
        };
    }

    private static List<String> resolveZioxTopic(String topicId) {
        return switch (topicId) {
            case "lon_terry" -> List.of(
                    "Lon Terry nunca buscó poder pa mamar weyes... se metió directo al núcleo del End pa sellar una grieta que estaba tragando dimensiones enteras.",
                    "Cuando la grieta reventó, copió su sombra y sus peores mañas, creando a Anti Lon Terry y regando la autoridad del TOP 1 por todo nuestro mundo."
            );
            case "seis_sellos" -> List.of(
                    "Los 6 fragmentos del TOP 1 de Reynosa Tamaulipas quedaron repartidos así: Milofans en Isla Penstein, GTA6 físico con José Torres, Pormhub en La Casa Blanca, la Moto de Roque en Palacio Nacional, Sixseven en La Cisterna...",
                    "...y el sexto sello, el Token Pirata, lo trae colgado Anti Lon Terry esperándonos allá en el End."
            );
            case "forja_altar" -> List.of(
                    "No traten de pelear contra Anti Lon Terry con equipo viejo de Anorita: primero sellen 4 Brechas Glitch, canalicen 3 descargas de Fulgurita en un Pararrayos con arena usando Perlas de Ender y minen Astralita en el End.",
                    "Después háganle clic derecho con el Arco Abisal de Anorita al Pararrayos a cielo abierto llevando 2 Astralita Crómica y 1 Fulgurita pa forjar el Arco Crómico Rompebarreras... si no lo llevan en Fase 3 ni le van a hacer cosquillas."
            );
            default -> List.of(
                    "Lo de Isla Penstein prefiero ni contarlo completo, chavales... puros enfermos con máscaras, Pi Didi gritando en el sótano y Jefri presumiendo su lista VIP.",
                    "Gracias por no dejarme pudrir allá, MoMos. Ese favor se paga peleando hasta el final."
            );
        };
    }

    private static List<String> resolveChapitoTopic(String topicId) {
        return switch (topicId) {
            case "celda_gringa" -> List.of(
                    "Qué pinche calorón en el patio y aquí adentro pura reja gringa con aire acondicionado culero, plebes.",
                    "Nomás metieron a Trump y al Charlie en el piso de arriba y dejaron que los mazis se apropiaran de mis bodegas allá afuera."
            );
            case "mercancia" -> List.of(
                    "Pa armar bloques de Mercancía sin andar llorando: planten buen chingo de marihuana o vayan a reventar bóvedas de Bases Militares Mazis con su Radar de Estructuras.",
                    "Con 9 de marihuana en mesa ya sacan el bloque entero, plebes."
            );
            case "vecinos_celda" -> List.of(
                    "Aquí enfrente tengo a Maduro contando bolívares como si valieran algo y al otro lado a Pi Didi llorando por un disco rayado todo el puto día.",
                    "Alchile prefiero mil veces que bajen ustedes cuatro a tirar cotorreo y hacer negocio."
            );
            default -> List.of(
                    "La neta la comida con mota en cruz te salva el pellejo mejor que cualquier poción fifí: métanle a la receta de hamburguesas, tacos o chocolate y van a aguantar madrazos como toros."
            );
        };
    }

    private static List<String> resolvePiDidiTopic(String topicId) {
        return switch (topicId) {
            case "disco_robo" -> List.of(
                    "Ese pelón mazi de Hipler me cayó de sorpresa en medio de la gira, tumbó el estudio y se robó mi Disco de Platino original pa presumirlo en sus raids.",
                    "Nomás acuérdense de llevar buen escudo pa cuando saque la onda expansiva en la aldea."
            );
            case "isla_fiestas" -> List.of(
                    "¿Qué te digo de Isla Penstein, carnal? Yo nomás iba por el after de negocios y acabé encerrado primero en la mansión con Jefri y luego aquí en el sótano de Washington.",
                    "Alchile puro pinche ambiente turbio, mejor pónganse truchas allá fuera."
            );
            case "raid_mazis" -> List.of(
                    "Pa provocar la raid rápido agarren el efecto de Mal Presagio matando un capitán con estandarte en alguna Base Militar Mazi y cáiganle a cualquier aldea.",
                    "Hipler siempre cae hasta la última oleada con todo su escuadrón pesado, así que guárdenle las últimas balas."
            );
            default -> List.of(
                    "Esos 3 corazones de vida extra permanentes son de estudio platino, carnal: se quedan pegados aunque te mueras, aunque subas armadura o cambies de dimensión."
            );
        };
    }

    public static void playTopicDialogue(
            ServerPlayerEntity player,
            Entity npc,
            String npcKey,
            String topicId
    ) {
        MinecraftServer server = player.getServer();
        String displayName = resolveDisplayName(npcKey);
        List<String> lines = resolveTopicLines(server, npcKey, topicId);
        if (lines.isEmpty()) {
            return;
        }
        ServerPlayNetworking.send(player, new PibbleDialoguePayload(
                displayName,
                "",
                lines,
                PibbleDialogues.DEFAULT_TICKS_PER_LINE
        ));
        player.playSoundToPlayer(ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.7F, 1.0F);
        int totalTicks = 0;
        for (String line : lines) {
            totalTicks += Math.max(
                    pruebano1.modid.network.StoryDialoguePayload.computeReadTicks(line),
                    PibbleDialogues.DEFAULT_TICKS_PER_LINE
            );
        }
        NpcAmbientTipsManager.markDialogueBusy(player, Math.max(160, totalTicks + 40));
    }

    public static void executeNpcAid(ServerPlayerEntity player, LivingEntity npc, String npcKey) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        String displayName = resolveDisplayName(npcKey);
        long remSec = AllyProgressionManager.getAidCooldownSecondsRemaining(server, player.getUuid(), npcKey);
        if (remSec > 0L) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.8F, 0.78F);
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    player,
                    npc,
                    displayName,
                    List.of("Aguanta la verga tantito we, mi ayuda todavía está recargando (" + formatCooldown(remSec) + ")."),
                    false
            );
            return;
        }

        ServerWorld world = player.getServerWorld();
        switch (npcKey) {
            case "pibble" -> {
                StoryProgressionState story = StoryProgressionState.get(server);
                boolean gaveItem = false;
                if (!hasItemInInventory(player, ModItem.LUPA)) {
                    giveOrDrop(player, new ItemStack(ModItem.LUPA, 1));
                    gaveItem = true;
                }
                if (story != null
                        && story.getCurrentStep().ordinal() >= StoryStep.RECOVER_MAZI_DOSSIER.ordinal()
                        && !hasItemInInventory(player, ModItem.RADAR_ESTRUCTURAS)) {
                    giveOrDrop(player, new ItemStack(ModItem.RADAR_ESTRUCTURAS, 1));
                    gaveItem = true;
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1800, 0, true, true, true));
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 180);
                player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.75F, 1.3F);
                String msg = gaveItem
                        ? "Ya te repuse tu equipo de guía que perdiste por andar valiendo madre y te dejé visión nocturna, we. No la vuelvas a tirar."
                        : "Ya traes Lupa y equipo completo, así que ahí te va visión nocturna cortesía de la Torre ADN pa que no tropieces en lo oscuro.";
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, npc, displayName, List.of(msg), false);
            }
            case "valii_uwu" -> {
                if (npc instanceof ValiiUwuEntity valii) {
                    valii.triggerHappyUwu();
                }
                player.heal(12.0F);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 1, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1800, 0, true, true, true));
                world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.85D), player.getZ(),
                        12, 0.45D, 0.45D, 0.45D, 0.04D);
                player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9F, 1.35F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 180);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Ándale mi todo madreado, ahí te va curita y corazones amarillos pa que no andes dando lástima enfrente de los jefes uwu."),
                        false
                );
            }
            case "charlie_kirk_ally" -> {
                giveOrDrop(player, new ItemStack(Items.ARROW, 16));
                giveOrDrop(player, new ItemStack(Items.SPECTRAL_ARROW, 4));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1200, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 0.85F, 1.15F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 240);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Toma 16 flechas normales y 4 espectrales de mi reserva táctica. Apunta bien o luego dices que el lag tiene la culpa."),
                        false
                );
            }
            case "amlo_ally" -> {
                giveOrDrop(player, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 2));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1800, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_YES, SoundCategory.PLAYERS, 0.85F, 0.95F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 240);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Ahí te va tu Beca del Bienestar adelantada: dos chocolates calientes y resistencia pa aguantar los madrazos de los conservadores."),
                        false
                );
            }
            case "roque" -> {
                boolean repairedAny = repairStack(player.getMainHandStack(), 35);
                repairedAny |= repairStack(player.getEquippedStack(EquipmentSlot.FEET), 35);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1800, 1, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 1800, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.65F, 1.25F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 180);
                String msg = repairedAny
                        ? "Ya te ajusté el arma y las botas con cinchos y alambre como buen taller de Reynosa, más turbo pa correr y picar en corto. No atropelles perros, xd."
                        : "Ya te aventé puro nitro pa correr y picar en corto we... nomás no vayas a estrellarte como yo en la uni, xd.";
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, npc, displayName, List.of(msg), false);
            }
            case "guardia_tony" -> {
                giveOrDrop(player, new ItemStack(ModItem.CAFE_ANDATTI, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1600, 0, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 1200, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.85F, 1.05F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 240);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Ten este Café Andatti de cortesía VIP pa que despiertes y pegues más recio, nomás no vayas a vomitar la alfombra del casino."),
                        false
                );
            }
            case "churrumais" -> {
                Box scanBox = player.getBoundingBox().expand(48.0D);
                int marked = 0;
                for (HostileEntity mob : world.getEntitiesByClass(HostileEntity.class, scanBox, LivingEntity::isAlive)) {
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 900, 0, false, false, true));
                    marked++;
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 1800, 0, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 20, 0, true, false, true));
                world.playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 1.0F, 1.25F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 180);
                String line = marked > 0
                        ? "Guau... olfateé a " + marked + " cabrones escondidos alrededor y ya te los iluminé con brillos. Rómpeles la madre antes de que se acerquen."
                        : "Guau... ahorita huele tranquilo alrededor, pero te dejé buena suerte perrona y tantita panza llena pa seguirle.";
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, npc, displayName, List.of(line), false);
            }
            case "ziox" -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 2400, 0, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 2400, 0, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1800, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.75F, 1.25F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 240);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Ahí te va blindaje dimensional contra fuego y golpes pa que no te baje tan rápido Anti Lon Terry. Cuando tengan el Arco Crómico y Alas Scarty nos vemos en el End."),
                        false
                );
            }
            case "chapito" -> {
                giveOrDrop(player, new ItemStack(ModItem.MARIJUANA, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1800, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_TRADE, SoundCategory.PLAYERS, 0.85F, 0.95F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 300);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Órale pues plebe, toma esta muestra gratis del patrón y aguante extra pa que sigas trayendo mercancía acá abajo."),
                        false
                );
            }
            case "pi_didi" -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1800, 1, true, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 1800, 0, true, true, true));
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 0.9F, 1.35F);
                AllyProgressionManager.setAidCooldownSeconds(server, player.getUuid(), npcKey, 240);
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player, npc, displayName,
                        List.of("Agarra ritmo de estudio platino, carnal: velocidad y salto pa que esquives como estrella antes de otro after pesado."),
                        false
                );
            }
            default -> {
            }
        }
    }

    private static boolean hasItemInInventory(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                return true;
            }
        }
        return false;
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static boolean repairStack(ItemStack stack, int amount) {
        if (stack.isEmpty() || !stack.isDamageable() || !stack.isDamaged()) {
            return false;
        }
        stack.setDamage(Math.max(0, stack.getDamage() - amount));
        return true;
    }

    private static String formatCooldown(long sec) {
        if (sec >= 60L) {
            return ((sec + 59L) / 60L) + "m";
        }
        return sec + "s";
    }

    private static String resolveDisplayName(String npcKey) {
        return switch (npcKey) {
            case "pibble" -> "Pibble";
            case "valii_uwu" -> "Valii Uwu";
            case "charlie_kirk_ally" -> "Charlie Kirk";
            case "amlo_ally" -> "AMLO";
            case "roque" -> "Roque";
            case "guardia_tony" -> "Guardia Tony";
            case "churrumais" -> "Churrumais";
            case "ziox" -> "Ziox";
            case "chapito" -> "El Chapito";
            case "pi_didi" -> "Pi Didi";
            default -> "NPC";
        };
    }
}
